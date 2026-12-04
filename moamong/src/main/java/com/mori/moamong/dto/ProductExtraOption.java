package com.mori.moamong.dto;

import lombok.Data;

@Data
public class ProductExtraOption {
    private Long productExtraOptionId;
    private Long productExtraId;
    private String optionName;
    private Integer additionalPrice;
    private Integer displayOrder;
}