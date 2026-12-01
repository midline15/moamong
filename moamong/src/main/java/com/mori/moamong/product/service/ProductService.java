
package com.mori.moamong.product.service;

import lombok.RequiredArgsConstructor;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.Product;
import com.mori.moamong.dto.ProductImage;
import com.mori.moamong.product.mapper.ProductMapper;

@RequiredArgsConstructor
@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final CloudinaryService cloudinaryService;

    public List<Product> getProductListByMainCategory(HashMap<String, Object> map) {
        List<Product> list = new ArrayList<>();

        try {
            list = productMapper.selectProductListByMainCategory(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        return list;
    }

    public List<Product> getProductListBySubCategory(HashMap<String, Object> map) {
        List<Product> productList = new ArrayList<>();

        try {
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

    public int getProductCountBySubCategory(HashMap<String, Object> map) {
        int totalCount = 0;

        try {
            totalCount = productMapper.selectProductCountBySubCategory(map);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        return totalCount;
    }

    // 상품 정보 조회 (관리자용)
    public Product getProductInfo(HashMap<String, Object> map) {

        try {
            Product info = productMapper.selectProductInfo(map);

            if (info != null) {
                info.setProductImageList(productMapper.selectProductImageList(map));
            }

            return info;

        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    // 상품 정보 조회 (고객용)
    public Product getCustomerProductInfo(HashMap<String, Object> map) {

        try {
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

    // 상품 등록 및 이미지 업로드
    @Transactional(rollbackFor = Exception.class)
    public int addProduct(HashMap<String, Object> map,
            MultipartFile thumbnailImage, MultipartFile[] productImageList) {

        int result = 0;
        List<HashMap<String, Object>> imageList = new ArrayList<>();

        try {
            // 등록 가능한 상태값 확인
            validateProductStatus(map, false);

            // 상품 상세 설명 임시 보관
            String productDescription = (String) map.get("productDescription");

            if (productDescription == null) {
                productDescription = "";
            }

            // 상세 이미지 미리보기 URL 목록
            String previewUrlJson = (String) map.get("previewUrlList");

            String[] previewUrlList = new Gson().fromJson(
                    previewUrlJson, String[].class);

            // 상세 이미지 파일 정보 확인
            if (productImageList != null && productImageList.length > 0) {

                if (previewUrlList == null
                        || previewUrlList.length != productImageList.length) {
                    throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
                }
            }

            // Cloudinary 이미지 업로드
            if ((thumbnailImage != null && !thumbnailImage.isEmpty())
                    || productImageList != null) {

                imageList = uploadProductImage(
                        thumbnailImage,
                        productImageList != null
                                ? productImageList
                                : new MultipartFile[0]);
            }

            // 상세 이미지 미리보기 URL을 Cloudinary URL로 변경
            if (productImageList != null && previewUrlList != null) {

                int imageMapIndex = thumbnailImage != null && !thumbnailImage.isEmpty() ? 1 : 0;

                for (int i = 0; i < productImageList.length; i++) {

                    MultipartFile file = productImageList[i];

                    if (file == null || file.isEmpty()) {
                        continue;
                    }

                    HashMap<String, Object> imageMap = imageList.get(imageMapIndex++);

                    productDescription = productDescription.replace(
                            previewUrlList[i],
                            imageMap.get("imageUrl").toString());
                }
            }

            map.put("productDescription", productDescription);

            // 상품 등록
            result = productMapper.insertProduct(map);

            if (result > 0) {

                long productId = Long.parseLong(map.get("productId").toString());

                // 이미지 정보 DB 등록
                for (HashMap<String, Object> imageMap : imageList) {

                    imageMap.put("productId", productId);

                    productMapper.insertProductImage(imageMap);
                }

            } else {
                throw new RuntimeException("상품 등록에 실패했습니다.");
            }

        } catch (Exception e) {

            System.out.println(e.getMessage());

            // DB 처리 실패 시 Cloudinary 이미지 삭제
            deleteUploadedImages(imageList);

            throw new RuntimeException(e);
        }

        return result;
    }

    // 상품 이미지 Cloudinary 업로드
    private List<HashMap<String, Object>> uploadProductImage(
            MultipartFile thumbnailImage,
            MultipartFile[] productImageList) {

        List<HashMap<String, Object>> imageList = new ArrayList<>();

        try {

            // 썸네일 이미지 업로드
            if (thumbnailImage != null && !thumbnailImage.isEmpty()) {

                uploadProductImageFile(
                        thumbnailImage, "THUMBNAIL", 0, imageList);
            }

            // 상세 이미지 업로드
            int displayOrder = 1;

            if (productImageList != null) {

                for (MultipartFile file : productImageList) {

                    if (file != null && !file.isEmpty()) {

                        uploadProductImageFile(
                                file, "DETAIL", displayOrder++, imageList);
                    }
                }
            }

        } catch (Exception e) {

            System.out.println(e.getMessage());

            // 일부 이미지 업로드 후 실패한 경우 업로드된 이미지 정리
            deleteUploadedImages(imageList);

            throw new RuntimeException(e);
        }

        return imageList;
    }

    // 이미지 검증 및 Cloudinary 업로드
    private void uploadProductImageFile(
            MultipartFile file,
            String imageType,
            int displayOrder,
            List<HashMap<String, Object>> imageList) throws Exception {

        String originalName = file.getOriginalFilename();

        // 파일명 확인
        if (originalName == null || !originalName.contains(".")) {
            throw new RuntimeException("올바르지 않은 이미지 파일명입니다.");
        }

        String extension = originalName
                .substring(originalName.lastIndexOf("."))
                .toLowerCase();

        // 허용 확장자 확인
        if (!extension.matches("\\.(jpg|jpeg|png|gif|bmp)")) {
            throw new RuntimeException("지원하지 않는 이미지 형식입니다.");
        }

        // 실제 이미지 형식 확인
        try (ImageInputStream inputStream = ImageIO.createImageInputStream(file.getInputStream())) {

            if (inputStream == null) {
                throw new RuntimeException("이미지 파일을 읽을 수 없습니다.");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(inputStream);

            if (!readers.hasNext()) {
                throw new RuntimeException("올바르지 않은 이미지 파일입니다.");
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(inputStream);

                String imageFormat = reader.getFormatName().toLowerCase();

                boolean isJpeg = extension.equals(".jpg") || extension.equals(".jpeg");

                if (isJpeg
                        ? !imageFormat.equals("jpeg")
                        : !extension.equals("." + imageFormat)) {

                    throw new RuntimeException(
                            "파일 확장자와 이미지 형식이 일치하지 않습니다.");
                }

                reader.read(0);

            } finally {
                reader.dispose();
            }
        }

        // Cloudinary 업로드
        HashMap<String, Object> uploadResult = cloudinaryService.uploadImage(file);

        HashMap<String, Object> imageMap = new HashMap<>();

        imageMap.put("imageUrl", uploadResult.get("imageUrl"));
        imageMap.put("cloudinaryPublicId", uploadResult.get("publicId"));
        imageMap.put("imageOriginName", originalName);
        imageMap.put("imageName", uploadResult.get("publicId"));
        imageMap.put("imageSize", String.valueOf(file.getSize()));
        imageMap.put("imageType", imageType);
        imageMap.put("displayOrder", displayOrder);

        imageList.add(imageMap);
    }

    // 새 이미지 삭제 (DB 롤백 이후 실행)
    private void deleteUploadedImages(
            List<HashMap<String, Object>> uploadedList) {

        if (uploadedList == null || uploadedList.isEmpty()) {
            return;
        }

        for (HashMap<String, Object> image : uploadedList) {

            Object publicId = image.get("cloudinaryPublicId");

            if (publicId == null || publicId.toString().isBlank()) {
                continue;
            }

            try {
                cloudinaryService.deleteImage(publicId.toString());
            } catch (Exception e) {
                System.out.println("새 Cloudinary 이미지 삭제 실패: " + e.getMessage());
            }
        }
    }

    // 기존 이미지 삭제
    // Cloudinary 이미지와 기존 로컬 이미지를 구분하여 삭제
    // 기존 이미지 삭제 (DB 커밋 이후 실행)
    private void deleteOldImage(ProductImage image) {

        if (image == null || image.getCloudinaryPublicId() == null
                || image.getCloudinaryPublicId().isBlank()) {
            return;
        }

        try {
            cloudinaryService.deleteImage(image.getCloudinaryPublicId());
        } catch (Exception e) {
            System.out.println("기존 Cloudinary 이미지 삭제 실패: " + e.getMessage());
        }
    }

    // 상품 수정 및 이미지 교체
    @Transactional(rollbackFor = Exception.class)
    public int editProduct(HashMap<String, Object> map,
            MultipartFile thumbnailImage,
            MultipartFile[] productImageList) {

        // DB에서 삭제할 기존 이미지 목록
        List<ProductImage> deleteImageList = new ArrayList<>();

        // 새로 업로드한 이미지 목록
        final List<HashMap<String, Object>> uploadedList = new ArrayList<>();

        // 트랜잭션 동기화 등록 여부
        boolean synchronizationRegistered = false;

        try {

            // 상품 ID 확인
            if (map.get("productId") == null) {
                throw new RuntimeException("상품 정보가 없습니다.");
            }

            // 기존 상품 조회
            Product oldProduct = productMapper.selectProductInfo(map);

            if (oldProduct == null) {
                throw new RuntimeException("상품 정보를 찾을 수 없습니다.");
            }

            // 삭제된 상품 수정 방지
            if ("DELETE".equals(oldProduct.getProductStatus())) {
                throw new RuntimeException("삭제된 상품은 수정할 수 없습니다.");
            }

            // 수정 가능한 상태값 확인
            validateProductStatus(map, false);

            // 기존 상품 이미지 조회
            List<ProductImage> oldImageList = productMapper.selectProductImageList(map);

            // 상품 상세 설명
            String productDescription = (String) map.get("productDescription");

            if (productDescription == null) {
                productDescription = "";
            }

            HashMap<Long, ProductImage> oldImageMap = new HashMap<>();

            for (ProductImage image : oldImageList) {
                oldImageMap.put(image.getImageId(), image);
            }

            // 최종 상세 이미지 목록 파싱
            String imageListJson = (String) map.get("imageList");

            List<HashMap<String, Object>> imageList = new Gson().fromJson(
                    imageListJson,
                    new TypeToken<List<HashMap<String, Object>>>() {
                    }.getType());

            if (imageList == null) {
                throw new RuntimeException("상품 이미지 목록이 없습니다.");
            }

            // 새 이미지 파일 목록 정리
            List<MultipartFile> newFileList = new ArrayList<>();

            if (productImageList != null) {
                for (MultipartFile file : productImageList) {
                    if (file != null && !file.isEmpty()) {
                        newFileList.add(file);
                    }
                }
            }

            // 상세 이미지 미리보기 주소 목록 파싱
            String previewUrlJson = (String) map.get("previewUrlList");

            List<String> previewUrlList = new Gson().fromJson(
                    previewUrlJson,
                    new TypeToken<List<String>>() {
                    }.getType());

            if (previewUrlList == null
                    || previewUrlList.size() != newFileList.size()) {

                throw new RuntimeException(
                        "상세 이미지 미리보기 목록이 일치하지 않습니다.");
            }

            // 새 이미지 개수 확인
            int newImageCount = 0;

            for (HashMap<String, Object> image : imageList) {
                if (Boolean.TRUE.equals(image.get("isNew"))) {
                    newImageCount++;
                }
            }

            if (newImageCount != newFileList.size()) {
                throw new RuntimeException("이미지 파일 목록이 일치하지 않습니다.");
            }

            // 썸네일 및 새 상세 이미지 Cloudinary 업로드
            uploadedList.addAll(
                    uploadProductImage(
                            thumbnailImage,
                            newFileList.toArray(new MultipartFile[0])));

            // 트랜잭션 완료 후 이미지 정리
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {

                            // DB 커밋 성공 후 기존 이미지 삭제
                            for (ProductImage image : deleteImageList) {
                                deleteOldImage(image);
                            }
                        }

                        @Override
                        public void afterCompletion(int status) {

                            // DB 롤백 시 새 이미지 삭제
                            if (status != STATUS_COMMITTED) {
                                deleteUploadedImages(uploadedList);
                            }
                        }
                    });

            synchronizationRegistered = true;

            // 업로드된 상세 이미지와 썸네일 구분
            HashMap<String, Object> thumbnailMap = null;

            List<HashMap<String, Object>> uploadedDetailList = new ArrayList<>();

            for (HashMap<String, Object> image : uploadedList) {

                if ("THUMBNAIL".equals(image.get("imageType"))) {
                    thumbnailMap = image;
                } else {
                    uploadedDetailList.add(image);
                }
            }

            // 최종 목록에 포함된 기존 이미지 ID
            List<Long> keepImageIdList = new ArrayList<>();

            int newImageIndex = 0;

            // 최종 상세 이미지 반영
            for (HashMap<String, Object> image : imageList) {

                int displayOrder = ((Number) image.get("displayOrder")).intValue();

                if (Boolean.TRUE.equals(image.get("isNew"))) {

                    // 새 이미지 등록
                    HashMap<String, Object> newImage = uploadedDetailList.get(newImageIndex);

                    newImage.put("productId", map.get("productId"));
                    newImage.put("displayOrder", displayOrder);

                    // 상세 설명의 미리보기 주소를 Cloudinary 주소로 변경
                    productDescription = productDescription.replace(
                            previewUrlList.get(newImageIndex),
                            newImage.get("imageUrl").toString());

                    productMapper.insertProductImage(newImage);

                    newImageIndex++;

                } else {

                    // 기존 이미지 유지 및 순서 변경
                    Long imageId = ((Number) image.get("imageId")).longValue();

                    ProductImage oldImage = oldImageMap.get(imageId);

                    if (oldImage == null
                            || !"DETAIL".equals(oldImage.getImageType())) {

                        throw new RuntimeException(
                                "잘못된 상품 이미지 정보입니다.");
                    }

                    if (keepImageIdList.contains(imageId)) {
                        throw new RuntimeException(
                                "중복된 상품 이미지 정보입니다.");
                    }

                    keepImageIdList.add(imageId);

                    HashMap<String, Object> updateMap = new HashMap<>();

                    updateMap.put("imageId", imageId);
                    updateMap.put("productId", map.get("productId"));
                    updateMap.put("displayOrder", displayOrder);

                    productMapper.updateProductImageDisplayOrder(updateMap);
                }
            }

            map.put("productDescription", productDescription);

            // 최종 목록에서 제외된 기존 상세 이미지 삭제
            for (ProductImage image : oldImageList) {

                if ("DETAIL".equals(image.getImageType())
                        && !keepImageIdList.contains(image.getImageId())) {

                    HashMap<String, Object> deleteMap = new HashMap<>();

                    deleteMap.put("imageId", image.getImageId());
                    deleteMap.put("productId", map.get("productId"));

                    productMapper.deleteProductImage(deleteMap);

                    // DB 커밋 후 실제 이미지 삭제
                    deleteImageList.add(image);
                }
            }

            // 대표 이미지 삭제 여부
            boolean deleteThumbnail = Boolean.parseBoolean(
                    String.valueOf(map.get("deleteThumbnail")));

            // 새 썸네일이 있거나 삭제 요청이 있다면 기존 썸네일 삭제
            if (thumbnailMap != null || deleteThumbnail) {

                for (ProductImage image : oldImageList) {

                    if ("THUMBNAIL".equals(image.getImageType())) {

                        HashMap<String, Object> deleteMap = new HashMap<>();

                        deleteMap.put("imageId", image.getImageId());
                        deleteMap.put("productId", map.get("productId"));

                        productMapper.deleteProductImage(deleteMap);

                        // DB 커밋 후 실제 이미지 삭제
                        deleteImageList.add(image);
                    }
                }

                // 새 썸네일 등록
                if (thumbnailMap != null) {

                    thumbnailMap.put("productId", map.get("productId"));

                    productMapper.insertProductImage(thumbnailMap);
                }
            }

            // 상품 정보 수정
            int result = productMapper.updateProduct(map);

            if (result <= 0) {
                throw new RuntimeException("상품 정보 수정에 실패했습니다.");
            }

            return result;

        } catch (Exception e) {

            System.out.println(e.getMessage());

            // 트랜잭션 동기화 등록 전에 실패했다면 직접 새 이미지 정리
            if (!synchronizationRegistered) {
                deleteUploadedImages(uploadedList);
            }

            throw new RuntimeException(e);
        }
    }

    // 상품 상태 수정(판매, 매진, 숨김, 삭제)
    public int editProductStatus(HashMap<String, Object> map) {

        try {

            // 상품 ID 확인
            if (map.get("productId") == null) {
                return 0;
            }

            // 상태값 확인
            validateProductStatus(map, true);

            // 상태 변경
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

        boolean validStatus = "SELLING".equals(status)
                || "SOLD_OUT".equals(status)
                || "HIDDEN".equals(status);

        if (allowDelete && "DELETE".equals(status)) {
            validStatus = true;
        }

        if (!validStatus) {
            throw new RuntimeException("올바른 상품 상태값이 아닙니다.");
        }
    }
}
