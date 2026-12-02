
package com.mori.moamong.product.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.BaseImage;
import com.mori.moamong.dto.Product;
import com.mori.moamong.dto.ProductImage;
import com.mori.moamong.product.mapper.ProductMapper;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class ProductService {

    // 상품 DB 작업을 담당하는 Mapper
    private final ProductMapper productMapper;

    // Cloudinary 이미지 업로드 및 삭제를 담당하는 서비스
    private final CloudinaryService cloudinaryService;

    // 전체 상품 목록 조회
    public List<Product> getProductListAll(HashMap<String, Object> map) {
        List<Product> list = new ArrayList<>();
        try {
            int limit = Integer.parseInt(map.get("limit").toString());
            int offset = Integer.parseInt(map.get("offset").toString());
        
            map.put("limit", limit);
            map.put("offset", offset);
        
            list = productMapper.selectProductListAll(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return list;
    }
    
    // 전체 상품 개수 조회 (페이징 계산용)
    public int getProductCountAll(HashMap<String, Object> map) {
        int totalCount = 0;
        try {
            totalCount = productMapper.selectProductCountAll(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return totalCount;
    }

    // 메인 카테고리에 해당하는 상품 목록 조회
    public List<Product> getProductListByMainCategory(HashMap<String, Object> map) {
        List<Product> list = new ArrayList<>();
        try {
            list = productMapper.selectProductListByMainCategory(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return list;
    }

    // 서브 카테고리에 해당하는 상품 목록 조회
    public List<Product> getProductListBySubCategory(HashMap<String, Object> map) {
        List<Product> productList = new ArrayList<>();
        try {
            // 페이지 조회에 필요한 개수와 시작 위치 설정
            int limit = Integer.parseInt(map.get("limit").toString());
            int offset = Integer.parseInt(map.get("offset").toString());

            map.put("limit", limit);
            map.put("offset", offset);

            productList = productMapper.selectProductListBySubCategory(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return productList;
    }

    // 서브 카테고리의 전체 상품 개수 조회 (페이징 계산용)
    public int getProductCountBySubCategory(HashMap<String, Object> map) {
        int totalCount = 0;
        try {
            totalCount = productMapper.selectProductCountBySubCategory(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return totalCount;
    }

    // 상품 정보와 이미지 목록 조회 (관리자용)
    public Product getProductInfo(HashMap<String, Object> map) {
        try {
            // 상품 기본 정보 조회
            Product info = productMapper.selectProductInfo(map);

            if (info != null) {
                // 상품에 연결된 썸네일 및 상세 이미지 조회
                info.setProductImageList(productMapper.selectProductImageList(map));
            }
            return info;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    // 상품 정보와 이미지 목록 조회 (고객용)
    public Product getCustomerProductInfo(HashMap<String, Object> map) {
        try {
            // 고객에게 공개할 수 있는 상품 정보 조회
            Product info = productMapper.selectCustomerProductInfo(map);

            if (info != null) {
                info.setProductImageList(productMapper.selectProductImageList(map));
            }
            return info;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    // 상품 조회수 증가
    public void updateProductViewCount(HashMap<String, Object> map) {
        try {
            productMapper.updateProductViewCount(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    // =========================================================
    // 상품 등록
    // =========================================================

    // 상품 정보와 이미지를 함께 등록
    // DB 등록 중 문제가 발생하면 DB 작업은 롤백하고 Cloudinary 이미지도 정리
    @Transactional(rollbackFor = Exception.class)
    public int addProduct(HashMap<String, Object> map,
            MultipartFile thumbnailImage, MultipartFile[] productImageList) {

        // Cloudinary에 새로 업로드한 이미지 정보
        // DB 작업 실패 시 이 목록을 이용해 이미지를 삭제
        List<HashMap<String, Object>> uploadedList = new ArrayList<>();

        // 이미지 삭제를 위한 트랜잭션 동기화 등록 여부
        boolean synchronizationRegistered = false;

        try {
            // 전달받은 상품 상태값이 올바른지 확인
            validateProductStatus(map, false);

            // 재고 수량에 따라 판매 상태 자동 변경
            applyStockProductStatus(map);

            // 상품 상세 설명이 없으면 빈 문자열로 처리
            String productDescription = map.get("productDescription") == null
                    ? ""
                    : map.get("productDescription").toString();

            // 상세 설명에 삽입된 임시 이미지 주소 목록
            // Summernote 등에 삽입된 이미지 주소를 Cloudinary 주소로 교체하기 위해 사용
            String previewUrlJson = (String) map.get("previewUrlList");

            String[] previewUrlList = previewUrlJson == null || previewUrlJson.isBlank()
                    ? new String[0]
                    : new Gson().fromJson(previewUrlJson, String[].class);

            // 실제 업로드할 파일 중 비어 있지 않은 파일만 추출
            List<MultipartFile> newFileList = cloudinaryService.getValidFileList(productImageList);

            // 화면에서 전달한 임시 이미지 주소 개수와 파일 개수가 일치하는지 확인
            if (previewUrlList.length != newFileList.size()) {
                throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
            }

            // 썸네일과 상세 이미지의 유형 및 표시 순서 구성
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                    thumbnailImage,
                    newFileList.toArray(new MultipartFile[0]));

            // 공통 CloudinaryService를 통해 이미지 업로드
            uploadedList = cloudinaryService.uploadImages(fileList, "product");

            // 상세 설명에 들어 있는 임시 이미지 주소를 Cloudinary 주소로 교체
            int detailIndex = 0;

            for (int i = 0; i < newFileList.size(); i++) {

                // 업로드 목록에서 상세 이미지 위치 확인
                // 썸네일이 있으면 상세 이미지는 1번부터 시작
                HashMap<String, Object> imageMap = uploadedList.get(
                        (thumbnailImage != null && !thumbnailImage.isEmpty() ? 1 : 0)
                                + detailIndex++);

                // 임시 이미지 주소를 실제 Cloudinary 이미지 주소로 변경
                productDescription = productDescription.replace(
                        previewUrlList[i],
                        imageMap.get("imageUrl").toString());
            }

            // 변경된 상세 설명을 상품 정보에 반영
            map.put("productDescription", productDescription);

            // 상품 기본 정보 DB 등록
            int result = productMapper.insertProduct(map);

            if (result <= 0) {
                throw new RuntimeException("상품 등록에 실패했습니다.");
            }

            // 상품 등록 후 생성된 상품 ID 가져오기
            long productId = Long.parseLong(map.get("productId").toString());

            // 업로드한 썸네일 및 상세 이미지 DB 등록
            for (HashMap<String, Object> imageMap : uploadedList) {

                // 상품 이미지와 상품 정보 연결
                imageMap.put("productId", productId);

                // 이미지 URL, Cloudinary Public ID 등의 정보 저장
                productMapper.insertProductImage(imageMap);
            }

            // DB 작업이 롤백되면 Cloudinary 이미지도 삭제하도록 등록
            cloudinaryService.registerUploadedImageRollback(uploadedList);
            synchronizationRegistered = true;

            return result;

        } catch (Exception e) {

            // 트랜잭션 동기화 등록 전에 오류가 발생했다면 직접 이미지 삭제
            if (!synchronizationRegistered) {
                cloudinaryService.deleteUploadedImages(uploadedList);
            }

            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }
    }
    
    // =========================================================
    // 상품 수정
    // =========================================================

    // 상품 정보 수정 및 이미지 추가, 삭제, 순서 변경
    @Transactional(rollbackFor = Exception.class)
    public int editProduct(HashMap<String, Object> map,
            MultipartFile thumbnailImage, MultipartFile[] productImageList) {

        // DB에서 삭제할 기존 이미지 목록
        List<BaseImage> deleteImageList = new ArrayList<>();

        // 이번 수정에서 새로 업로드한 이미지 목록
        List<HashMap<String, Object>> uploadedList = new ArrayList<>();

        // 새 이미지 삭제를 위한 트랜잭션 동기화 등록 여부
        boolean synchronizationRegistered = false;

        try {
            // 상품 ID 확인
            if (map.get("productId") == null) {
                throw new RuntimeException("상품 정보가 없습니다.");
            }

            long productId = Long.parseLong(map.get("productId").toString());

            if (productId <= 0) {
                throw new RuntimeException("올바르지 않은 상품 번호입니다.");
            }

            map.put("productId", productId);

            // 기존 상품 정보 조회
            Product oldProduct = productMapper.selectProductInfo(map);

            if (oldProduct == null) {
                throw new RuntimeException("상품 정보를 찾을 수 없습니다.");
            }

            // 삭제된 상품은 수정할 수 없음
            if ("DELETE".equals(oldProduct.getProductStatus())) {
                throw new RuntimeException("삭제된 상품은 수정할 수 없습니다.");
            }

            // 전달받은 상품 상태값 검증
            validateProductStatus(map, false);

            // 기존 상품 이미지 목록 조회
            List<ProductImage> oldImageList = productMapper.selectProductImageList(map);

            if (oldImageList == null) {
                oldImageList = new ArrayList<>();
            }

            // 이미지 ID를 기준으로 기존 이미지 빠르게 조회할 수 있도록 Map 구성
            HashMap<Long, ProductImage> oldImageMap = new HashMap<>();

            for (ProductImage image : oldImageList) {
                oldImageMap.put(image.getImageId(), image);
            }

            // 화면에서 전달한 최종 이미지 순서 정보
            // 기존 이미지와 새 이미지가 어떤 순서로 배치되는지 확인하는 데이터
            String imageOrderJson = (String) map.get("imageOrderList");

            if (imageOrderJson == null) {
                throw new RuntimeException("상품 이미지 목록이 없습니다.");
            }

            List<HashMap<String, Object>> imageOrderList = new Gson().fromJson(
                    imageOrderJson,
                    new TypeToken<List<HashMap<String, Object>>>() {
                    }.getType());

            if (imageOrderList == null) {
                throw new RuntimeException("상품 이미지 목록이 올바르지 않습니다.");
            }

            // 새로 업로드할 파일만 추출
            List<MultipartFile> newFileList = cloudinaryService.getValidFileList(productImageList);

            // 상세 설명에 삽입된 새 이미지의 임시 주소 목록
            String previewUrlJson = (String) map.get("previewUrlList");

            List<String> previewUrlList = previewUrlJson == null || previewUrlJson.isBlank()
                    ? new ArrayList<>()
                    : new Gson().fromJson(
                            previewUrlJson,
                            new TypeToken<List<String>>() {
                            }.getType());

            // 임시 주소와 실제 파일 개수가 일치하는지 확인
            if (previewUrlList == null
                    || previewUrlList.size() != newFileList.size()) {

                throw new RuntimeException(
                        "이미지 미리보기 정보가 일치하지 않습니다.");
            }

            // 유지할 기존 이미지 ID와 사용한 새 파일 인덱스 관리
            Set<Long> keepImageIdSet = new HashSet<>();
            Set<Integer> usedFileIndexSet = new HashSet<>();

            // 화면에서 전달한 이미지 목록 검증
            for (HashMap<String, Object> image : imageOrderList) {

                String type = String.valueOf(image.get("type"));

                if ("EXISTING".equals(type)) {

                    // 기존 이미지라면 이미지 ID가 있어야 함
                    Object imageIdObject = image.get("imageId");

                    if (!(imageIdObject instanceof Number)) {
                        throw new RuntimeException(
                                "기존 이미지 정보가 올바르지 않습니다.");
                    }

                    long imageId = ((Number) imageIdObject).longValue();

                    // 실제 해당 상품에 속한 상세 이미지인지 확인
                    ProductImage oldImage = oldImageMap.get(imageId);

                    if (oldImage == null
                            || !"DETAIL".equals(oldImage.getImageType())) {

                        throw new RuntimeException(
                                "잘못된 상품 이미지 정보입니다.");
                    }

                    // 같은 이미지가 중복으로 전달되지 않도록 확인
                    if (!keepImageIdSet.add(imageId)) {
                        throw new RuntimeException(
                                "중복된 상품 이미지 정보입니다.");
                    }

                } else if ("NEW".equals(type)) {

                    // 새 이미지라면 업로드 파일의 인덱스가 있어야 함
                    Object fileIndexObject = image.get("fileIndex");

                    if (!(fileIndexObject instanceof Number)) {
                        throw new RuntimeException(
                                "새 이미지 파일 정보가 올바르지 않습니다.");
                    }

                    int fileIndex = ((Number) fileIndexObject).intValue();

                    // 실제 업로드 파일 범위 안에 있는지 확인
                    if (fileIndex < 0 || fileIndex >= newFileList.size()) {
                        throw new RuntimeException(
                                "새 이미지 파일 순서가 올바르지 않습니다.");
                    }

                    // 같은 새 파일을 중복 사용하지 않도록 확인
                    if (!usedFileIndexSet.add(fileIndex)) {
                        throw new RuntimeException(
                                "중복된 새 이미지 파일 정보입니다.");
                    }

                } else {
                    throw new RuntimeException(
                            "올바르지 않은 이미지 유형입니다.");
                }
            }

            // 전달된 새 이미지 파일이 모두 이미지 순서 목록에 포함됐는지 확인
            if (usedFileIndexSet.size() != newFileList.size()) {
                throw new RuntimeException(
                        "상세 이미지 파일 정보가 일치하지 않습니다.");
            }

            // 대표 이미지 삭제 여부 확인
            boolean deleteThumbnail = Boolean.parseBoolean(
                    String.valueOf(map.get("deleteThumbnail")));

            // 썸네일과 상세 이미지의 유형 및 표시 순서 구성
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                    thumbnailImage,
                    newFileList.toArray(new MultipartFile[0]));

            // 공통 CloudinaryService를 통해 이미지 업로드
            uploadedList = cloudinaryService.uploadImages(fileList, "product");

            // 새 이미지가 롤백 시 삭제되도록 트랜잭션 동기화 등록
            cloudinaryService.registerUploadedImageRollback(uploadedList);
            synchronizationRegistered = true;

            // 업로드된 이미지 중 썸네일과 상세 이미지 구분
            HashMap<String, Object> thumbnailMap = null;

            List<HashMap<String, Object>> uploadedDetailList = new ArrayList<>();

            for (HashMap<String, Object> image : uploadedList) {

                if ("THUMBNAIL".equals(image.get("imageType"))) {
                    thumbnailMap = image;

                } else if ("DETAIL".equals(image.get("imageType"))) {
                    uploadedDetailList.add(image);
                }
            }

            // 상품 상세 설명
            String productDescription = map.get("productDescription") == null
                    ? ""
                    : map.get("productDescription").toString();

            // 최종 이미지 목록 순서대로 DB 반영
            int displayOrder = 1;

            for (HashMap<String, Object> image : imageOrderList) {

                String type = String.valueOf(image.get("type"));

                if ("EXISTING".equals(type)) {

                    // 기존 이미지는 DB에 새로 등록하지 않고 표시 순서만 변경
                    long imageId = ((Number) image.get("imageId")).longValue();

                    HashMap<String, Object> updateMap = new HashMap<>();
                    updateMap.put("imageId", imageId);
                    updateMap.put("productId", productId);
                    updateMap.put("displayOrder", displayOrder);

                    productMapper.updateProductImageDisplayOrder(updateMap);

                } else {

                    // 새 이미지는 Cloudinary 업로드 결과에서 가져옴
                    int fileIndex = ((Number) image.get("fileIndex")).intValue();

                    HashMap<String, Object> newImage = uploadedDetailList.get(fileIndex);

                    newImage.put("productId", productId);
                    newImage.put("displayOrder", displayOrder);

                    // 상세 설명의 임시 이미지 주소를 Cloudinary 주소로 변경
                    productDescription = productDescription.replace(
                            previewUrlList.get(fileIndex),
                            newImage.get("imageUrl").toString());

                    // 새 상세 이미지 DB 등록
                    productMapper.insertProductImage(newImage);
                }

                displayOrder++;
            }

            // 최종 이미지 목록에서 제외된 기존 상세 이미지 삭제
            for (ProductImage image : oldImageList) {

                if ("DETAIL".equals(image.getImageType())
                        && !keepImageIdSet.contains(image.getImageId())) {

                    HashMap<String, Object> deleteMap = new HashMap<>();
                    deleteMap.put("imageId", image.getImageId());
                    deleteMap.put("productId", productId);

                    // DB에서 이미지 정보 삭제
                    productMapper.deleteProductImage(deleteMap);

                    // 실제 Cloudinary 이미지는 DB 커밋 후 삭제
                    deleteImageList.add(image);
                }
            }

            // 새 썸네일로 교체하거나 기존 썸네일 삭제 요청이 있는 경우
            if (thumbnailMap != null || deleteThumbnail) {

                for (ProductImage image : oldImageList) {

                    if ("THUMBNAIL".equals(image.getImageType())) {

                        HashMap<String, Object> deleteMap = new HashMap<>();
                        deleteMap.put("imageId", image.getImageId());
                        deleteMap.put("productId", productId);

                        // 기존 썸네일 DB 정보 삭제
                        productMapper.deleteProductImage(deleteMap);

                        // 기존 썸네일 실제 파일은 커밋 이후 삭제
                        deleteImageList.add(image);
                    }
                }

                // 새 썸네일이 있다면 DB에 등록
                if (thumbnailMap != null) {
                    thumbnailMap.put("productId", productId);
                    productMapper.insertProductImage(thumbnailMap);
                }
            }

            // 재고에 따라 상품 판매 상태 자동 변경
            applyStockProductStatus(map);

            // 상품 기본 정보 수정
            map.put("productDescription", productDescription);

            int result = productMapper.updateProduct(map);

            if (result <= 0) {
                throw new RuntimeException(
                        "상품 정보 수정에 실패했습니다.");
            }

            // DB 커밋 성공 후 기존 Cloudinary 이미지 삭제 예약
            cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);

            return result;

        } catch (Exception e) {

            // 이미지 롤백 동기화 등록 전 오류가 발생했다면 직접 새 이미지 삭제
            if (!synchronizationRegistered) {
                cloudinaryService.deleteUploadedImages(uploadedList);
            }

            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    // =========================================================
    // 공통 처리 메서드
    // =========================================================

    // 재고 수량에 따라 상품 판매 상태 자동 변경
    private void applyStockProductStatus(HashMap<String, Object> map) {

        int stockQuantity = Integer.parseInt(
                map.get("stockQuantity").toString());

        // 재고가 없으면 판매 중 상품을 품절로 변경
        if (stockQuantity <= 0
                && "SELLING".equals(map.get("productStatus"))) {

            map.put("productStatus", "SOLD_OUT");

            // 재고가 다시 생기면 품절 상품을 판매 중으로 변경
        } else if (stockQuantity > 0
                && "SOLD_OUT".equals(map.get("productStatus"))) {

            map.put("productStatus", "SELLING");
        }
    }

    // =========================================================
    // 상품 상태 및 관리자 상품 조회
    // =========================================================

    // 상품 상태 수정 (판매, 품절, 숨김, 삭제)
    public int editProductStatus(HashMap<String, Object> map) {

        try {
            if (map.get("productId") == null) {
                return 0;
            }

            // 허용된 상태값인지 확인
            validateProductStatus(map, true);

            return productMapper.updateProductStatus(map);

        } catch (Exception e) {
            System.out.println(e.getMessage());
            return 0;
        }
    }

    // 관리자 상품 목록 조회
    public List<Product> getAdminProductList(HashMap<String, Object> map) {

        List<Product> list = new ArrayList<>();

        try {
            list = productMapper.selectAdminProductList(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        return list;
    }

    // 관리자 상품 전체 개수 조회
    public int getAdminProductCount(HashMap<String, Object> map) {

        int totalCount = 0;

        try {
            totalCount = productMapper.selectAdminProductCount(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        return totalCount;
    }

    // 상품 상태값 검증
    private void validateProductStatus(
            HashMap<String, Object> map, boolean allowDelete) {

        Object statusObject = map.get("productStatus");

        if (statusObject == null) {
            throw new RuntimeException("상품 상태값이 없습니다.");
        }

        String status = statusObject.toString();

        // 기본적으로 허용하는 상품 상태
        boolean validStatus = "SELLING".equals(status)
                || "SOLD_OUT".equals(status)
                || "HIDDEN".equals(status);

        // 상태 변경 기능에서만 DELETE 허용
        if (allowDelete && "DELETE".equals(status)) {
            validStatus = true;
        }

        if (!validStatus) {
            throw new RuntimeException("올바른 상품 상태값이 아닙니다.");
        }
    }

}
