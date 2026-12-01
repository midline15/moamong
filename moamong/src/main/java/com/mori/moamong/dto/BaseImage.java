package com.mori.moamong.dto;

import lombok.Data;

@Data 
public class BaseImage {

    private Long imageId;
    private String imageUrl;
    private String imageOriginName;
    private String imageName;
    private String imageSize;
    private String imageType;
    private Integer displayOrder;
    private String cloudinaryPublicId;
}