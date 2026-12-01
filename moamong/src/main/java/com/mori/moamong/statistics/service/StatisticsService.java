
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

    // ==================== 대시보드 통계 조회 ====================

    public HashMap<String, Object> getDashboardData(HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<String, Object>();

        // 기본 매출 통계
        result.put("todaySales", statisticsMapper.selectTodaySales());
        result.put("thisMonthSales", statisticsMapper.selectThisMonthSales());
        result.put("totalSales", statisticsMapper.selectTotalSales());
        result.put("totalOrderCount", statisticsMapper.selectTotalOrderCount());

        // 오늘 매출과 어제 매출 비교
        result.put("yesterdaySales", statisticsMapper.selectYesterdaySales());

        // 이번 달 매출과 지난달 매출 비교
        result.put("lastMonthSales", statisticsMapper.selectLastMonthSales());

        // 이번 달 주문 건수와 지난달 주문 건수 비교
        result.put("thisMonthOrderCount", statisticsMapper.selectThisMonthOrderCount());
        result.put("lastMonthOrderCount", statisticsMapper.selectLastMonthOrderCount());

        // 차트 및 순위 데이터
        result.put("salesTrend", statisticsMapper.selectSalesTrend(map));
        result.put("productSalesRank", statisticsMapper.selectProductSalesRank(map));
        result.put("packageSalesRank", statisticsMapper.selectPackageSalesRank(map));
        result.put("categorySales", statisticsMapper.selectCategorySales(map));
        result.put("recentSales", statisticsMapper.selectRecentSales());

        // 회원가입 추이 조회
        result.put("memberJoinTrend", statisticsMapper.selectMemberJoinTrend(map));

        return result;
    }


    // ==================== 매출 내역 조회 ====================

    // 매출 내역 목록 조회
    public List<HashMap<String, Object>> getSalesList(HashMap<String, Object> map) {
        return statisticsMapper.selectSalesList(map);
    }

    // 매출 내역 전체 건수 조회
    public int getSalesCount(HashMap<String, Object> map) {
        return statisticsMapper.selectSalesCount(map);
    }

}
