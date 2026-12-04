
package com.mori.moamong.product.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.mori.moamong.category.service.CategoryService;
import com.mori.moamong.dto.Category;
import com.mori.moamong.dto.Product;
import com.mori.moamong.product.service.ProductService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final Environment environment;

    // 상품 카테고리별 목록으로 이동
    @RequestMapping("/product/list.do")
    public String list(@RequestParam HashMap<String, Object> map, Model model) {
        return "product/list";
    }

    // 세부 카테고리 상품 목록으로 이동
    @RequestMapping("/product/subList.do")
    public String subList(@RequestParam HashMap<String, Object> map, Model model) {

        Category category = categoryService.getCategoryById(map);

        if (category == null) {
            return "redirect:/product/list.do";
        }

        model.addAttribute("categoryId", map.get("categoryId"));
        model.addAttribute("categoryName", category.getCategoryName());

        return "product/subList";
    }

    // 상품 상세 페이지로 이동
    // 세션에 상품아이디 등록해서 무분별한 조회수 증가 방지
    @RequestMapping("/product/view.do")
    public String view(@RequestParam HashMap<String, Object> map, Model model, HttpSession session,
            HttpServletResponse response) {

        Object productIdObject = map.get("productId");

        if (productIdObject == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "error/404";
        }

        long productId;

        try {
            productId = Long.parseLong(productIdObject.toString());

            if (productId <= 0) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return "error/404";
            }

        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "error/404";
        }

        map.put("productId", productId);

        // 고객에게 노출 가능한 상품인지 확인
        Product info = productService.getCustomerProductInfo(map);

        if (info == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "error/404";
        }

        String productIdString = String.valueOf(productId);

        ArrayList<String> viewList = (ArrayList<String>) session.getAttribute("viewList");

        if (viewList == null) {
            viewList = new ArrayList<String>();
        }

        if (!viewList.contains(productIdString)) {
            productService.updateProductViewCount(map);
            viewList.add(productIdString);
        }

        session.setAttribute("viewList", viewList);

        model.addAttribute("productId", productIdString);

        return "product/view";
    }

    // 메인카테고리, 서브카테고리, 메인카테고리에 해당하는 상품리스트 조회
    @RequestMapping(value = "/product/list.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String list(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        List<Category> mainCategoryList = categoryService.getMainCategoryList(map);
        List<Category> subCategoryList = categoryService.getSubCategoryList(map);
        List<Product> productList = productService.getProductListByMainCategory(map);

        resultMap.put("mainCategoryList", mainCategoryList);
        resultMap.put("subCategoryList", subCategoryList);
        resultMap.put("productList", productList);

        return new Gson().toJson(resultMap);
    }

    // 전체 상품 목록 조회 (최신순, 페이징)
    @RequestMapping(value = "/product/all.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String all(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        resultMap.put("productList", productService.getProductListAll(map));
        resultMap.put("totalCount", productService.getProductCountAll(map));

        return new Gson().toJson(resultMap);
    }

    // 세부 카테고리에 해당하는 상품 목록 조회, 페이징을 위해 상품 수 조회
    @RequestMapping(value = "/product/subList.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String subList(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        List<Product> productList = productService.getProductListBySubCategory(map);
        int totalCount = productService.getProductCountBySubCategory(map);

        resultMap.put("productList", productList);
        resultMap.put("totalCount", totalCount);

        return new Gson().toJson(resultMap);
    }

    // 상품 상세 정보 조회 (고객용)
    // 상품 상세 정보 조회 (고객용)
    @RequestMapping(value = "/product/view.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String view(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        Product info = productService.getCustomerProductInfo(map);

        resultMap.put("info", info);

        // 고객에게 노출 가능한 상품일 때만 추가 옵션을 함께 내려줌
        if (info != null) {

            // 상품에 등록된 추가 옵션 그룹 (쇼핑백, 선물 포장, 메시지 카드 등)
            resultMap.put("productExtraList", productService.getProductExtraList(map));

            // 추가 옵션 그룹에 속한 선택 항목
            resultMap.put("productExtraOptionList", productService.getProductExtraOptionList(map));
        }

        return new Gson().toJson(resultMap);
    }

    // 상품 추가, 이미지 업로드
    @RequestMapping(value = "/product/add.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String add(Model model, @RequestParam HashMap<String, Object> map,
            @RequestParam(value = "productImageList", required = false) MultipartFile[] productImageList,
            @RequestParam(value = "thumbnailImage", required = false) MultipartFile thumbnailImage) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        // 상품 등록 및 이미지 업로드 처리
        int result = productService.addProduct(map, thumbnailImage, productImageList);

        resultMap.put("result", result);

        return new Gson().toJson(resultMap);
    }

    // 상품 수정, 이미지 교체
    @RequestMapping(value = "/product/edit.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String editDox(Model model, @RequestParam HashMap<String, Object> map,
            @RequestParam(value = "productImageList", required = false) MultipartFile[] productImageList,
            @RequestParam(value = "thumbnailImage", required = false) MultipartFile thumbnailImage) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        int result = productService.editProduct(map, thumbnailImage, productImageList);

        resultMap.put("result", result);

        return new Gson().toJson(resultMap);
    }

    // 관리자 콘솔 - 상품(단품) 조회
    @ResponseBody
    @RequestMapping(value = "/admin/product/list.dox", method = RequestMethod.POST)
    public HashMap<String, Object> adminProductList(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        int page = Integer.parseInt(map.get("page").toString());
        int pageSize = Integer.parseInt(map.get("pageSize").toString());

        map.put("pageSize", pageSize);
        map.put("offset", (page - 1) * pageSize);

        result.put("productList", productService.getAdminProductList(map));
        result.put("totalCount", productService.getAdminProductCount(map));

        return result;
    }

    // 관리자 패키지 - 구성 상품 선택용 조회
    @ResponseBody
    @RequestMapping(value = "/admin/product/package-option/list.dox", method = RequestMethod.POST)
    public HashMap<String, Object> packageOptionProductList(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        int page = Integer.parseInt(map.getOrDefault("page", "1").toString());
        int pageSize = Integer.parseInt(map.getOrDefault("pageSize", "10").toString());

        if (page < 1) {
            page = 1;
        }

        if (pageSize < 1) {
            pageSize = 10;
        }

        map.put("pageSize", pageSize);
        map.put("offset", (page - 1) * pageSize);

        result.put("productList", productService.getPackageProductList(map));
        result.put("totalCount", productService.getPackageProductCount(map));

        return result;
    }

    // 관리자 콘솔 - 상품 카테고리 조회
    @ResponseBody
    @RequestMapping(value = "/admin/product/category/list.dox", method = RequestMethod.POST)
    public HashMap<String, Object> adminProductCategoryList(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        // 대분류 조회
        if ("1".equals(String.valueOf(map.get("categoryDepth")))) {
            result.put("categoryList", categoryService.getMainCategoryList(map));
        }
        // 소분류 조회
        else if ("2".equals(String.valueOf(map.get("categoryDepth")))) {
            result.put("categoryList", categoryService.getSubCategoryList(map));
        }

        return result;
    }

    // 관리자 콘솔 - 상품(단품) 삭제
    @ResponseBody
    @RequestMapping(value = "/admin/product/remove.dox", method = RequestMethod.POST)
    public HashMap<String, Object> adminProductRemove(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        Object productIdObject = map.get("productId");

        if (productIdObject == null) {
            result.put("result", "fail");
            result.put("msg", "상품 정보가 없습니다.");
            return result;
        }

        // 상품 ID 숫자 및 양수 검증
        try {
            long productId = Long.parseLong(productIdObject.toString());

            if (productId <= 0) {
                result.put("result", "fail");
                result.put("msg", "올바르지 않은 상품 번호입니다.");
                return result;
            }

            map.put("productId", productId);

        } catch (NumberFormatException e) {
            result.put("result", "fail");
            result.put("msg", "올바르지 않은 상품 번호입니다.");
            return result;
        }

        // 논리 삭제
        map.put("productStatus", "DELETE");

        int count = productService.editProductStatus(map);

        if (count > 0) {
            result.put("result", "success");
            result.put("msg", "상품이 삭제되었습니다.");
        } else {
            result.put("result", "fail");
            result.put("msg", "상품 삭제에 실패했습니다. 이미 삭제되었거나 상품 정보가 없습니다.");
        }

        return result;
    }

    // 관리자 상품 상세 정보 및 추가 옵션 조회
    @ResponseBody
    @RequestMapping(value = "/admin/product/view.dox", method = RequestMethod.POST)
    public HashMap<String, Object> adminProductView(@RequestParam HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        // 기존 상품 정보 조회
        Product info = productService.getProductInfo(map);

        result.put("info", info);

        // 상품에 등록된 추가 옵션 그룹 조회
        result.put("productExtraList", productService.getProductExtraList(map));

        // 추가 옵션 그룹에 속한 선택 항목 조회
        result.put("productExtraOptionList", productService.getProductExtraOptionList(map));

        return result;
    }
}
