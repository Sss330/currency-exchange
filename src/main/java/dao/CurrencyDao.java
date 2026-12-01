package dao;

import config.DataConfig;
import model.Currency;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CurrencyDao {

    public static final String GET_ALL_CURRENCIES = "SELECT * FROM currencies";
    public static final String ADD_NEW_CURRENCY = "INSERT INTO currencies (code, full_name, sing) VALUES (?, ?, ?)";
    public static final String GET_ONE_CURRENCY_BY_CODE = "SELECT 1 FROM currencies WHERE code = ?";
    public static final String GET_ALL_CURRENCIES_BY_CODE = "SELECT * FROM currencies WHERE code = ?";

    public List<Currency> getAllCurrencies() throws SQLException {
        List<Currency> currencies = new ArrayList<>();

        try (Connection connection = DataConfig.getConnection(); Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery(GET_ALL_CURRENCIES)) {
            while (rs.next()) {
                currencies.add(mapToCurrency(rs));
            }
        }
        return currencies;
    }

    public Currency getCurrencyByCode(String code) throws SQLException {
        try (Connection connection = DataConfig.getConnection()) {
            PreparedStatement preparedStatement = connection.prepareStatement(GET_ALL_CURRENCIES_BY_CODE);

            preparedStatement.setString(1, code);
            try (ResultSet rs = preparedStatement.executeQuery()) {
                if (rs.next()) {
                    return mapToCurrency(rs);
                }
            }
        }
        return null;
    }

    public Currency addNewCurrency(String code, String fullName, String sign) throws SQLException {
        Currency currency = null;

        try (Connection connection = DataConfig.getConnection()) {
            PreparedStatement preparedStatement = connection.prepareStatement(ADD_NEW_CURRENCY, Statement.RETURN_GENERATED_KEYS);
            preparedStatement.setString(1, code);
            preparedStatement.setString(2, fullName);
            preparedStatement.setString(3, sign);
            if (preparedStatement.executeUpdate() > 0) {
                try (ResultSet rs = preparedStatement.getGeneratedKeys()) {
                    if (rs.next()) {
                        currency = Currency.builder().id(rs.getLong(1)).code(code).name(fullName).sign(sign).build();
                    }
                }
            }
        }
        return currency;
    }

    public boolean isCurrencyExists(String code) throws SQLException {

        try (Connection connection = DataConfig.getConnection()) {
            PreparedStatement preparedStatement = connection.prepareStatement(GET_ONE_CURRENCY_BY_CODE);
            preparedStatement.setString(1, code);

            try (ResultSet rs = preparedStatement.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Currency mapToCurrency(ResultSet rs) throws SQLException {
        return Currency.builder()
                .id(rs.getLong("id"))
                .code(rs.getString("code"))
                .name(rs.getString("full_name"))
                .sign(rs.getString("sing"))
                .build();
    }
}
