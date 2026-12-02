package com.mori.moamong.dto;

import lombok.Data;

@Data
public class GiftPackageItem {
    private Long packageItemId;
    private Long packageId;
    private Long productId;
    private String itemRole;
    private Integer itemOrder;
    private Long quantity;

    private String productName;
    private int productPrice;
    private String thumbnailUrl;
    
    private String mainCategoryName;
    private String subCategoryName;
    
    // 관리자 구성 상품 상태 확인용
    private String productStatus;
    private Long stockQuantity;
}
