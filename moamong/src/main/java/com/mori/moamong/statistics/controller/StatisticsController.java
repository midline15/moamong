
package com.mori.moamong.statistics.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.mori.moamong.statistics.service.StatisticsService;

@Controller
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    // ==================== 1. 대시보드 통계 ====================

    // 대시보드 통계 조회
    @RequestMapping(value = "/statistics/dashboard.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> dashboard(
            @RequestParam HashMap<String, Object> map) throws Exception {

        // 조회 기간이 전달되지 않으면 최근 7일로 설정
        if (map.get("startDate") == null || map.get("startDate").toString().isEmpty()) {
            map.put("startDate", LocalDate.now().minusDays(6).toString());
        }

        if (map.get("endDate") == null || map.get("endDate").toString().isEmpty()) {
            map.put("endDate", LocalDate.now().toString());
        }

        return statisticsService.getDashboardData(map);
    }

    // ==================== 2. 매출 내역 ====================

    // 매출 내역 목록 조회
    @RequestMapping(value = "/statistics/salesList.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> salesList(
            @RequestParam HashMap<String, Object> map) throws Exception {

        // 페이지 번호 기본값
        int pageNo = 1;
        if (map.get("pageNo") != null) {
            pageNo = Integer.parseInt(map.get("pageNo").toString());
        }

        // 페이지당 조회 개수
        int pageSize = 10;

        // 시작 위치 계산
        int offset = (pageNo - 1) * pageSize;

        map.put("offset", offset);
        map.put("pageSize", pageSize);

        List<HashMap<String, Object>> list = statisticsService.getSalesList(map);
        int totalCount = statisticsService.getSalesCount(map);

        HashMap<String, Object> result = new HashMap<String, Object>();

        result.put("list", list);
        result.put("totalCount", totalCount);
        result.put("pageNo", pageNo);
        result.put("pageSize", pageSize);

        return result;
    }

}
