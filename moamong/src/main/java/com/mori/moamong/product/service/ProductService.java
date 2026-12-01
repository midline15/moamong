package com.mori.moamong.product.service;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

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

        List<HashMap<String, Object>> uploadedList = new ArrayList<>();
        boolean synchronizationRegistered = false;

        try {
            validateProductStatus(map, false);
            applyStockProductStatus(map);

            String productDescription = map.get("productDescription") == null
                    ? "" : map.get("productDescription").toString();

            String previewUrlJson = (String) map.get("previewUrlList");
            String[] previewUrlList = previewUrlJson == null || previewUrlJson.isBlank()
                    ? new String[0]
                    : new Gson().fromJson(previewUrlJson, String[].class);

            List<MultipartFile> newFileList = getValidFileList(productImageList);
            if (previewUrlList.length != newFileList.size()) {
                throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
            }

            uploadedList = uploadProductImage(thumbnailImage, newFileList.toArray(new MultipartFile[0]));

            int detailIndex = 0;
            for (int i = 0; i < newFileList.size(); i++) {
                HashMap<String, Object> imageMap = uploadedList.get(
                        (thumbnailImage != null && !thumbnailImage.isEmpty() ? 1 : 0) + detailIndex++);
                productDescription = productDescription.replace(
                        previewUrlList[i], imageMap.get("imageUrl").toString());
            }

            map.put("productDescription", productDescription);
            int result = productMapper.insertProduct(map);
            if (result <= 0) {
                throw new RuntimeException("상품 등록에 실패했습니다.");
            }

            long productId = Long.parseLong(map.get("productId").toString());
            for (HashMap<String, Object> imageMap : uploadedList) {
                imageMap.put("productId", productId);
                productMapper.insertProductImage(imageMap);
            }
            registerUploadedImageRollback(uploadedList);
            synchronizationRegistered = true;
            return result;

        } catch (Exception e) {
            // 신규 이미지 정리 동기화 등록 전 발생한 예외는 직접 삭제
            if (!synchronizationRegistered) {
                deleteUploadedImages(uploadedList);
            }
            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    // 상품 이미지 Cloudinary 업로드
    private List<HashMap<String, Object>> uploadProductImage(
            MultipartFile thumbnailImage, MultipartFile[] productImageList) {

        List<HashMap<String, Object>> imageList = new ArrayList<>();
        try {
            if (thumbnailImage != null && !thumbnailImage.isEmpty()) {
                uploadProductImageFile(thumbnailImage, "THUMBNAIL", 0, imageList);
            }

            int displayOrder = 1;
            if (productImageList != null) {
                for (MultipartFile file : productImageList) {
                    if (file != null && !file.isEmpty()) {
                        uploadProductImageFile(file, "DETAIL", displayOrder++, imageList);
                    }
                }
            }
            return imageList;
        } catch (Exception e) {
            deleteUploadedImages(imageList);
            throw new RuntimeException(e);
        }
    }

    // 이미지 검증 및 Cloudinary 업로드
    private void uploadProductImageFile(MultipartFile file, String imageType,
            int displayOrder, List<HashMap<String, Object>> imageList) throws Exception {

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            throw new RuntimeException("올바르지 않은 이미지 파일명입니다.");
        }

        String extension = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        if (!extension.matches("\\.(jpg|jpeg|png|gif|bmp)")) {
            throw new RuntimeException("지원하지 않는 이미지 형식입니다.");
        }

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
                if (isJpeg ? !imageFormat.equals("jpeg") : !extension.equals("." + imageFormat)) {
                    throw new RuntimeException("파일 확장자와 이미지 형식이 일치하지 않습니다.");
                }
                reader.read(0);
            } finally {
                reader.dispose();
            }
        }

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

    // 신규 Cloudinary 이미지 삭제
    private void deleteUploadedImages(List<HashMap<String, Object>> uploadedList) {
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

    // 신규 이미지: DB 롤백 시 Cloudinary에서 삭제
    private void registerUploadedImageRollback(List<HashMap<String, Object>> uploadedList) {
        List<HashMap<String, Object>> targetList = new ArrayList<>(uploadedList);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    deleteUploadedImages(targetList);
                }
            }
        });
    }

    // 기존 Cloudinary 이미지 삭제 (DB 커밋 이후 실행)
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
            MultipartFile thumbnailImage, MultipartFile[] productImageList) {

        List<ProductImage> deleteImageList = new ArrayList<>();
        List<HashMap<String, Object>> uploadedList = new ArrayList<>();
        boolean synchronizationRegistered = false;

        try {
            if (map.get("productId") == null) {
                throw new RuntimeException("상품 정보가 없습니다.");
            }
            long productId = Long.parseLong(map.get("productId").toString());
            if (productId <= 0) {
                throw new RuntimeException("올바르지 않은 상품 번호입니다.");
            }
            map.put("productId", productId);

            Product oldProduct = productMapper.selectProductInfo(map);
            if (oldProduct == null) {
                throw new RuntimeException("상품 정보를 찾을 수 없습니다.");
            }
            if ("DELETE".equals(oldProduct.getProductStatus())) {
                throw new RuntimeException("삭제된 상품은 수정할 수 없습니다.");
            }
            validateProductStatus(map, false);

            List<ProductImage> oldImageList = productMapper.selectProductImageList(map);
            if (oldImageList == null) {
                oldImageList = new ArrayList<>();
            }

            HashMap<Long, ProductImage> oldImageMap = new HashMap<>();
            for (ProductImage image : oldImageList) {
                oldImageMap.put(image.getImageId(), image);
            }

            String imageOrderJson = (String) map.get("imageOrderList");
            if (imageOrderJson == null) {
                throw new RuntimeException("상품 이미지 목록이 없습니다.");
            }
            List<HashMap<String, Object>> imageOrderList = new Gson().fromJson(
                    imageOrderJson, new TypeToken<List<HashMap<String, Object>>>() { }.getType());
            if (imageOrderList == null) {
                throw new RuntimeException("상품 이미지 목록이 올바르지 않습니다.");
            }

            List<MultipartFile> newFileList = getValidFileList(productImageList);
            String previewUrlJson = (String) map.get("previewUrlList");
            List<String> previewUrlList = previewUrlJson == null || previewUrlJson.isBlank()
                    ? new ArrayList<>()
                    : new Gson().fromJson(previewUrlJson, new TypeToken<List<String>>() { }.getType());
            if (previewUrlList == null || previewUrlList.size() != newFileList.size()) {
                throw new RuntimeException("이미지 미리보기 정보가 일치하지 않습니다.");
            }

            Set<Long> keepImageIdSet = new HashSet<>();
            Set<Integer> usedFileIndexSet = new HashSet<>();
            for (HashMap<String, Object> image : imageOrderList) {
                String type = String.valueOf(image.get("type"));
                if ("EXISTING".equals(type)) {
                    Object imageIdObject = image.get("imageId");
                    if (!(imageIdObject instanceof Number)) {
                        throw new RuntimeException("기존 이미지 정보가 올바르지 않습니다.");
                    }
                    long imageId = ((Number) imageIdObject).longValue();
                    ProductImage oldImage = oldImageMap.get(imageId);
                    if (oldImage == null || !"DETAIL".equals(oldImage.getImageType())) {
                        throw new RuntimeException("잘못된 상품 이미지 정보입니다.");
                    }
                    if (!keepImageIdSet.add(imageId)) {
                        throw new RuntimeException("중복된 상품 이미지 정보입니다.");
                    }
                } else if ("NEW".equals(type)) {
                    Object fileIndexObject = image.get("fileIndex");
                    if (!(fileIndexObject instanceof Number)) {
                        throw new RuntimeException("새 이미지 파일 정보가 올바르지 않습니다.");
                    }
                    int fileIndex = ((Number) fileIndexObject).intValue();
                    if (fileIndex < 0 || fileIndex >= newFileList.size()) {
                        throw new RuntimeException("새 이미지 파일 순서가 올바르지 않습니다.");
                    }
                    if (!usedFileIndexSet.add(fileIndex)) {
                        throw new RuntimeException("중복된 새 이미지 파일 정보입니다.");
                    }
                } else {
                    throw new RuntimeException("올바르지 않은 이미지 유형입니다.");
                }
            }
            if (usedFileIndexSet.size() != newFileList.size()) {
                throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
            }

            boolean deleteThumbnail = Boolean.parseBoolean(String.valueOf(map.get("deleteThumbnail")));
            uploadedList = uploadProductImage(thumbnailImage, newFileList.toArray(new MultipartFile[0]));
            synchronizationRegistered = true;
            registerUploadedImageRollback(uploadedList);

            HashMap<String, Object> thumbnailMap = null;
            List<HashMap<String, Object>> uploadedDetailList = new ArrayList<>();
            for (HashMap<String, Object> image : uploadedList) {
                if ("THUMBNAIL".equals(image.get("imageType"))) {
                    thumbnailMap = image;
                } else if ("DETAIL".equals(image.get("imageType"))) {
                    uploadedDetailList.add(image);
                }
            }

            String productDescription = map.get("productDescription") == null
                    ? "" : map.get("productDescription").toString();
            int displayOrder = 1;
            for (HashMap<String, Object> image : imageOrderList) {
                String type = String.valueOf(image.get("type"));
                if ("EXISTING".equals(type)) {
                    long imageId = ((Number) image.get("imageId")).longValue();
                    HashMap<String, Object> updateMap = new HashMap<>();
                    updateMap.put("imageId", imageId);
                    updateMap.put("productId", productId);
                    updateMap.put("displayOrder", displayOrder);
                    productMapper.updateProductImageDisplayOrder(updateMap);
                } else {
                    int fileIndex = ((Number) image.get("fileIndex")).intValue();
                    HashMap<String, Object> newImage = uploadedDetailList.get(fileIndex);
                    newImage.put("productId", productId);
                    newImage.put("displayOrder", displayOrder);
                    productDescription = productDescription.replace(
                            previewUrlList.get(fileIndex), newImage.get("imageUrl").toString());
                    productMapper.insertProductImage(newImage);
                }
                displayOrder++;
            }
            map.put("productDescription", productDescription);

            // 최종 상세 이미지에서 제외된 기존 이미지 삭제
            for (ProductImage image : oldImageList) {
                if ("DETAIL".equals(image.getImageType())
                        && !keepImageIdSet.contains(image.getImageId())) {
                    HashMap<String, Object> deleteMap = new HashMap<>();
                    deleteMap.put("imageId", image.getImageId());
                    deleteMap.put("productId", productId);
                    productMapper.deleteProductImage(deleteMap);
                    deleteImageList.add(image);
                }
            }

            // 썸네일 교체 또는 삭제
            if (thumbnailMap != null || deleteThumbnail) {
                for (ProductImage image : oldImageList) {
                    if ("THUMBNAIL".equals(image.getImageType())) {
                        HashMap<String, Object> deleteMap = new HashMap<>();
                        deleteMap.put("imageId", image.getImageId());
                        deleteMap.put("productId", productId);
                        productMapper.deleteProductImage(deleteMap);
                        deleteImageList.add(image);
                    }
                }
                if (thumbnailMap != null) {
                    thumbnailMap.put("productId", productId);
                    productMapper.insertProductImage(thumbnailMap);
                }
            }

            applyStockProductStatus(map);
            int result = productMapper.updateProduct(map);
            if (result <= 0) {
                throw new RuntimeException("상품 정보 수정에 실패했습니다.");
            }

            List<ProductImage> oldImagesToDelete = new ArrayList<>(deleteImageList);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (ProductImage image : oldImagesToDelete) {
                        deleteOldImage(image);
                    }
                }
            });
            return result;

        } catch (Exception e) {
            if (!synchronizationRegistered) {
                deleteUploadedImages(uploadedList);
            }
            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    // 비어 있지 않은 업로드 파일만 추출
    private List<MultipartFile> getValidFileList(MultipartFile[] files) {
        List<MultipartFile> fileList = new ArrayList<>();
        if (files != null) {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    fileList.add(file);
                }
            }
        }
        return fileList;
    }

    // 재고에 따른 상품 상태 자동 변경
    private void applyStockProductStatus(HashMap<String, Object> map) {
        int stockQuantity = Integer.parseInt(map.get("stockQuantity").toString());
        if (stockQuantity <= 0 && "SELLING".equals(map.get("productStatus"))) {
            map.put("productStatus", "SOLD_OUT");
        } else if (stockQuantity > 0 && "SOLD_OUT".equals(map.get("productStatus"))) {
            map.put("productStatus", "SELLING");
        }
    }

    // 상품 상태 수정(판매, 매진, 숨김, 삭제)
    public int editProductStatus(HashMap<String, Object> map) {
        try {
            if (map.get("productId") == null) {
                return 0;
            }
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
    private void validateProductStatus(HashMap<String, Object> map, boolean allowDelete) {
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
