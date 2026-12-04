
package com.mori.moamong.product.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.mori.moamong.dto.Product;
import com.mori.moamong.dto.ProductExtra;
import com.mori.moamong.dto.ProductExtraOption;
import com.mori.moamong.dto.ProductImage;

@Mapper
public interface ProductMapper {

    // 전체 상품 목록 (최신순)
    List<Product> selectProductListAll(HashMap<String, Object> map);

    // 전체 상품 개수
    int selectProductCountAll(HashMap<String, Object> map);

    // 메인 카테고리에 해당하는 상품목록
    List<Product> selectProductListByMainCategory(HashMap<String, Object> map);

    // 서브 카테고리에 해당하는 상품 목록
    List<Product> selectProductListBySubCategory(HashMap<String, Object> map);

    // 서브 카테고리 상품 총 개수
    int selectProductCountBySubCategory(HashMap<String, Object> map);

    // 상품 하나 조회
    Product selectProductInfo(HashMap<String, Object> map);

    // 해당 상품의 전체 이미지 조회
    List<ProductImage> selectProductImageList(HashMap<String, Object> map);

    // 상품 조회수 증가
    int updateProductViewCount(HashMap<String, Object> map);

    // 상품 추가
    int insertProduct(HashMap<String, Object> map);

    // 상품 추가 시 이미지 추가
    int insertProductImage(HashMap<String, Object> map);

    // 이미지 DB 삭제
    int deleteProductImage(HashMap<String, Object> map);

    // 상품 수정
    int updateProduct(HashMap<String, Object> map);

    // 상품 이미지 순서 수정
    int updateProductImageDisplayOrder(HashMap<String, Object> map);

    // 상품 상태 수정 (판매, 품절, 숨김, 삭제)
    int updateProductStatus(HashMap<String, Object> map);

    // 관리자 상품 목록
    List<Product> selectAdminProductList(HashMap<String, Object> map);

    // 관리자 상품 전체 개수
    int selectAdminProductCount(HashMap<String, Object> map);

    // 고객용 상품 상세 조회
    Product selectCustomerProductInfo(HashMap<String, Object> map);

    // 패키지 구성 상품 선택용 목록
    List<Product> selectPackageProductList(HashMap<String, Object> map);

    // 패키지 구성 상품 선택용 전체 개수
    int selectPackageProductCount(HashMap<String, Object> map);
    
    
    // 단품 추가 옵션 조회
    List<ProductExtra> selectProductExtraList(HashMap<String, Object> map);
    List<ProductExtraOption> selectProductExtraOptionList(HashMap<String, Object> map);

    // 단품 추가 옵션 등록
    int insertProductExtra(HashMap<String, Object> map);
    int insertProductExtraOption(HashMap<String, Object> map);

    // 단품 추가 옵션 삭제
    int deleteProductExtraOption(HashMap<String, Object> map);
    int deleteProductExtra(HashMap<String, Object> map);
}
