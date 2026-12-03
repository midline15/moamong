package com.mori.moamong.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Payment {
    private Long paymentId;
    private Long orderId;
    private String paymentKey;
    private String paymentProvider;
    private String paymentMethod;
    private Long paymentAmount;
    private String paymentStatus;
    private String virtualAccountBankCode;
    private String virtualAccountBankName;
    private String virtualAccountNumber;
    private String virtualAccountHolderName;
    private LocalDateTime depositDueAt;
    private String tossSecretHash;
    private String refundBankCode;
    private String refundAccountNumber;
    private String refundHolderName;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
