package dto.response;

public record CurrencyResponseDto(
        String code,
        String sign,
        String name
) {
}
