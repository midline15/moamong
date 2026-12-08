
package com.mori.moamong.giftpackage.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.mori.moamong.dto.GiftPackage;
import com.mori.moamong.giftpackage.service.GiftPackageService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class GiftPackageController {

    private final GiftPackageService giftPackageService;

    // LocalDateTime 직렬화 설정
    private final Gson gson = new GsonBuilder().serializeNulls()
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>) (src, type, context) -> {
                if (src == null) {
                    return null;
                }

                return new JsonPrimitive(src.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }).create();

    // =========================
    // 일반 사용자 화면 이동
    // =========================

    // 패키지 목록 페이지
    @RequestMapping("/package/list.do")
    public String list(@RequestParam HashMap<String, Object> map, Model model) {

        model.addAttribute("target", map.getOrDefault("target", ""));
        model.addAttribute("purpose", map.getOrDefault("purpose", ""));

        return "giftpackage/list";
    }

    // 패키지 등급별 목록 페이지
    @RequestMapping("/package/grade.do")
    public String grade(@RequestParam HashMap<String, Object> map, Model model) {

        model.addAttribute("packageGrade", map.get("packageGrade"));

        return "giftpackage/grade";
    }

    // 패키지 상세 페이지
    @RequestMapping("/package/view.do")
    public String view(@RequestParam HashMap<String, Object> map, Model model, HttpServletResponse response) {

        Object packageIdObject = map.get("packageId");

        // 패키지 번호 확인
        if (packageIdObject == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "error/404";
        }

        long packageId;

        try {
            packageId = Long.parseLong(packageIdObject.toString());

            if (packageId <= 0) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return "error/404";
            }

        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "error/404";
        }

        map.put("packageId", packageId);

        // 패키지 존재 여부 확인 (조회수 증가 없음)
        GiftPackage info = giftPackageService.getAdminPackageInfo(map);

        if (info == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "error/404";
        }

        model.addAttribute("packageId", packageId);

        return "giftpackage/view";
    }
    // =========================
    // 일반 사용자 데이터 조회
    // =========================

    // 패키지 목록
    @RequestMapping(value = "/package/list.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String packageList(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<>();

        resultMap.put("packageList", giftPackageService.getPackageList(map));

        return gson.toJson(resultMap);
    }

    // 전체 패키지 목록 (최신순)
    @RequestMapping(value = "/package/all.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String packageAll(@RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<>();

        resultMap.put("packageList", giftPackageService.getPackageListAll(map));
        resultMap.put("totalCount", giftPackageService.getPackageCountAll(map));

        return gson.toJson(resultMap);
    }

    // 등급별 패키지 목록
    @RequestMapping(value = "/package/grade.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String packageGrade(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<>();

        resultMap.put("packageList", giftPackageService.getPackageListByGrade(map));
        resultMap.put("totalCount", giftPackageService.getPackageCountByGrade(map));

        return gson.toJson(resultMap);
    }

    // 일반 사용자 패키지 상세
    @RequestMapping(value = "/package/view.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String packageView(
            Model model,
            @RequestParam HashMap<String, Object> map,
            HttpSession session) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<>();

        String packageId = String.valueOf(map.get("packageId"));

        @SuppressWarnings("unchecked")
        ArrayList<String> viewList = (ArrayList<String>) session.getAttribute("packageViewList");

        if (viewList == null) {
            viewList = new ArrayList<>();
        }

        if (!viewList.contains(packageId)) {
            giftPackageService.updatePackageViewCount(map);
            viewList.add(packageId);
            session.setAttribute("packageViewList", viewList);
        }

        resultMap.put("info", giftPackageService.getPackageInfo(map));
        resultMap.put("packageItemList", giftPackageService.getPackageItemList(map));
        resultMap.put("packageItemOptionList", giftPackageService.getPackageItemOptionList(map));
        resultMap.put("packageExtraList", giftPackageService.getPackageExtraList(map));
        resultMap.put("packageExtraOptionList", giftPackageService.getPackageExtraOptionList(map));

        return gson.toJson(resultMap);
    }

    // =========================
    // 관리자 패키지 관리
    // =========================

    // 관리자 패키지 목록
    @RequestMapping(value = "/admin/package/list.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String adminPackageList(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        result.put("packageList", giftPackageService.getAdminPackageList(map));
        result.put("totalCount", giftPackageService.getAdminPackageCount(map));

        return gson.toJson(result);
    }

    // 관리자 패키지 등록
    @RequestMapping(value = "/admin/package/add.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String addPackage(@RequestParam HashMap<String, Object> map,
            @RequestParam(value = "thumbnailImage", required = false) MultipartFile thumbnailImage,
            @RequestParam(value = "packageImageList", required = false) MultipartFile[] packageImageList) {

        HashMap<String, Object> result = new HashMap<>();

        try {

            int count = giftPackageService.addPackage(map, thumbnailImage, packageImageList);

            result.put("result", count > 0 ? "success" : "fail");

        } catch (Exception e) {

            result.put("result", "fail");
            result.put("msg", e.getMessage());

        }

        return gson.toJson(result);
    }

    // 관리자 패키지 상세
    @RequestMapping(value = "/admin/package/view.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String adminPackageView(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        result.put("info", giftPackageService.getAdminPackageInfo(map));

        // 관리자 전용 상품 상태 및 재고 포함 조회
        result.put("packageItemList", giftPackageService.getAdminPackageItemList(map));

        // 관리자 전용 교체 옵션 상태 및 재고 포함 조회
        result.put("packageItemOptionList", giftPackageService.getAdminPackageItemOptionList(map));

        result.put("packageExtraList", giftPackageService.getPackageExtraList(map));
        result.put("packageExtraOptionList", giftPackageService.getPackageExtraOptionList(map));
        result.put("packageTargetList", giftPackageService.getPackageTargetList(map));
        result.put("packagePurposeList", giftPackageService.getPackagePurposeList(map));
        result.put("packageImageList", giftPackageService.getPackageImageList(map));

        return gson.toJson(result);
    }

    // 관리자 패키지 수정
    @RequestMapping(value = "/admin/package/edit.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String editPackage(@RequestParam HashMap<String, Object> map,
            @RequestParam(value = "thumbnailImage", required = false) MultipartFile thumbnailImage,
            @RequestParam(value = "packageImageList", required = false) MultipartFile[] packageImageList) {

        HashMap<String, Object> result = new HashMap<>();

        try {

            int count = giftPackageService.editPackage(map, thumbnailImage, packageImageList);

            result.put("result", count > 0 ? "success" : "fail");

        } catch (Exception e) {

            result.put("result", "fail");
            result.put("msg", e.getMessage());

        }

        return gson.toJson(result);
    }

    // 관리자 패키지 논리 삭제
    @RequestMapping(value = "/admin/package/remove.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String removePackage(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        try {

            int count = giftPackageService.removePackage(map);

            result.put("result", count > 0 ? "success" : "fail");

        } catch (Exception e) {

            result.put("result", "fail");
            result.put("msg", e.getMessage());

        }

        return gson.toJson(result);
    }

}
