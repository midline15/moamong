package com.mori.moamong.dto;

import lombok.Data;

@Data
public class GiftPackageItemOption {
    private Long packageItemOptionId;
    private Long packageItemId;
    private Long optionProductId;
    private Integer additionalPrice;

    private String productName;
    private int productPrice;
    private String thumbnailUrl;
    
    // 상품 판매 상태 및 재고
    private String productStatus;

    private Integer stockQuantity;
}
