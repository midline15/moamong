package com.mori.moamong.coupon.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.mori.moamong.coupon.service.CouponService;

import jakarta.servlet.http.HttpSession;

@Controller
public class CouponController {

    @Autowired
    CouponService couponService;

    // 마이페이지 - 내 쿠폰 조회
    @RequestMapping("/coupon/mylist.do")
    public String myCouponList(
            @RequestParam(value = "memberId", required = false) Long memberId,
            jakarta.servlet.http.HttpSession session,
            Model model) {

        if (memberId == null && session.getAttribute("sessionId") != null) {
            memberId = Long.parseLong(String.valueOf(session.getAttribute("sessionId")));
        }

        if (memberId == null)
            return "redirect:/member/login.do";

        model.addAttribute("memberId", memberId);

        return "coupon/MyCouponList";
    }

    // 마이페이지 쿠폰 조회 - 본인 세션 강제 적용
    @RequestMapping("/coupon/mylist.dox")
    @ResponseBody
    public Map<String, Object> getMyCouponList(
            @RequestParam(value = "memberId", required = false) Long memberId,
            jakarta.servlet.http.HttpSession session) {

        Object sessionId = session.getAttribute("sessionId");

        if (sessionId == null) {
            Map<String, Object> fail = new HashMap<>();
            fail.put("result", "fail");
            fail.put("message", "로그인이 필요합니다.");
            return fail;
        }

        HashMap<String, Object> map = new HashMap<>();
        map.put("memberId", Long.parseLong(String.valueOf(sessionId)));

        return couponService.geCouponList(map);
    }

    // 관리자 쿠폰 목록 조회
    @RequestMapping(value = "/coupon/list.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> getCouponList(@RequestParam HashMap<String, Object> map) {

        return couponService.getCouponList(map);
    }

    // 쿠폰 상세 조회
    @RequestMapping(value = "/coupon/view.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> getCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.getCoupon(map);
    }

    // 쿠폰 등록
    @RequestMapping(value = "/coupon/add.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> addCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.addCoupon(map);
    }

    // 쿠폰 수정
    @RequestMapping(value = "/coupon/edit.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> editCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.editCoupon(map);
    }

    // 쿠폰 삭제
    @RequestMapping(value = "/coupon/remove.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> removeCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.removeCoupon(map);
    }

    // 회원 검색
    @RequestMapping(value = "/coupon/member/search.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> searchMember(@RequestParam HashMap<String, Object> map) {

        return couponService.searchMember(map);
    }

    // 회원 등급별 회원 수 조회
    @RequestMapping(value = "/coupon/grade/count.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> getGradeMemberCount(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        if (map.get("gradeName") == null || map.get("gradeName").toString().isBlank()) {
            result.put("result", "fail");
            result.put("message", "회원 등급을 선택하세요.");
            return result;
        }

        // 선택한 등급의 회원 수 조회
        int count = couponService.getGradeMemberCount(map);

        result.put("count", count);
        result.put("result", "success");

        return result;
    }

    // 쿠폰 발급
    @RequestMapping(value = "/coupon/issue.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> issueCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.issueCoupon(map);
    }

    // 발급 회원 목록
    @RequestMapping(value = "/coupon/issued/list.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> getIssuedMemberList(@RequestParam HashMap<String, Object> map) {

        return couponService.getIssuedMemberList(map);
    }

    // 회원 쿠폰 개별 회수
    @RequestMapping(value = "/coupon/revoke.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> revokeMemberCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.revokeMemberCoupon(map);
    }

    // 사용 가능한 쿠폰 일괄 회수
    @RequestMapping(value = "/coupon/revoke/all.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> revokeAllMemberCoupon(@RequestParam HashMap<String, Object> map) {

        return couponService.revokeAllMemberCoupon(map);
    }

    // 상품 상세 페이지 - 사용 가능한 회원 쿠폰 조회
    @RequestMapping("/coupon/product/available.dox")
    @ResponseBody
    public HashMap<String, Object> getAvailableProductCouponList(HttpSession session) {

        HashMap<String, Object> result = new HashMap<>();

        Object sessionId = session.getAttribute("sessionId");

        if (sessionId == null) {
            result.put("result", "fail");
            result.put("message", "로그인이 필요합니다.");
            return result;
        }

        HashMap<String, Object> map = new HashMap<>();
        map.put("memberId", Long.parseLong(String.valueOf(sessionId)));

        return couponService.getAvailableProductCouponList(map);
    }
}
