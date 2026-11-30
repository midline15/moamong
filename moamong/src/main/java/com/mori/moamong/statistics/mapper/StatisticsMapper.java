
package com.mori.moamong.statistics.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StatisticsMapper {

    // ==================== 1. 대시보드 통계 ====================

    // 오늘 매출 조회
    HashMap<String, Object> selectTodaySales();

    // 이번 달 매출 조회
    HashMap<String, Object> selectThisMonthSales();

    // 누적 매출 조회
    HashMap<String, Object> selectTotalSales();

    // 전체 주문 건수 조회
    int selectTotalOrderCount();

    // 기간별 매출 추이 조회
    List<HashMap<String, Object>> selectSalesTrend(HashMap<String, Object> map);

    // 상품별 매출 순위 조회 (단품)
    List<HashMap<String, Object>> selectProductSalesRank(HashMap<String, Object> map);

    // 패키지별 매출 순위 조회
    List<HashMap<String, Object>> selectPackageSalesRank(HashMap<String, Object> map);

    // 카테고리별 매출 조회 (단품 기준)
    List<HashMap<String, Object>> selectCategorySales(HashMap<String, Object> map);

    // 최근 매출 내역 조회
    List<HashMap<String, Object>> selectRecentSales();

    // ==================== 2. 매출 내역 ====================

    // 매출 내역 목록 조회
    List<HashMap<String, Object>> selectSalesList(HashMap<String, Object> map);

    // 매출 내역 전체 건수 조회
    int selectSalesCount(HashMap<String, Object> map);

}
