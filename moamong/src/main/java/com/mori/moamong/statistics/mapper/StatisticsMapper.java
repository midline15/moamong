package com.mori.moamong.statistics.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StatisticsMapper {

    // ==================== 1. 대시보드 통계 ====================

    // 오늘 매출 조회
    HashMap<String, Object> selectTodaySales();

    // 어제 매출 조회 (오늘 매출과 비교)
    HashMap<String, Object> selectYesterdaySales();

    // 이번 달 매출 조회
    HashMap<String, Object> selectThisMonthSales();

    // 지난달 매출 조회 (이번 달 매출과 비교)
    HashMap<String, Object> selectLastMonthSales();

    // 누적 매출 조회
    HashMap<String, Object> selectTotalSales();

    // 전체 누적 유효 주문 건수 조회
    int selectTotalOrderCount();

    // 이번 달 유효 주문 건수 조회
    int selectThisMonthOrderCount();

    // 지난달 유효 주문 건수 조회 (이번 달 주문 건수와 비교)
    int selectLastMonthOrderCount();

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


    // ==================== 3. 회원 통계 ====================

    // 회원가입 추이 조회 (날짜별 신규 가입 회원 수)
    List<HashMap<String, Object>> selectMemberJoinTrend(HashMap<String, Object> map);

}
