package com.mori.moamong.dto;

import lombok.Data;

@Data
public class Order {
    private Long orderId;
    private Long memberId;
    private String orderNumber;
    private String recipientName;
    private String recipientPhone;
    private String postalCode;
    private String addressDefault;
    private String addressDetail;
    private Long totalProductAmount;
    private Integer totalAdditionalAmount;
    private Long discountAmount;
    private Long usedPoint;
    private Long shippingFee;
    private Long finalAmount;
    private String orderStatus;
    private String paymentProvider;
    private String paymentStatus;
    private String orderedAt;
    private String updatedAt;

    private Long cancelId;
}
