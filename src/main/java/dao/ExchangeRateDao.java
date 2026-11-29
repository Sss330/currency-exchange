package dao;

import config.DataConfig;
import model.Currency;
import model.ExchangeRateResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ExchangeRateDao {

    public List<ExchangeRateResponse> getAllExchangeRates() {
        List<ExchangeRateResponse> exchange_rates = new ArrayList<>();

        final String queryToGetAllexchange_rates = "select \n" +
                "    er.ID AS ExchangeRateId,\n" +
                "    bc.ID AS base_currency_id,\n" +
                "    bc.Code AS BaseCurrencyCode,\n" +
                "    bc.full_name AS BaseCurrencyName,\n" +
                "    bc.sing AS BaseCurrencysign,\n" +
                "    tc.ID AS target_currency_id,\n" +
                "    tc.Code AS TargetCurrencyCode,\n" +
                "    tc.full_name AS TargetCurrencyName,\n" +
                "    tc.sing AS TargetCurrencysign,\n" +
                "    er.Rate\n" +
                "FROM exchange_rates er\n" +
                "JOIN Currencies bc ON er.base_currency_id = bc.ID\n" +
                "JOIN Currencies tc ON er.target_currency_id = tc.ID;";

        try (Connection connection = DataConfig.getDataSource().getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(queryToGetAllexchange_rates)) {

            while (rs.next()) {
                exchange_rates.add(mapToExchangeRateResponse(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return exchange_rates;
    }

    public ExchangeRateResponse addNewExchangeRate(long base_currency_id, long target_currency_id, BigDecimal rate) throws SQLException {

        final String queryToAddRate = "INSERT INTO exchange_rates (base_currency_id, target_currency_id, Rate) VALUES (?, ?, ?)";

        try (Connection connection = DataConfig.getDataSource().getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(queryToAddRate, Statement.RETURN_GENERATED_KEYS)) {

            preparedStatement.setLong(1, base_currency_id);
            preparedStatement.setLong(2, target_currency_id);
            preparedStatement.setBigDecimal(3, rate);

            int affectedRows = preparedStatement.executeUpdate();
            if (affectedRows == 0)
                throw new SQLException();

            try (ResultSet generatedKeys = preparedStatement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    long newId = generatedKeys.getLong(1);

                    return ExchangeRateResponse.builder()
                            .id(newId)
                            .baseCurrency(Currency.builder().id(base_currency_id).build())
                            .targetCurrency(Currency.builder().id(target_currency_id).build())
                            .rate((rate))
                            .build();
                } else {
                    throw new SQLException();
                }
            }
        }
    }

    public ExchangeRateResponse patchExchangeRate(String baseCurrencyCode, String targetCurrencyCode, BigDecimal rate) throws SQLException {
        final String queryToUpdateRate = """
                UPDATE exchange_rates
                SET rate = ?
                WHERE base_currency_id = (SELECT id FROM currencies WHERE code = ?)
                  AND target_currency_id = (SELECT id FROM currencies WHERE code = ?)""";


        try (Connection connection = DataConfig.getDataSource().getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(queryToUpdateRate)) {
            preparedStatement.setBigDecimal(1, rate);
            preparedStatement.setString(2, baseCurrencyCode);
            preparedStatement.setString(3, targetCurrencyCode);

            int affectedRows = preparedStatement.executeUpdate();
            if (affectedRows == 0) return null;

            return getExchangeRateByCodes(baseCurrencyCode, targetCurrencyCode);
        }
    }

    public ExchangeRateResponse getExchangeRateByCodes(String baseCurrencyCode, String targetCurrencyCode) throws SQLException {
        final String query = """
                SELECT 
                    er.ID AS ExchangeRateId,
                    bc.ID AS base_currency_id,
                    bc.Code AS BaseCurrencyCode,
                    bc.full_name AS BaseCurrencyName,
                    bc.sing AS BaseCurrencysign,
                    tc.ID AS target_currency_id,
                    tc.Code AS TargetCurrencyCode,
                    tc.full_name AS TargetCurrencyName,
                    tc.sing AS TargetCurrencysign,
                    er.Rate
                FROM exchange_rates er
                JOIN Currencies bc ON er.base_currency_id = bc.ID
                JOIN Currencies tc ON er.target_currency_id = tc.ID
                WHERE bc.Code = ? AND tc.Code = ?""";

        try (Connection connection = DataConfig.getDataSource().getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            preparedStatement.setString(1, baseCurrencyCode);
            preparedStatement.setString(2, targetCurrencyCode);

            try (ResultSet rs = preparedStatement.executeQuery()) {
                if (rs.next()) {
                    return mapToExchangeRateResponse(rs);
                }
            }
        }
        return null;
    }

    public boolean exchangeRateExists(Long base_currency_id, Long target_currency_id) throws SQLException {

        String query = "SELECT 1 FROM exchange_rates WHERE base_currency_id = ? and target_currency_id = ?";
        try (Connection connection = DataConfig.getDataSource().getConnection();

             PreparedStatement preparedStatement = connection.prepareStatement(query)) {

            preparedStatement.setLong(1, base_currency_id);
            preparedStatement.setLong(2, target_currency_id);

            try (ResultSet rs = preparedStatement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static ExchangeRateResponse mapToExchangeRateResponse(ResultSet rs) throws SQLException {
        Currency baseCurrency = Currency.builder()
                .id(rs.getLong("base_currency_id"))
                .code(rs.getString("BaseCurrencyCode"))
                .fullName(rs.getString("BaseCurrencyName"))
                .sign(rs.getString("BaseCurrencysign"))
                .build();

        Currency targetCurrency = Currency.builder()
                .id(rs.getLong("target_currency_id"))
                .code(rs.getString("TargetCurrencyCode"))
                .fullName(rs.getString("TargetCurrencyName"))
                .sign(rs.getString("TargetCurrencysign"))
                .build();

        BigDecimal rate = BigDecimal.valueOf((rs.getBigDecimal("Rate")
                .setScale(4, RoundingMode.HALF_UP)
                .doubleValue()));

        return ExchangeRateResponse.builder()
                .id(rs.getLong("ExchangeRateId"))
                .baseCurrency(baseCurrency)
                .targetCurrency(targetCurrency)
                .rate((rate))
                .build();
    }
}
