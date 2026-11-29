package servlets.currencies;

import com.google.gson.Gson;
import dao.CurrencyDao;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Currency;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/currency")
public class SpecificCurrencyServlet extends HttpServlet {

    private final Gson gson = new Gson();
    private final CurrencyDao currencyDao = new CurrencyDao();

    private final String MESSAGE_BAD_REQUEST = gson.toJson("Code parameter is required and must be exactly 3 letters long");
    private final String MESSAGE_CONFLICT = gson.toJson("Currency with this code already exists");
    private final String MESSAGE_SERVER_ERROR = gson.toJson("Server error");
    private final String MESSAGE_NOT_FOUND = gson.toJson("Currency not found");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");

        String code = req.getParameter("code");

        if (code == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);//400
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
            return;
        }

        if (code.length() != 3) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
            return;
        }
        if (!code.matches("^[A-Za-z]+$")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(gson.toJson("Код валюты должен быть на латинице"));
            return;
        }

        try {
            Currency specificCurrency = currencyDao.getCurrencyByCode(code);

            if (specificCurrency == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write(MESSAGE_NOT_FOUND);
                return;
            }
            if (currencyDao.currencyExists(code)) {
                resp.setStatus(HttpServletResponse.SC_CONFLICT);
                resp.getWriter().write(MESSAGE_CONFLICT);
                return;
            }

            String jsonResponse = gson.toJson(specificCurrency);
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(jsonResponse);

        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }

    }
}
