package dto.response;

import java.util.List;

public record AllCurrenciesResponseDto(
        List<CurrencyResponseDto> currencies
) {

}
