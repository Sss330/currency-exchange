package servlets.exchangeRates;

import com.google.gson.Gson;
import dao.ExchangeRateDao;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.ExchangeRateResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.ServletException;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/exchangeRate/*")
public class SpecificExchangeRateServlet extends HttpServlet {

    Gson gson = new Gson();
    ExchangeRateDao exchangeRateDao = new ExchangeRateDao();

    private final String MESSAGE_BAD_REQUEST = gson.toJson(java.util.Map.of("message", "Codes of base and target currencies must be exactly 3 letters long"));
    private final String MESSAGE_SERVER_ERROR = gson.toJson(java.util.Map.of("message", "Server side error"));
    private final String MESSAGE_NOT_FOUND = gson.toJson(java.util.Map.of("message", "Currency pair not found"));

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"PATCH".equals(req.getMethod())) {
            super.service(req, resp);
            return;
        }
        resp.setContentType("application/json");
        String path = req.getPathInfo();
        String body = req.getReader().lines().collect(java.util.stream.Collectors.joining());
        String rate = null;
        for (String parameter : body.split("&")) {
            String[] parts = parameter.split("=", 2);
            if (parts.length == 2 && "rate".equals(URLDecoder.decode(parts[0], StandardCharsets.UTF_8))) {
                rate = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
            }
        }
        if (path == null || !path.matches("/[A-Za-z]{6}") || rate == null || path.substring(1, 4).equalsIgnoreCase(path.substring(4, 7))) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
            return;
        }
        try {
            BigDecimal value = new BigDecimal(rate);
            if (value.signum() <= 0) throw new NumberFormatException();
            ExchangeRateResponse updated = exchangeRateDao.patchExchangeRate(
                    path.substring(1, 4).toUpperCase(java.util.Locale.ROOT),
                    path.substring(4, 7).toUpperCase(java.util.Locale.ROOT), value);
            if (updated == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write(MESSAGE_NOT_FOUND);
            } else {
                resp.getWriter().write(gson.toJson(updated));
            }
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(gson.toJson(java.util.Map.of("message", "Rate must be a positive number")));
        } catch (SQLException e) {
            getServletContext().log("Failed to update exchange rate", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");

        String pathInfo = req.getPathInfo();

        if (pathInfo == null || !pathInfo.matches("/[A-Za-z]{6}")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
            return;
        }

        String base = pathInfo.substring(1, 4).toUpperCase();
        String target = pathInfo.substring(4, 7).toUpperCase();

        if (!base.matches("^[A-Z]{3}$") || !target.matches("^[A-Z]{3}$")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(gson.toJson(java.util.Map.of("message", "коды валют должны содержать 3 буквы латиницы")));
            return;
        }

        try {
            ExchangeRateResponse exchangeRate = exchangeRateDao.getExchangeRateByCodes(base, target);

            if (exchangeRate == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write(MESSAGE_NOT_FOUND);
                return;
            }

            String jsonResponse = gson.toJson(exchangeRate);
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(jsonResponse);
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }
    }
}
