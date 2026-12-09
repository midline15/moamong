package com.mori.moamong.notice.service;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.BaseImage;
import com.mori.moamong.dto.Notice;
import com.mori.moamong.notice.mapper.NoticeMapper;

@RequiredArgsConstructor
@Service
public class NoticeService {
    private final NoticeMapper noticeMapper;
    private final CloudinaryService cloudinaryService;

    // 관리자 여부 (ROLE 이 ADMIN 이고 탈퇴 상태가 아니면 true)
    public boolean isAdmin(long memberId) {
        try {
            HashMap<String, Object> map = new HashMap<String, Object>();
            map.put("memberId", memberId);
            return noticeMapper.selectAdminCnt(map) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 공지사항 목록 (검색 + 페이징)
    public HashMap<String, Object> getNoticeList(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            // 페이징 계산
            int page = Integer.parseInt(String.valueOf(map.getOrDefault("page", "1")));
            int pageSize = 10;
            map.put("startNum", (page - 1) * pageSize);
            map.put("pageSize", pageSize);

            List<Notice> list = noticeMapper.selectNoticeList(map);
            int cnt = noticeMapper.selectNoticeCnt(map);

            resultMap.put("list", list);
            resultMap.put("cnt", cnt);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 공지사항 상세 (addView = Y 이면 조회수 +1, 이미지 목록 포함)
    public HashMap<String, Object> getNotice(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            if ("Y".equals(map.get("addView"))) {
                noticeMapper.updateNoticeViewCount(map);
            }

            Notice info = noticeMapper.selectNotice(map);

            if (info == null) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "존재하지 않는 공지사항입니다.");
            } else {
                resultMap.put("info", info);
                resultMap.put("imageList", noticeMapper.selectNoticeImageList(map));
                resultMap.put("result", "success");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 공지사항 등록 (이미지 함께 저장)
    @Transactional
    public HashMap<String, Object> addNotice(
            HashMap<String, Object> map,
            MultipartFile[] imageFiles) {

        HashMap<String, Object> resultMap = new HashMap<>();

        try {
            // 신규 이미지 파일 목록 구성
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                    null,
                    imageFiles == null ? new MultipartFile[0] : imageFiles);

            List<HashMap<String, Object>> uploadedList = new ArrayList<>();

            // Cloudinary 이미지 업로드
            if (!fileList.isEmpty()) {
                uploadedList = cloudinaryService.uploadImages(fileList, "notice");

                // DB 롤백 시 신규 이미지 삭제 예약
                cloudinaryService.registerUploadedImageRollback(uploadedList);
            }

            // 본문 이미지 토큰을 Cloudinary URL로 교체
            replaceNoticeImageTokens(map, uploadedList);

            // 공지사항 등록
            noticeMapper.insertNotice(map);

            // 이미지 정보 DB 저장
            int order = 1;

            for (HashMap<String, Object> image : uploadedList) {
                image.put("noticeId", map.get("noticeId"));
                image.put("displayOrder", order++);

                noticeMapper.insertNoticeImage(image);
            }

            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return resultMap;
    }

    // 공지사항 수정
    @Transactional
    public HashMap<String, Object> updateNotice(
            HashMap<String, Object> map,
            MultipartFile[] imageFiles) {

        HashMap<String, Object> resultMap = new HashMap<>();

        List<HashMap<String, Object>> uploadedList = new ArrayList<>();
        List<BaseImage> deleteImageList = new ArrayList<>();

        try {
            // 기존 이미지 조회
            List<HashMap<String, Object>> oldImageList = noticeMapper.selectNoticeImageList(map);

            // 유지할 이미지 ID
            List<String> keepImageIds = new Gson().fromJson(
                    String.valueOf(map.get("keepImageIds")),
                    new TypeToken<List<String>>() {
                    }.getType());

            if (keepImageIds == null) {
                keepImageIds = new ArrayList<>();
            }

            // 신규 이미지 업로드
            List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                    null,
                    imageFiles == null ? new MultipartFile[0] : imageFiles);

            if (!fileList.isEmpty()) {
                uploadedList = cloudinaryService.uploadImages(fileList, "notice");

                // DB 롤백 시 신규 이미지 삭제 예약
                cloudinaryService.registerUploadedImageRollback(uploadedList);
            }

            // 본문 이미지 토큰을 Cloudinary URL로 교체
            replaceNoticeImageTokens(map, uploadedList);

            // 삭제 대상 기존 이미지 구분 및 DB 삭제
            for (HashMap<String, Object> image : oldImageList) {
                if (!keepImageIds.contains(String.valueOf(image.get("imageId")))) {

                    BaseImage baseImage = new BaseImage();
                    baseImage.setCloudinaryPublicId(
                            (String) image.get("cloudinaryPublicId"));

                    deleteImageList.add(baseImage);

                    HashMap<String, Object> deleteMap = new HashMap<>();
                    deleteMap.put("noticeId", map.get("noticeId"));
                    deleteMap.put("imageId", image.get("imageId"));

                    noticeMapper.deleteNoticeImageById(deleteMap);
                }
            }

            // 공지사항 내용 수정
            noticeMapper.updateNotice(map);

            // 유지 이미지 개수만큼 displayOrder 증가
            int order = 1;

            for (HashMap<String, Object> image : oldImageList) {
                if (keepImageIds.contains(String.valueOf(image.get("imageId")))) {
                    order++;
                }
            }

            // 신규 이미지 DB 저장
            for (HashMap<String, Object> image : uploadedList) {
                image.put("noticeId", map.get("noticeId"));
                image.put("displayOrder", order++);

                noticeMapper.insertNoticeImage(image);
            }

            // 기존 이미지 Cloudinary 삭제는 DB 커밋 이후 처리
            if (!deleteImageList.isEmpty()) {
                cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);
            }

            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return resultMap;
    }

    // 공지사항 삭제
    @Transactional
    public HashMap<String, Object> removeNotice(HashMap<String, Object> map) {

        HashMap<String, Object> resultMap = new HashMap<>();

        try {
            List<HashMap<String, Object>> imageList = noticeMapper.selectNoticeImageList(map);

            List<BaseImage> deleteImageList = new ArrayList<>();

            for (HashMap<String, Object> image : imageList) {
                BaseImage baseImage = new BaseImage();

                baseImage.setCloudinaryPublicId(
                        (String) image.get("cloudinaryPublicId"));

                deleteImageList.add(baseImage);
            }

            noticeMapper.deleteNoticeImage(map);
            noticeMapper.deleteNotice(map);

            if (!deleteImageList.isEmpty()) {
                cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);
            }

            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return resultMap;
    }

    // 본문에 있는 신규 이미지 토큰을 Cloudinary URL로 교체
    private void replaceNoticeImageTokens(
            HashMap<String, Object> map,
            List<HashMap<String, Object>> uploadedList) {

        List<String> imageKeys = new Gson().fromJson(
                String.valueOf(map.get("imageKeys")),
                new TypeToken<List<String>>() {
                }.getType());

        if (imageKeys == null) {
            imageKeys = new ArrayList<>();
        }

        // 파일과 이미지 식별자 개수가 다르면 저장 중단
        if (uploadedList.size() != imageKeys.size()) {
            throw new IllegalArgumentException("이미지 파일과 식별자 개수가 일치하지 않습니다.");
        }

        String content = String.valueOf(map.get("noticeContent"));

        // 업로드된 이미지 URL로 본문 토큰 교체
        for (int i = 0; i < uploadedList.size(); i++) {
            String imageKey = imageKeys.get(i);
            String imageUrl = String.valueOf(uploadedList.get(i).get("imageUrl"));

            String token = "__NOTICE_IMAGE_" + imageKey + "__";

            if (!content.contains(token)) {
                throw new IllegalArgumentException("본문에서 이미지 위치를 찾을 수 없습니다.");
            }

            content = content.replace(token, imageUrl);
        }

        map.put("noticeContent", content);
    }

}
