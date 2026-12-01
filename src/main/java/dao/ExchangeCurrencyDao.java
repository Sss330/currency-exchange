package dao;

import config.DataConfig;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

public class ExchangeCurrencyDao {

    public static final String GET_REVERSE_EXCHANGE_RATE = "SELECT rate FROM exchange_rates WHERE base_currency_id = ? AND target_currency_id = ?";
    public static final String GET_EXCHANGE_RATE = "SELECT rate FROM exchange_rates WHERE base_currency_id = ? AND target_currency_id = ?";
    private final String GET_ID_BY_CODE = "SELECT id FROM Currencies WHERE code = ?";

    public Optional<Integer> getCurrencyIdByCode(String code) throws Exception {
        try (Connection connection = DataConfig.getConnection()) {
            PreparedStatement stmt = connection.prepareStatement(GET_ID_BY_CODE);
            stmt.setString(1, code);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Optional.of(rs.getInt("id"));
            }
        }
        return Optional.empty();
    }

    public Optional<BigDecimal> getDirectExchangeRate(String from, String to) throws Exception {
        Optional<Integer> fromIdOpt = getCurrencyIdByCode(from);
        Optional<Integer> toIdOpt = getCurrencyIdByCode(to);

        if (fromIdOpt.isEmpty() || toIdOpt.isEmpty()) {
            return Optional.empty();
        }
        try (Connection connection = DataConfig.getConnection()) {
            PreparedStatement stmt = connection.prepareStatement(GET_EXCHANGE_RATE);
            stmt.setInt(1, fromIdOpt.get());
            stmt.setInt(2, toIdOpt.get());

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Optional.of(rs.getBigDecimal("rate"));
            }
        }
        return Optional.empty();
    }

    public Optional<BigDecimal> getReverseExchangeRate(String from, String to) throws Exception {
        Optional<Integer> fromIdOpt = getCurrencyIdByCode(from);
        Optional<Integer> toIdOpt = getCurrencyIdByCode(to);

        if (fromIdOpt.isEmpty() || toIdOpt.isEmpty()) {
            return Optional.empty();
        }

        try (Connection connection = DataConfig.getDataSource().getConnection()) {
            PreparedStatement stmt = connection.prepareStatement(GET_REVERSE_EXCHANGE_RATE);
            stmt.setInt(1, toIdOpt.get());
            stmt.setInt(2, fromIdOpt.get());

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                BigDecimal reverseRate = BigDecimal.ONE.divide(rs.getBigDecimal("rate"), 4, BigDecimal.ROUND_HALF_UP);
                return Optional.of(reverseRate);
            }
        }
        return Optional.empty();
    }

    public Optional<BigDecimal> getRateViaUSD(String from, String to) throws Exception {
        Optional<BigDecimal> rateFromUSD = getDirectExchangeRate("USD", from);
        Optional<BigDecimal> rateToUSD = getDirectExchangeRate("USD", to);

        if (rateFromUSD.isPresent() && rateToUSD.isPresent()) {
            return Optional.of(rateToUSD.get().divide(rateFromUSD.get(), 4, BigDecimal.ROUND_HALF_UP));
        }
        return Optional.empty();
    }
}
