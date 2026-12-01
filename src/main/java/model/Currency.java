package model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class Currency {
    private Long id;
    private String code;
    private String name;
    private String sign;
}


