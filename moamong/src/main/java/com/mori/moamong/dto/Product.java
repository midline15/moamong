package com.mori.moamong.dto;

import java.util.List;

import lombok.Data;

@Data
public class Product {
    private Long productId;
    private Long categoryId;
    private String productName;
    private String productDescription;
    private Long price;
    private Long stockQuantity;
    private String productStatus;
    private Long viewCount;
    private String createdAt;
    private String updatedAt;
    
    // 카테고리 관리용
    private Long parentCategoryId;
    private String mainCategoryName;
    private String subCategoryName;

    //이미지 관리용
    private String thumbnailUrl;
    private List<ProductImage> productImageList;
    
    //판매량
    private Long totalSales;
}
