package com.mori.moamong.dto;

import lombok.Data;

@Data
public class OrderStats {
    private int totalCount;
    private int paidCount;
    private int readyCount;
    private int shippingCount;
}
