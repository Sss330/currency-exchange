package servlets.currencies;

import com.google.gson.Gson;
import dao.CurrencyDao;
import dto.response.CurrencyResponseDto;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Currency;
import service.currency.CurrencyService;

import java.io.IOException;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@WebServlet("/currencies")
public class CurrenciesServlet extends HttpServlet {

    private final CurrencyService currencyService = new CurrencyService();
    private final Gson gson = new Gson();

    private final String MESSAGE_BAD_REQUEST = gson.toJson(Map.of("message", "Bad credentials"));
    private final String MESSAGE_CONFLICT = gson.toJson(Map.of("message", "Currency with this code already exists"));
    private final String MESSAGE_SERVER_ERROR = gson.toJson(Map.of("message", "Server side error"));
    public final String ONLY_ENG_WARN = gson.toJson(Map.of("message", "Code and name must contain only English letters"));
    public final String CODE_LENGTH_WARN = gson.toJson(Map.of("message", "Code must be exactly 3 letters long"));

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");

        try {
            List<CurrencyResponseDto> currencies = currencyService.getAllCurrencies();
            String jsonResponse = gson.toJson(currencies);
            resp.getWriter().write(jsonResponse);

        } catch (SQLException e) {
            getServletContext().log("Failed to retrieve currencies", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String currencyCode = req.getParameter("code");
        String currencyName = req.getParameter("name");
        String currencySign = req.getParameter("sign");

        if (currencyCode == null || currencyName == null || currencySign == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(MESSAGE_BAD_REQUEST);
            return;
        }

        if (!currencyCode.matches("^[A-Za-z]+$") || !currencyName.matches("^[A-Za-z ]+$")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(ONLY_ENG_WARN);
            return;
        }

        if (currencyCode.length() != 3) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(CODE_LENGTH_WARN);
            return;
        }

        try {
            if (currencyDao.isCurrencyExists(currencyCode)) {
                resp.setStatus(HttpServletResponse.SC_CONFLICT);
                resp.getWriter().write(MESSAGE_CONFLICT);
                return;
            }

            Currency newCurrency = currencyDao.addNewCurrency(currencyCode, currencyName, currencySign);
            if (newCurrency != null) {
                resp.setStatus(HttpServletResponse.SC_CREATED);
                resp.getWriter().write(gson.toJson(newCurrency));
            }
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(MESSAGE_SERVER_ERROR);
        }
    }
}