package service.currency;

import dao.CurrencyDao;
import dto.response.AllCurrenciesResponseDto;
import dto.response.CurrencyResponseDto;
import model.Currency;

public class CurrencyService {

    private final CurrencyDao currencyDao = new CurrencyDao();

    public AllCurrenciesResponseDto getAllCurrencies() {
        return new CurrencyResponseDto(currencyDao.getAllCurrencies().stream()
                .map(Currency::getCode)
                .toList());
    }
}
