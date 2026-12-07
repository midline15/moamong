package com.mori.moamong.point.service;

import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.mori.moamong.dto.Point;
import com.mori.moamong.point.mapper.PointMapper;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class PointService {

    private final PointMapper pointMapper;
    private final HttpSession session;

    public Integer getPointBalance(Long memberId) {
        return pointMapper.selectPointBalance(memberId);
    }

    public HashMap<String, Object> getPointList(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            List<Point> list = pointMapper.selectPointList(map);
            resultMap.put("list", list);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "포인트 내역 조회에 실패했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 기존 메서드 유지 (주문 적립/취소 등 orderItemId가 없는 경우 호출)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void addPointHistory(
            Long memberId,
            Long orderId,
            String historyType,
            int amount,
            String description) {
        addPointHistory(memberId, orderId, null, historyType, amount, description);
    }

    // 신규 오버로딩 메서드 (리뷰 적립처럼 orderItemId별 1회 지급 제한이 필요한 경우 호출)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void addPointHistory(
            Long memberId,
            Long orderId,
            Long orderItemId,
            String historyType,
            int amount,
            String description) {

        // 1. 해당 회원의 포인트 잔액 계산이 동시에 겹치지 않도록 행 잠금 (갱신 손실 방지)
        pointMapper.lockMemberForPoint(memberId);

        // 2. 안전하게 최신 잔액 조회 후 계산
        Integer balObj = pointMapper.selectPointBalance(memberId);
        int currentBalance = (balObj != null) ? balObj : 0;
        int newBalance = currentBalance + amount;

        HashMap<String, Object> map = new HashMap<>();
        map.put("memberId", memberId);
        map.put("orderId", orderId);
        map.put("orderItemId", orderItemId);
        map.put("historyType", historyType);
        map.put("pointAmount", Math.abs(amount));
        map.put("balanceAfter", newBalance);
        map.put("description", description);

        int result = pointMapper.insertPointHistory(map);

        if (result == 0) {
            throw new IllegalStateException("포인트 내역 등록에 실패했습니다.");
        }
    }

    @Transactional
    public void cancelOrderEarnedPoint(Long memberId, Long orderId) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("memberId", memberId);
        map.put("orderId", orderId);

        int cancelCount = pointMapper.selectOrderEarnedPointCancelCount(map);
        if (cancelCount > 0) {
            return;
        }

        Integer earnedPoint = pointMapper.selectOrderEarnedPoint(map);
        if (earnedPoint == null || earnedPoint <= 0) {
            return;
        }

        addPointHistory(
                memberId,
                orderId,
                "CANCEL",
                -earnedPoint,
                "주문 적립 포인트 회수");
    }
}
