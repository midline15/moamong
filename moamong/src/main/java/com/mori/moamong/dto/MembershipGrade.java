package com.mori.moamong.dto;

import lombok.Data;

@Data
public class MembershipGrade {
    private Long gradeId;
    private String gradeCode;
    private String gradeName;
    private Double pointRate;
    private Double minPurchaseAmount;
    private String createdAt;
    private String updatedAt;
}