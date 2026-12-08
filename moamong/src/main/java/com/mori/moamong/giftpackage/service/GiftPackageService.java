
package com.mori.moamong.giftpackage.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.GiftPackage;
import com.mori.moamong.dto.GiftPackageExtra;
import com.mori.moamong.dto.GiftPackageExtraOption;
import com.mori.moamong.dto.GiftPackageItem;
import com.mori.moamong.dto.GiftPackageItemOption;
import com.mori.moamong.dto.PackageImage;
import com.mori.moamong.giftpackage.mapper.GiftPackageMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GiftPackageService {

    private final GiftPackageMapper giftPackageMapper;
    private final CloudinaryService cloudinaryService;

    private final Gson gson = new Gson();

    // 전체 패키지 목록 조회 (페이징)
    public List<GiftPackage> getPackageListAll(HashMap<String, Object> map) {

        int limit = 12;
        int offset = 0;

        if (map.get("limit") != null) {
            limit = toInt(map.get("limit"));
        }

        if (map.get("offset") != null) {
            offset = toInt(map.get("offset"));
        }

        // 잘못된 값 방어
        if (limit < 1 || limit > 100) {
            limit = 12;
        }

        if (offset < 0) {
            offset = 0;
        }

        map.put("limit", limit);
        map.put("offset", offset);

        return giftPackageMapper.selectPackageListAll(map);
    }

    // 전체 패키지 개수 조회
    public int getPackageCountAll(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageCountAll(map);
    }

    // 패키지 목록 조회
    public List<GiftPackage> getPackageList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageList(map);
    }

    // 등급별 패키지 조회
    public List<GiftPackage> getPackageListByGrade(HashMap<String, Object> map) {

        int page = 1;
        int limit = 9;

        if (map.get("page") != null) {
            page = toInt(map.get("page"));
        }

        int offset = (page - 1) * limit;

        map.put("limit", limit);
        map.put("offset", offset);

        return giftPackageMapper.selectPackageListByGrade(map);
    }

    public int getPackageCountByGrade(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageCountByGrade(map);
    }

    // 패키지 상세 조회
    public GiftPackage getPackageInfo(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageInfo(map);
    }

    // 패키지 조회수 증가
    public void updatePackageViewCount(HashMap<String, Object> map) {
        giftPackageMapper.updatePackageViewCount(map);
    }

    // 관리자 패키지 상세 조회
    public GiftPackage getAdminPackageInfo(HashMap<String, Object> map) {

        // 구성 상품 상태 동기화
        giftPackageMapper.updatePackageStatusByProduct();

        return giftPackageMapper.selectPackageInfo(map);
    }

    // 구성 상품 조회
    public List<GiftPackageItem> getPackageItemList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageItemList(map);
    }

    public List<GiftPackageItem> getAdminPackageItemList(HashMap<String, Object> map) {
        return giftPackageMapper.selectAdminPackageItemList(map);
    }

    // 패키지 옵션 조회
    public List<GiftPackageItemOption> getPackageItemOptionList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageItemOptionList(map);
    }

    // 관리자 패키지 교체 옵션 조회
    public List<GiftPackageItemOption> getAdminPackageItemOptionList(HashMap<String, Object> map) {
        return giftPackageMapper.selectAdminPackageItemOptionList(map);
    }

    public List<GiftPackageExtra> getPackageExtraList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageExtraList(map);
    }

    public List<GiftPackageExtraOption> getPackageExtraOptionList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageExtraOptionList(map);
    }

    // 패키지 추천 정보 조회
    public List<HashMap<String, Object>> getPackageTargetList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageTargetList(map);
    }

    public List<HashMap<String, Object>> getPackagePurposeList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackagePurposeList(map);
    }

    // 패키지 이미지 조회
    public List<PackageImage> getPackageImageList(HashMap<String, Object> map) {
        return giftPackageMapper.selectPackageImageList(map);
    }

    // =========================================================
    // 관리자 패키지 조회
    // =========================================================

    // 관리자 패키지 목록
    public List<HashMap<String, Object>> getAdminPackageList(HashMap<String, Object> map) {

        int page = 1;
        int pageSize = 10;

        if (map.get("page") != null) {
            page = toInt(map.get("page"));
        }

        if (map.get("pageSize") != null) {
            pageSize = toInt(map.get("pageSize"));
        }

        map.put("pageSize", pageSize);
        map.put("offset", (page - 1) * pageSize);

        // 구성 상품 상태 동기화
        giftPackageMapper.updatePackageStatusByProduct();

        return giftPackageMapper.selectAdminPackageList(map);
    }

    public int getAdminPackageCount(HashMap<String, Object> map) {
        return giftPackageMapper.selectAdminPackageCount(map);
    }

    // =========================================================
    // 패키지 등록
    // =========================================================

    @Transactional(rollbackFor = Exception.class)
    public int addPackage(HashMap<String, Object> map, MultipartFile thumbnailImage, MultipartFile[] packageImageList) {

        List<HashMap<String, Object>> uploadedImageList = new ArrayList<>();
        boolean synchronizationRegistered = false;

        try {
            List<HashMap<String, Object>> itemList = parseList(map.get("packageItemList"));
            List<String> targetList = parseStringList(map.get("packageTargetList"));
            List<String> purposeList = parseStringList(map.get("packagePurposeList"));
            List<HashMap<String, Object>> extraList = parseList(map.get("packageExtraList"));

            String packageName = map.get("packageName") == null ? "" : map.get("packageName").toString().trim();

            int packagePrice = toInt(map.get("packagePrice"));

            if (packageName.isEmpty()) {
                throw new RuntimeException("패키지명을 입력하세요.");
            }

            if (packagePrice < 0) {
                throw new RuntimeException("패키지 가격을 확인하세요.");
            }

            if (itemList.isEmpty()) {
                throw new RuntimeException("패키지 구성 상품을 추가하세요.");
            }

            // 판매 상태 검증
            String packageStatus = map.get("packageStatus") == null ? "SELLING"
                    : String.valueOf(map.get("packageStatus")).trim().toUpperCase();

            if (!"SELLING".equals(packageStatus) && !"HIDDEN".equals(packageStatus)) {
                throw new RuntimeException("패키지 판매 상태가 올바르지 않습니다.");
            }

            // 판매중 등록 시 기본 상품 및 변경 상품 검증
            if ("SELLING".equals(packageStatus)) {
                validateAvailablePackageProducts(itemList);
            }

            map.put("packageName", packageName);
            map.put("packageStatus", packageStatus);

            // 구성 상품 및 교체 옵션 검증
            for (HashMap<String, Object> item : itemList) {

                int quantity = toInt(item.get("quantity"));

                if (item.get("productId") == null || quantity < 1) {
                    throw new RuntimeException("구성 상품 정보를 확인하세요.");
                }

                validatePackageItemOptionList(item);
            }

            // 이미지 업로드
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(thumbnailImage,
                    packageImageList);

            uploadedImageList = cloudinaryService.uploadImages(fileList, "giftpackage");

            cloudinaryService.registerUploadedImageRollback(uploadedImageList);
            synchronizationRegistered = true;

            // 패키지 등록
            int result = giftPackageMapper.insertPackage(map);

            if (result <= 0) {
                throw new RuntimeException("패키지 등록에 실패했습니다.");
            }

            Object packageId = map.get("packageId");

            if (packageId == null) {
                throw new RuntimeException("패키지 번호를 가져오지 못했습니다.");
            }

            // 구성 상품 등록
            for (int i = 0; i < itemList.size(); i++) {

                HashMap<String, Object> item = itemList.get(i);

                item.put("packageId", packageId);
                item.put("itemOrder", i + 1);
                item.put("itemRole", item.getOrDefault("itemRole", "MAIN"));

                int itemResult = giftPackageMapper.insertPackageItem(item);

                if (itemResult <= 0) {
                    throw new RuntimeException("구성 상품 등록에 실패했습니다.");
                }

                Object packageItemId = item.get("packageItemId");

                if (packageItemId == null) {
                    throw new RuntimeException("구성 상품 번호를 가져오지 못했습니다.");
                }

                insertPackageItemOptionList(packageItemId, item);
            }

            // 추천 대상 등록
            for (String target : targetList) {

                HashMap<String, Object> targetMap = new HashMap<>();

                targetMap.put("packageId", packageId);
                targetMap.put("targetType", target);

                giftPackageMapper.insertPackageTarget(targetMap);
            }

            // 선물 목적 등록
            for (String purpose : purposeList) {

                HashMap<String, Object> purposeMap = new HashMap<>();

                purposeMap.put("packageId", packageId);
                purposeMap.put("purposeType", purpose);

                giftPackageMapper.insertPackagePurpose(purposeMap);
            }

            // 추가 옵션 등록
            insertExtraList(packageId, extraList);

            // 패키지 이미지 DB 등록
            for (HashMap<String, Object> image : uploadedImageList) {

                image.put("packageId", packageId);

                int imageResult = giftPackageMapper.insertPackageImage(image);

                if (imageResult <= 0) {
                    throw new RuntimeException("패키지 이미지 등록에 실패했습니다.");
                }
            }

            // 구성 상품 상태 동기화
            giftPackageMapper.updatePackageStatusByProduct();

            return result;

        } catch (Exception e) {

            if (!synchronizationRegistered) {
                cloudinaryService.deleteUploadedImages(uploadedImageList);
            }

            throw new RuntimeException(e.getMessage(), e);
        }
    }

    // =========================================================
    // 패키지 수정
    // =========================================================

    @Transactional(rollbackFor = Exception.class)
    public int editPackage(HashMap<String, Object> map, MultipartFile thumbnailImage,
            MultipartFile[] packageImageList) {

        List<HashMap<String, Object>> uploadedImageList = new ArrayList<>();
        List<PackageImage> deleteImageList = new ArrayList<>();

        boolean synchronizationRegistered = false;

        try {
            Object packageId = map.get("packageId");

            if (packageId == null || String.valueOf(packageId).isBlank()) {
                throw new RuntimeException("패키지 번호가 없습니다.");
            }

            // 구성 상품 상태 동기화
            giftPackageMapper.updatePackageStatusByProduct();

            // 기존 패키지 상태 확인
            GiftPackage currentPackage = giftPackageMapper.selectPackageInfo(map);

            if (currentPackage == null) {
                throw new RuntimeException("패키지 정보를 찾을 수 없습니다.");
            }

            String currentStatus = currentPackage.getPackageStatus();

            String requestedStatus = map.get("packageStatus") == null
                    || String.valueOf(map.get("packageStatus")).isBlank() ? currentStatus
                            : String.valueOf(map.get("packageStatus")).trim().toUpperCase();

            if (!"SELLING".equals(requestedStatus) && !"HIDDEN".equals(requestedStatus)
                    && !"SOLD_OUT".equals(requestedStatus)) {
                throw new RuntimeException("패키지 판매 상태가 올바르지 않습니다.");
            }

            // SOLD_OUT은 자동 동기화 상태
            if ("SOLD_OUT".equals(requestedStatus)) {
                requestedStatus = currentStatus;
            }

            // 자동 품절 상태에서는 직접 판매중 전환 불가
            if ("SOLD_OUT".equals(currentStatus) && "SELLING".equals(requestedStatus)) {
                throw new RuntimeException("자동 품절된 패키지는 바로 판매중으로 변경할 수 없습니다. 숨김 처리만 가능합니다.");
            }

            // 기존 이미지 및 구성 상품 조회
            List<PackageImage> oldImageList = giftPackageMapper.selectPackageImageList(map);

            if (oldImageList == null) {
                oldImageList = new ArrayList<>();
            }

            List<GiftPackageItem> oldItemList = giftPackageMapper.selectAdminPackageItemList(map);

            if (oldItemList == null) {
                oldItemList = new ArrayList<>();
            }

            Set<String> oldItemIdSet = new HashSet<>();

            for (GiftPackageItem item : oldItemList) {

                if (item.getPackageItemId() != null) {
                    oldItemIdSet.add(String.valueOf(item.getPackageItemId()));
                }
            }

            List<HashMap<String, Object>> itemList = parseList(map.get("packageItemList"));
            List<String> targetList = parseStringList(map.get("packageTargetList"));
            List<String> purposeList = parseStringList(map.get("packagePurposeList"));
            List<HashMap<String, Object>> extraList = parseList(map.get("packageExtraList"));

            if (itemList.isEmpty()) {
                throw new RuntimeException("패키지 구성 상품을 추가하세요.");
            }

            int packagePrice = toInt(map.get("packagePrice"));

            if (packagePrice < 0) {
                throw new RuntimeException("패키지 가격을 확인하세요.");
            }

            // 판매중 수정 시 기본 상품 및 변경 상품 검증
            if ("SELLING".equals(requestedStatus)) {
                validateAvailablePackageProducts(itemList);
            }

            map.put("packageStatus", requestedStatus);

            // 구성 상품 및 교체 옵션 검증
            for (HashMap<String, Object> item : itemList) {

                int quantity = toInt(item.get("quantity"));

                if (item.get("productId") == null || quantity < 1) {
                    throw new RuntimeException("구성 상품 정보를 확인하세요.");
                }

                validatePackageItemOptionList(item);
            }

            // 상세 이미지 순서 확인
            if (map.get("packageImageOrderList") == null) {
                throw new RuntimeException("상세 이미지 순서 정보가 없습니다.");
            }

            List<HashMap<String, Object>> imageOrderList = parseList(map.get("packageImageOrderList"));

            // 신규 이미지 업로드
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(thumbnailImage,
                    packageImageList);

            uploadedImageList = cloudinaryService.uploadImages(fileList, "giftpackage");

            cloudinaryService.registerUploadedImageRollback(uploadedImageList);
            synchronizationRegistered = true;

            List<HashMap<String, Object>> newThumbnailList = new ArrayList<>();
            List<HashMap<String, Object>> newDetailList = new ArrayList<>();

            for (HashMap<String, Object> image : uploadedImageList) {

                if ("THUMBNAIL".equals(image.get("imageType"))) {
                    newThumbnailList.add(image);

                } else if ("DETAIL".equals(image.get("imageType"))) {
                    newDetailList.add(image);
                }
            }

            // 기존 이미지 정보 정리
            HashMap<String, PackageImage> oldImageMap = new HashMap<>();

            for (PackageImage image : oldImageList) {
                oldImageMap.put(String.valueOf(image.getImageId()), image);
            }

            // 패키지 정보 수정
            int result = giftPackageMapper.updatePackage(map);

            if (result <= 0) {
                throw new RuntimeException("패키지 정보 수정에 실패했습니다.");
            }

            // 구성 상품 수정 및 등록
            Set<String> newItemIdSet = new HashSet<>();

            for (int i = 0; i < itemList.size(); i++) {

                HashMap<String, Object> item = itemList.get(i);

                item.put("packageId", packageId);
                item.put("itemOrder", i + 1);
                item.put("itemRole", item.getOrDefault("itemRole", "MAIN"));

                Object packageItemId = item.get("packageItemId");

                if (packageItemId != null && !String.valueOf(packageItemId).isBlank()
                        && oldItemIdSet.contains(String.valueOf(packageItemId))) {

                    newItemIdSet.add(String.valueOf(packageItemId));

                    int updateResult = giftPackageMapper.updatePackageItem(item);

                    if (updateResult <= 0) {
                        throw new RuntimeException("구성 상품 수정에 실패했습니다.");
                    }

                } else {

                    int insertResult = giftPackageMapper.insertPackageItem(item);

                    if (insertResult <= 0) {
                        throw new RuntimeException("구성 상품 등록에 실패했습니다.");
                    }

                    packageItemId = item.get("packageItemId");

                    if (packageItemId == null) {
                        throw new RuntimeException("구성 상품 번호를 가져오지 못했습니다.");
                    }
                }

                // 기존 교체 옵션 삭제 후 재등록
                HashMap<String, Object> optionDeleteMap = new HashMap<>();

                optionDeleteMap.put("packageId", packageId);
                optionDeleteMap.put("packageItemId", packageItemId);

                giftPackageMapper.deletePackageItemOptionById(optionDeleteMap);

                insertPackageItemOptionList(packageItemId, item);
            }

            // 삭제된 구성 상품 처리
            for (String oldItemId : oldItemIdSet) {

                if (!newItemIdSet.contains(oldItemId)) {

                    HashMap<String, Object> deleteMap = new HashMap<>();

                    deleteMap.put("packageId", packageId);
                    deleteMap.put("packageItemId", oldItemId);

                    giftPackageMapper.deletePackageItemOptionById(deleteMap);
                    giftPackageMapper.deletePackageItemById(deleteMap);
                }
            }

            // 추천 대상 수정
            giftPackageMapper.deletePackageTarget(map);

            for (String target : targetList) {

                HashMap<String, Object> targetMap = new HashMap<>();

                targetMap.put("packageId", packageId);
                targetMap.put("targetType", target);

                giftPackageMapper.insertPackageTarget(targetMap);
            }

            // 선물 목적 수정
            giftPackageMapper.deletePackagePurpose(map);

            for (String purpose : purposeList) {

                HashMap<String, Object> purposeMap = new HashMap<>();

                purposeMap.put("packageId", packageId);
                purposeMap.put("purposeType", purpose);

                giftPackageMapper.insertPackagePurpose(purposeMap);
            }

            // 추가 옵션 수정
            giftPackageMapper.deletePackageExtraOption(map);
            giftPackageMapper.deletePackageExtra(map);

            insertExtraList(packageId, extraList);

            // 이미지 순서 및 유지 처리
            Set<String> keepImageIdSet = new HashSet<>();
            Set<Integer> usedFileIndexSet = new HashSet<>();

            int displayOrder = 1;

            for (HashMap<String, Object> order : imageOrderList) {

                String type = String.valueOf(order.get("type"));

                if ("EXISTING".equals(type)) {

                    String imageId = String.valueOf(toInt(order.get("imageId")));

                    PackageImage oldImage = oldImageMap.get(imageId);

                    if (oldImage == null || !"DETAIL".equals(oldImage.getImageType())) {
                        throw new RuntimeException("이미지 정보가 올바르지 않습니다.");
                    }

                    if (!keepImageIdSet.add(imageId)) {
                        throw new RuntimeException("중복된 이미지 정보가 있습니다.");
                    }

                    HashMap<String, Object> orderMap = new HashMap<>();

                    orderMap.put("packageId", packageId);
                    orderMap.put("imageId", oldImage.getImageId());
                    orderMap.put("displayOrder", displayOrder++);

                    giftPackageMapper.updatePackageImageOrder(orderMap);

                } else if ("NEW".equals(type)) {

                    int fileIndex = toInt(order.get("fileIndex"));

                    if (fileIndex < 0 || fileIndex >= newDetailList.size()) {
                        throw new RuntimeException("새 이미지 순서 정보가 올바르지 않습니다.");
                    }

                    if (!usedFileIndexSet.add(fileIndex)) {
                        throw new RuntimeException("중복된 신규 이미지 정보가 있습니다.");
                    }

                    HashMap<String, Object> newImage = newDetailList.get(fileIndex);

                    newImage.put("packageId", packageId);
                    newImage.put("displayOrder", displayOrder++);

                    int insertResult = giftPackageMapper.insertPackageImage(newImage);

                    if (insertResult <= 0) {
                        throw new RuntimeException("상세 이미지 등록에 실패했습니다.");
                    }

                } else {
                    throw new RuntimeException("이미지 순서 정보가 올바르지 않습니다.");
                }
            }

            // 신규 상세 이미지 순서 확인
            if (usedFileIndexSet.size() != newDetailList.size()) {
                throw new RuntimeException("상세 이미지 순서 정보가 일치하지 않습니다.");
            }

            // 유지되지 않은 기존 상세 이미지 삭제
            for (PackageImage oldImage : oldImageList) {

                if ("DETAIL".equals(oldImage.getImageType())) {

                    String imageId = String.valueOf(oldImage.getImageId());

                    if (!keepImageIdSet.contains(imageId)) {

                        HashMap<String, Object> deleteMap = new HashMap<>();

                        deleteMap.put("packageId", packageId);
                        deleteMap.put("imageId", oldImage.getImageId());

                        int deleteResult = giftPackageMapper.deletePackageImageById(deleteMap);

                        if (deleteResult > 0) {
                            deleteImageList.add(oldImage);
                        }
                    }
                }
            }

            // 썸네일 교체 또는 삭제
            boolean thumbnailRemoved = Boolean.parseBoolean(String.valueOf(map.get("thumbnailRemoved")));

            if ((thumbnailImage != null && !thumbnailImage.isEmpty()) || thumbnailRemoved) {

                for (PackageImage oldImage : oldImageList) {

                    if ("THUMBNAIL".equals(oldImage.getImageType())) {

                        HashMap<String, Object> deleteMap = new HashMap<>();

                        deleteMap.put("packageId", packageId);
                        deleteMap.put("imageId", oldImage.getImageId());

                        int deleteResult = giftPackageMapper.deletePackageImageById(deleteMap);

                        if (deleteResult > 0) {
                            deleteImageList.add(oldImage);
                        }
                    }
                }

                // 신규 썸네일 등록
                for (HashMap<String, Object> image : newThumbnailList) {

                    image.put("packageId", packageId);
                    image.put("displayOrder", 0);

                    int insertResult = giftPackageMapper.insertPackageImage(image);

                    if (insertResult <= 0) {
                        throw new RuntimeException("썸네일 등록에 실패했습니다.");
                    }
                }
            }

            // 구성 상품 상태 동기화
            giftPackageMapper.updatePackageStatusByProduct();

            // 커밋 성공 후 기존 이미지 삭제
            cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);

            return result;

        } catch (Exception e) {

            if (!synchronizationRegistered) {
                cloudinaryService.deleteUploadedImages(uploadedImageList);
            }

            throw new RuntimeException(e.getMessage(), e);
        }
    }

    // =========================================================
    // 패키지 삭제
    // =========================================================

    // 패키지 논리 삭제
    @Transactional
    public int removePackage(HashMap<String, Object> map) {

        if (map.get("packageId") == null) {
            throw new RuntimeException("패키지 번호가 없습니다.");
        }

        return giftPackageMapper.deletePackage(map);
    }

    // =========================================================
    // 구성 상품 검증
    // =========================================================

    // 기본 구성 상품 및 변경 상품 판매 상태와 재고 확인
    private void validateAvailablePackageProducts(List<HashMap<String, Object>> itemList) {

        Set<Long> productIdSet = new HashSet<>();

        for (HashMap<String, Object> item : itemList) {

            String itemRole = String.valueOf(item.getOrDefault("itemRole", "MAIN")).trim().toUpperCase();

            if (!"MAIN".equals(itemRole) && !"SUB".equals(itemRole)) {
                throw new RuntimeException("기본 구성 상품 유형을 확인하세요.");
            }

            // 기본 구성 상품 ID
            Object productId = item.get("productId");

            if (productId == null || String.valueOf(productId).isBlank()) {
                throw new RuntimeException("구성 상품 정보를 확인하세요.");
            }

            try {
                productIdSet.add(new BigDecimal(String.valueOf(productId)).longValueExact());
            } catch (Exception e) {
                throw new RuntimeException("구성 상품 번호가 올바르지 않습니다.");
            }

            // 변경 가능 상품 ID
            List<HashMap<String, Object>> optionList = parseList(item.get("optionList"));

            for (HashMap<String, Object> option : optionList) {

                Object optionProductId = option.get("optionProductId");

                if (optionProductId == null) {
                    optionProductId = option.get("productId");
                }

                if (optionProductId == null || String.valueOf(optionProductId).isBlank()) {
                    throw new RuntimeException("교체 상품 정보를 확인하세요.");
                }

                try {
                    productIdSet.add(new BigDecimal(String.valueOf(optionProductId)).longValueExact());
                } catch (Exception e) {
                    throw new RuntimeException("교체 상품 번호가 올바르지 않습니다.");
                }
            }
        }

        if (productIdSet.isEmpty()) {
            throw new RuntimeException("패키지 구성 상품을 추가하세요.");
        }

        HashMap<String, Object> validationMap = new HashMap<>();

        validationMap.put("productIdList", new ArrayList<>(productIdSet));

        int unavailableCount = giftPackageMapper.selectUnavailablePackageProductCount(validationMap);

        if (unavailableCount > 0) {
            throw new RuntimeException("기본 구성 상품 또는 교체 상품 중 판매 중이 아니거나 재고가 없는 상품이 있습니다. " + "모든 상품의 판매 상태와 재고를 확인하세요.");
        }
    }

    // 구성 상품 교체 옵션 검증
    private void validatePackageItemOptionList(HashMap<String, Object> item) {

        List<HashMap<String, Object>> optionList = parseList(item.get("optionList"));

        for (HashMap<String, Object> option : optionList) {

            Object optionProductId = option.get("optionProductId");

            if (optionProductId == null) {
                optionProductId = option.get("productId");
            }

            if (optionProductId == null || String.valueOf(optionProductId).isBlank()) {
                throw new RuntimeException("교체 상품 정보를 확인하세요.");
            }

            Object additionalPrice = option.get("additionalPrice");

            if (additionalPrice == null || String.valueOf(additionalPrice).isBlank()) {
                throw new RuntimeException("교체 상품 추가 금액을 확인하세요.");
            }
        }
    }

    // 구성 상품 교체 옵션 등록
    private void insertPackageItemOptionList(Object packageItemId, HashMap<String, Object> item) {

        List<HashMap<String, Object>> optionList = parseList(item.get("optionList"));

        for (HashMap<String, Object> option : optionList) {

            Object optionProductId = option.get("optionProductId");

            if (optionProductId == null) {
                optionProductId = option.get("productId");
            }

            Object additionalPrice = option.get("additionalPrice");

            HashMap<String, Object> optionMap = new HashMap<>();

            optionMap.put("packageItemId", packageItemId);
            optionMap.put("optionProductId", optionProductId);
            optionMap.put("additionalPrice",
                    additionalPrice == null || String.valueOf(additionalPrice).isBlank() ? 0 : toInt(additionalPrice));

            int result = giftPackageMapper.insertPackageItemOption(optionMap);

            if (result <= 0) {
                throw new RuntimeException("구성 상품 교체 옵션 등록에 실패했습니다.");
            }
        }
    }

    // =========================================================
    // 추가 옵션 등록
    // =========================================================

    // 추가 옵션 그룹 및 항목 등록
    private void insertExtraList(Object packageId, List<HashMap<String, Object>> extraList) {

        for (int i = 0; i < extraList.size(); i++) {

            HashMap<String, Object> extra = extraList.get(i);

            extra.put("packageId", packageId);
            extra.put("displayOrder", i + 1);

            int result = giftPackageMapper.insertPackageExtra(extra);

            if (result <= 0) {
                throw new RuntimeException("추가 옵션 그룹 등록에 실패했습니다.");
            }

            Object packageExtraId = extra.get("packageExtraId");

            if (packageExtraId == null) {
                throw new RuntimeException("추가 옵션 그룹 번호를 가져오지 못했습니다.");
            }

            List<HashMap<String, Object>> optionList = parseList(extra.get("optionList"));

            for (int j = 0; j < optionList.size(); j++) {

                HashMap<String, Object> option = optionList.get(j);

                option.put("packageExtraId", packageExtraId);
                option.put("displayOrder", j + 1);

                int optionResult = giftPackageMapper.insertPackageExtraOption(option);

                if (optionResult <= 0) {
                    throw new RuntimeException("추가 옵션 선택 항목 등록에 실패했습니다.");
                }
            }
        }
    }

    // =========================================================
    // 공통 변환
    // =========================================================

    // JSON 객체 목록 변환
    private List<HashMap<String, Object>> parseList(Object value) {

        if (value == null || String.valueOf(value).isBlank()) {
            return new ArrayList<>();
        }

        if (value instanceof List<?>) {

            List<HashMap<String, Object>> result = new ArrayList<>();

            for (Object item : (List<?>) value) {

                if (item instanceof Map<?, ?>) {

                    HashMap<String, Object> converted = new HashMap<>();

                    for (Map.Entry<?, ?> entry : ((Map<?, ?>) item).entrySet()) {
                        converted.put(String.valueOf(entry.getKey()), entry.getValue());
                    }

                    result.add(converted);
                }
            }

            return result;
        }

        return gson.fromJson(String.valueOf(value), new TypeToken<List<HashMap<String, Object>>>() {
        }.getType());
    }

    // JSON 문자열 목록 변환
    private List<String> parseStringList(Object value) {

        if (value == null || String.valueOf(value).isBlank()) {
            return new ArrayList<>();
        }

        return gson.fromJson(String.valueOf(value), new TypeToken<List<String>>() {
        }.getType());
    }

    // 정수 변환
    private int toInt(Object value) {
        return new BigDecimal(String.valueOf(value)).intValueExact();
    }
}
