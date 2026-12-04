package com.mori.moamong.dto;

import lombok.Data;

@Data
public class ProductExtra {
    private Long productExtraId;
    private Long productId;
    private String extraType;
    private String extraName;
    private Integer isRequired;
    private Integer displayOrder;
}