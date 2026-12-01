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
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@WebServlet("/exchangeRates")
public class ExchangeRatesServlet extends HttpServlet {

    Gson gson = new Gson();
    ExchangeRateDao exchangeRateDao = new ExchangeRateDao();

    private final String MESSAGE_BAD_REQUEST = gson.toJson(Map.of("message", "Bad credentials"));
    private final String MESSAGE_CONFLICT = gson.toJson(Map.of("message", "This currency pair already exists"));
    private final String MESSAGE_SERVER_ERROR = gson.toJson(Map.of("message", "Server side error"));
    private final String MESSAGE_NOT_FOUND = gson.toJson(Map.of("message", "Currency pair not found"));

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        try {
            List<ExchangeRateResponse> allExchangeRates = exchangeRateDao.getAllExchangeRates();
            String jsonResponse = gson.toJson(allExchangeRates);
            resp.getWriter().write(jsonResponse);

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        String base = req.getParameter("baseCurrencyCode");
        String target = req.getParameter("targetCurrencyCode");
        String rateText = req.getParameter("rate");
        if (base == null || target == null || rateText == null || !base.matches("[A-Za-z]{3}") || !target.matches("[A-Za-z]{3}") || base.equalsIgnoreCase(target)) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
            return;
        }
        try {
            BigDecimal rate = new BigDecimal(rateText);
            if (rate.signum() <= 0) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write(MESSAGE_BAD_REQUEST);
                return;
            }
            base = base.toUpperCase(java.util.Locale.ROOT);
            target = target.toUpperCase(java.util.Locale.ROOT);
            dao.CurrencyDao currencies = new dao.CurrencyDao();
            model.Currency baseCurrency = currencies.getCurrencyByCode(base);
            model.Currency targetCurrency = currencies.getCurrencyByCode(target);
            if (baseCurrency == null || targetCurrency == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write(MESSAGE_NOT_FOUND);
                return;
            }
            if (exchangeRateDao.exchangeRateExists(baseCurrency.getId(), targetCurrency.getId())) {
                resp.setStatus(HttpServletResponse.SC_CONFLICT);
                resp.getWriter().write(MESSAGE_CONFLICT);
                return;
            }
            ExchangeRateResponse created = exchangeRateDao.addNewExchangeRate(baseCurrency.getId(), targetCurrency.getId(), rate);
            created.setBaseCurrency(baseCurrency);
            created.setTargetCurrency(targetCurrency);
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().write(gson.toJson(created));
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
        } catch (SQLException e) {
            getServletContext().log("Failed to create exchange rate", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }
    }
}
