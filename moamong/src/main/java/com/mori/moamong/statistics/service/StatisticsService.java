
package com.mori.moamong.statistics.service;

import java.util.HashMap;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mori.moamong.statistics.mapper.StatisticsMapper;

@Service
public class StatisticsService {

    @Autowired
    private StatisticsMapper statisticsMapper;

    // ==================== 1. 대시보드 통계 ====================

    // 대시보드 전체 통계 조회
    public HashMap<String, Object> getDashboardData(HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<String, Object>();

        result.put("todaySales", statisticsMapper.selectTodaySales());
        result.put("thisMonthSales", statisticsMapper.selectThisMonthSales());
        result.put("totalSales", statisticsMapper.selectTotalSales());
        result.put("totalOrderCount", statisticsMapper.selectTotalOrderCount());

        result.put("salesTrend", statisticsMapper.selectSalesTrend(map));
        result.put("productSalesRank", statisticsMapper.selectProductSalesRank(map));
        result.put("packageSalesRank", statisticsMapper.selectPackageSalesRank(map));
        result.put("categorySales", statisticsMapper.selectCategorySales(map));
        result.put("recentSales", statisticsMapper.selectRecentSales());

        return result;
    }

    // ==================== 2. 매출 내역 ====================

    // 매출 내역 목록 조회
    public List<HashMap<String, Object>> getSalesList(HashMap<String, Object> map) {
        return statisticsMapper.selectSalesList(map);
    }

    // 매출 내역 전체 건수 조회
    public int getSalesCount(HashMap<String, Object> map) {
        return statisticsMapper.selectSalesCount(map);
    }

}

