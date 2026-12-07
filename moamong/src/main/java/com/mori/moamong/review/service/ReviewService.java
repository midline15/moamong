
package com.mori.moamong.review.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.Review;
import com.mori.moamong.dto.ReviewImage;
import com.mori.moamong.order.service.OrderService;
import com.mori.moamong.point.service.PointService;
import com.mori.moamong.review.mapper.ReviewMapper;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final PointService pointService;
    private final OrderService orderService;
    private final CloudinaryService cloudinaryService;

    // 나의 리뷰 목록 조회
    public HashMap<String, Object> getMyReviewList(HashMap<String, Object> map) {

        HashMap<String, Object> resultMap = new HashMap<>();

        try {

            Long memberId = getMemberId(map);
            map.put("memberId", memberId);

            List<Review> list = reviewMapper.selectMyReviewList(map);

            for (Review review : list) {

                HashMap<String, Object> imageMap = new HashMap<>();
                imageMap.put("reviewId", review.getReviewId());

                List<ReviewImage> imageList = reviewMapper.selectReviewImageList(imageMap);

                review.setImageList(imageList);
            }

            int count = reviewMapper.selectMyReviewCount(map);

            resultMap.put("list", list);
            resultMap.put("count", count);
            resultMap.put("result", "success");

        } catch (Exception e) {

            resultMap.put("result", "fail");
            resultMap.put("message", "리뷰 목록 조회에 실패했습니다.");

            e.printStackTrace();
        }

        return resultMap;
    }

    // 리뷰 수정
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> editReview(
            HashMap<String, Object> map,
            MultipartFile[] files) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<>();

        Long memberId = getMemberId(map);
        Long reviewId = Long.parseLong(map.get("reviewId").toString());

        // 리뷰 소유자 확인
        HashMap<String, Object> checkMap = new HashMap<>();
        checkMap.put("memberId", memberId);
        checkMap.put("reviewId", reviewId);

        Review review = reviewMapper.selectReview(checkMap);

        if (review == null) {
            resultMap.put("result", "fail");
            resultMap.put("message", "수정할 리뷰가 없거나 권한이 없습니다.");
            return resultMap;
        }

        // 별점 검사
        int rating = Integer.parseInt(map.get("rating").toString());

        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("별점은 1점부터 5점까지 가능합니다.");
        }

        // 리뷰 내용 검사
        String reviewContent = map.get("reviewContent").toString().trim();

        if (reviewContent.isEmpty()) {
            throw new IllegalArgumentException("리뷰 내용을 입력해주세요.");
        }

        map.put("memberId", memberId);
        map.put("reviewId", reviewId);
        map.put("rating", rating);
        map.put("reviewContent", reviewContent);

        // 삭제할 이미지 목록
        String deleteJson = map.get("deleteImageList") == null
                ? "[]"
                : map.get("deleteImageList").toString();

        List<Long> deleteImageList = new Gson().fromJson(
                deleteJson,
                new TypeToken<List<Long>>() {
                }.getType());

        if (deleteImageList == null) {
            deleteImageList = new ArrayList<>();
        }

        // 기존 이미지 조회
        HashMap<String, Object> imageMap = new HashMap<>();
        imageMap.put("reviewId", reviewId);

        List<ReviewImage> currentImageList = reviewMapper.selectReviewImageList(imageMap);

        int remainingCount = currentImageList.size();

        // 삭제 대상 이미지 확인
        for (Long imageId : deleteImageList) {

            boolean exists = currentImageList.stream()
                    .anyMatch(img -> img.getImageId().equals(imageId));

            if (!exists) {
                throw new IllegalArgumentException(
                        "잘못된 이미지 삭제 요청입니다.");
            }
        }

        deleteImageList = deleteImageList.stream()
                .distinct()
                .toList();

        remainingCount -= deleteImageList.size();

        // 신규 이미지 개수 확인
        List<MultipartFile> validFileList = cloudinaryService.getValidFileList(files);

        int newFileCount = validFileList.size();

        // 이미지 최대 3장 제한
        if (remainingCount + newFileCount > 3) {
            throw new IllegalArgumentException(
                    "리뷰 이미지는 최대 3개까지 등록할 수 있습니다.");
        }

        // 신규 이미지 사전 검사
        for (MultipartFile file : validFileList) {

            if (file.getSize() > 5 * 1024 * 1024) {
                throw new IllegalArgumentException(
                        "이미지는 한 장당 5MB 이하만 가능합니다.");
            }

            String originName = file.getOriginalFilename();

            if (originName == null || originName.isBlank()) {
                throw new IllegalArgumentException(
                        "파일명이 올바르지 않습니다.");
            }

            String extName = "";

            int dotIndex = originName.lastIndexOf(".");

            if (dotIndex >= 0) {
                extName = originName.substring(dotIndex).toLowerCase();
            }

            if (!List.of(".jpg", ".jpeg", ".png").contains(extName)) {
                throw new IllegalArgumentException(
                        "JPG, JPEG, PNG 파일만 업로드할 수 있습니다.");
            }

            String contentType = file.getContentType();

            if (!List.of("image/jpeg", "image/png").contains(contentType)) {
                throw new IllegalArgumentException(
                        "JPG, PNG 이미지 파일만 업로드할 수 있습니다.");
            }
        }

        // 리뷰 내용 수정
        int updateCnt = reviewMapper.updateReview(map);

        if (updateCnt == 0) {
            throw new Exception("리뷰 수정에 실패했습니다.");
        }

        // DB에서 삭제할 기존 이미지 목록
        List<ReviewImage> deleteOldImageList = new ArrayList<>();

        if (!deleteImageList.isEmpty()) {

            for (ReviewImage image : currentImageList) {

                if (deleteImageList.contains(image.getImageId())) {
                    deleteOldImageList.add(image);
                }
            }

            // 기존 이미지 DB 삭제
            HashMap<String, Object> deleteMap = new HashMap<>();

            deleteMap.put("reviewId", reviewId);
            deleteMap.put("deleteImageList", deleteImageList);

            reviewMapper.deleteReviewImage(deleteMap);
        }

        // 신규 이미지 Cloudinary 업로드
        List<HashMap<String, Object>> uploadedList = new ArrayList<>();

        if (newFileCount > 0) {

            // 리뷰 이미지는 모두 상세 이미지로 구성
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                    null,
                    validFileList.toArray(new MultipartFile[0]));

            uploadedList = cloudinaryService.uploadImages(
                    fileList,
                    "review");

            // DB 롤백 시 신규 Cloudinary 이미지 삭제 예약
            cloudinaryService.registerUploadedImageRollback(uploadedList);

            // 신규 이미지 DB 등록
            for (HashMap<String, Object> imageMap2 : uploadedList) {

                imageMap2.put("reviewId", reviewId);

                // 기존 이미지 다음 순서부터 등록
                imageMap2.put(
                        "displayOrder",
                        remainingCount + ((Number) imageMap2.get("displayOrder")).intValue());

                reviewMapper.insertReviewImage(imageMap2);
            }
        }

        // DB 커밋 성공 후 기존 Cloudinary 이미지 삭제 예약
        if (!deleteOldImageList.isEmpty()) {
            cloudinaryService.registerOldImageDeletionAfterCommit(
                    deleteOldImageList);
        }

        resultMap.put("result", "success");
        resultMap.put("message", "리뷰가 수정되었습니다.");

        return resultMap;
    }

    // 리뷰 삭제
    // 리뷰 논리삭제로 변경해서 사진 지우는 메소드 제거
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> removeReview(HashMap<String, Object> map) {

        HashMap<String, Object> resultMap = new HashMap<>();

        Long memberId = getMemberId(map);
        Long reviewId = Long.parseLong(map.get("reviewId").toString());

        map.put("memberId", memberId);
        map.put("reviewId", reviewId);

        Review review = reviewMapper.selectReview(map);

        if (review == null) {
            resultMap.put("result", "fail");
            resultMap.put("message", "삭제할 리뷰가 없거나 권한이 없습니다.");
            return resultMap;
        }

        int deleteCnt = reviewMapper.deleteReview(map);

        if (deleteCnt > 0) {
            resultMap.put("result", "success");
            resultMap.put("message", "리뷰가 삭제되었습니다.");
        } else {
            throw new RuntimeException("리뷰 삭제에 실패했습니다.");
        }

        return resultMap;
    }

    // 회원 번호 가져오기 (공백 및 null 문자열 방어)
    private Long getMemberId(HashMap<String, Object> map) {
        if (map == null || map.get("memberId") == null) {
            return null;
        }
        String str = String.valueOf(map.get("memberId")).trim();
        if (str.isEmpty() || "null".equalsIgnoreCase(str)) {
            return null;
        }
        return Long.parseLong(str);
    }

    ///////////////////////////////////////////////////////////////////////////////////
    // 상품 또는 패키지 리뷰 목록 조회
    public List<Review> getReviewList(HashMap<String, Object> map) throws Exception {

        List<Review> reviewList = null;

        try {

            boolean hasProductId = map.get("productId") != null
                    && !map.get("productId").toString().isEmpty();

            boolean hasPackageId = map.get("packageId") != null
                    && !map.get("packageId").toString().isEmpty();

            // 상품 또는 패키지 ID 중 하나만 전달되어야 함
            if (hasProductId == hasPackageId) {
                throw new IllegalArgumentException("상품 또는 패키지 ID를 하나만 전달해야 합니다.");
            }

            // 페이지 번호 및 조회 개수 설정
            int page = map.get("page") == null ? 1
                    : Integer.parseInt(map.get("page").toString());

            int limit = 5;
            int offset = (page - 1) * limit;

            map.put("limit", limit);
            map.put("offset", offset);

            // 리뷰 목록 조회
            reviewList = reviewMapper.selectReviewList(map);

            // 조회된 리뷰가 있는 경우 이미지 조회
            if (reviewList != null && !reviewList.isEmpty()) {

                List<Long> reviewIds = new ArrayList<>();

                for (Review review : reviewList) {
                    reviewIds.add(review.getReviewId());
                }

                HashMap<String, Object> imageMap = new HashMap<>();
                imageMap.put("reviewIds", reviewIds);

                List<ReviewImage> imageList = reviewMapper.selectReviewImageList(imageMap);

                // 리뷰별 이미지 연결
                for (Review review : reviewList) {

                    List<ReviewImage> reviewImageList = new ArrayList<>();

                    for (ReviewImage image : imageList) {
                        if (review.getReviewId().equals(image.getReviewId())) {
                            reviewImageList.add(image);
                        }
                    }

                    review.setImageList(reviewImageList);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }

        return reviewList;
    }

    // 상품 또는 패키지 리뷰 전체 개수 조회
    public int getReviewCount(HashMap<String, Object> map) throws Exception {

        int totalCount = 0;

        try {
            totalCount = reviewMapper.selectReviewCount(map);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }

        return totalCount;
    }

    // 리뷰 작성 가능한 주문 상품 목록 조회
    public HashMap<String, Object> getReviewableOrderItems(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        Long memberId = getMemberId(map);
        map.put("memberId", memberId);
        resultMap.put("result", "success");
        resultMap.put("list", reviewMapper.selectReviewableOrderItems(map));
        return resultMap;
    }

    // 신규 리뷰 등록 (본인 배송완료 미작성 검증 + 별점 + 내용 + 최대 3장 이미지 + 500P 지급)
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> addReview(
            HashMap<String, Object> map,
            MultipartFile[] files) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<>();

        Long memberId = getMemberId(map);

        if (memberId == null) {
            resultMap.put("result", "fail");
            resultMap.put("message", "로그인이 필요합니다.");
            return resultMap;
        }

        map.put("memberId", memberId);

        if (map.get("orderItemId") == null
                || String.valueOf(map.get("orderItemId")).trim().isEmpty()) {

            resultMap.put("result", "fail");
            resultMap.put("message", "리뷰를 작성할 주문 상품 정보가 없습니다.");
            return resultMap;
        }

        // 1. 본인 주문 + 배송완료 + 미작성 검증
        HashMap<String, Object> orderItemInfo = reviewMapper.selectReviewableOrderItemOne(map);

        if (orderItemInfo == null) {
            resultMap.put("result", "fail");
            resultMap.put("message",
                    "배송 완료된 미작성 주문 상품만 리뷰를 등록할 수 있습니다.");
            return resultMap;
        }

        // DB에서 검증된 실제 상품 ID 설정
        map.put("productId", orderItemInfo.get("productId"));
        map.put("packageId", orderItemInfo.get("packageId"));

        // 2. 별점 및 내용 검증
        int rating = map.get("rating") == null
                ? 0
                : Integer.parseInt(String.valueOf(map.get("rating")));

        if (rating < 1 || rating > 5) {
            resultMap.put("result", "fail");
            resultMap.put("message", "별점은 1점부터 5점까지 선택해 주세요.");
            return resultMap;
        }

        String reviewContent = map.get("reviewContent") == null
                ? ""
                : String.valueOf(map.get("reviewContent")).trim();

        if (reviewContent.isEmpty()) {
            resultMap.put("result", "fail");
            resultMap.put("message", "리뷰 내용을 입력해 주세요.");
            return resultMap;
        }

        map.put("rating", rating);
        map.put("reviewContent", reviewContent);

        // 3. 첨부 이미지 사전 검증
        List<MultipartFile> validFileList = cloudinaryService.getValidFileList(files);

        if (validFileList.size() > 3) {
            resultMap.put("result", "fail");
            resultMap.put("message",
                    "리뷰 이미지는 최대 3장까지 등록할 수 있습니다.");
            return resultMap;
        }

        for (MultipartFile file : validFileList) {

            if (file.getSize() > 5 * 1024 * 1024) {
                resultMap.put("result", "fail");
                resultMap.put("message",
                        "이미지는 한 장당 5MB 이하만 가능합니다.");
                return resultMap;
            }

            String originName = file.getOriginalFilename();

            String extName = (originName != null && originName.lastIndexOf(".") >= 0)
                    ? originName.substring(originName.lastIndexOf(".")).toLowerCase()
                    : "";

            if (!List.of(".jpg", ".jpeg", ".png").contains(extName)) {
                resultMap.put("result", "fail");
                resultMap.put("message",
                        "JPG, JPEG, PNG 파일만 업로드할 수 있습니다.");
                return resultMap;
            }
        }

        // 4. 리뷰 기본 정보 DB 등록
        reviewMapper.insertReview(map);

        System.out.println("INSERT 후 map: " + map);
        System.out.println("생성된 reviewId: " + map.get("reviewId"));

        Long reviewId = Long.parseLong(
                String.valueOf(map.get("reviewId")));

        // 5. Cloudinary 이미지 업로드
        if (!validFileList.isEmpty()) {

            // 리뷰 이미지는 모두 상세 이미지로 구성
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                    null,
                    validFileList.toArray(new MultipartFile[0]));

            List<HashMap<String, Object>> uploadedList = cloudinaryService.uploadImages(fileList, "review");

            // DB 롤백 시 신규 Cloudinary 이미지 삭제 예약
            cloudinaryService.registerUploadedImageRollback(uploadedList);

            // 업로드 이미지 DB 등록
            for (HashMap<String, Object> imageMap : uploadedList) {

                imageMap.put("reviewId", reviewId);

                reviewMapper.insertReviewImage(imageMap);
            }
        }

        // 6. 주문 상품 리뷰 작성 여부 변경 (N → Y)
        orderService.toggleOrderItemReviewed(
                Long.parseLong(String.valueOf(map.get("orderItemId"))));

        // 7. 리뷰 작성 포인트 500P 지급 (동일 orderItemId당 최초 1회만 지급)
        try {
            pointService.addPointHistory(
                    memberId,
                    Long.parseLong(String.valueOf(orderItemInfo.get("orderId"))),
                    Long.parseLong(String.valueOf(map.get("orderItemId"))),
                    "EARN",
                    500,
                    "리뷰 작성 포인트");
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 동일 orderItemId로 이미 적립된 경우 -> 포인트 적립 및 알림만 건너뛰고 리뷰 등록은 정상 완료
            System.out.println("중복 리뷰 포인트 지급 차단됨 - orderItemId: " + map.get("orderItemId"));
        }

        resultMap.put("result", "success");
        resultMap.put("message", "리뷰가 등록되었습니다.");

        return resultMap;
    } // <-- addReview 메서드를 닫는 중괄호가 꼭 있어야 합니다!

    // ==========================================
    // 관리자 리뷰
    // ==========================================

    // 관리자 리뷰 목록 조회
    public HashMap<String, Object> getAdminReviewList(HashMap<String, Object> map) {

        HashMap<String, Object> resultMap = new HashMap<>();

        try {

            // 페이지 번호 및 조회 개수 설정
            int page = map.get("page") == null ? 1
                    : Integer.parseInt(map.get("page").toString());

            int limit = 10;
            int offset = (page - 1) * limit;

            map.put("limit", limit);
            map.put("offset", offset);

            // 관리자 리뷰 목록 조회
            List<HashMap<String, Object>> list = reviewMapper.selectAdminReviewList(map);

            // 리뷰 이미지 조회 및 연결
            if (list != null && !list.isEmpty()) {

                List<Long> reviewIds = new ArrayList<>();

                for (HashMap<String, Object> review : list) {
                    reviewIds.add(Long.parseLong(
                            review.get("reviewId").toString()));
                }

                HashMap<String, Object> imageMap = new HashMap<>();
                imageMap.put("reviewIds", reviewIds);

                List<ReviewImage> imageList = reviewMapper.selectReviewImageList(imageMap);

                for (HashMap<String, Object> review : list) {

                    Long reviewId = Long.parseLong(
                            review.get("reviewId").toString());

                    List<ReviewImage> reviewImageList = new ArrayList<>();

                    for (ReviewImage image : imageList) {
                        if (reviewId.equals(image.getReviewId())) {
                            reviewImageList.add(image);
                        }
                    }

                    review.put("imageList", reviewImageList);
                }
            }

            // 전체 리뷰 개수 조회
            int count = reviewMapper.selectAdminReviewCount(map);

            resultMap.put("list", list);
            resultMap.put("count", count);
            resultMap.put("result", "success");

        } catch (Exception e) {

            resultMap.put("result", "fail");
            resultMap.put("message", "관리자 리뷰 목록 조회에 실패했습니다.");

            e.printStackTrace();
        }

        return resultMap;
    }

    // 관리자 리뷰 통계 조회
    public HashMap<String, Object> getAdminReviewStats() {

        return reviewMapper.selectAdminReviewStats();
    }

    // 관리자 리뷰 상태 변경
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> updateAdminReviewStatus(HashMap<String, Object> map) {

        HashMap<String, Object> resultMap = new HashMap<>();

        try {

            int updateCnt = reviewMapper.updateAdminReviewStatus(map);

            if (updateCnt > 0) {
                resultMap.put("result", "success");
                resultMap.put("message", "리뷰 상태가 변경되었습니다.");
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "상태를 변경할 리뷰가 없습니다.");
            }

        } catch (Exception e) {

            resultMap.put("result", "fail");
            resultMap.put("message", "리뷰 상태 변경에 실패했습니다.");

            e.printStackTrace();
        }

        return resultMap;
    }

}
