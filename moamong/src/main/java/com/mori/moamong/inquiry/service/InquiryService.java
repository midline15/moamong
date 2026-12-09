package com.mori.moamong.inquiry.service;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.BaseImage;
import com.mori.moamong.dto.Inquiry;
import com.mori.moamong.inquiry.mapper.InquiryMapper;

@RequiredArgsConstructor
@Service
public class InquiryService {
    private final InquiryMapper inquiryMapper;
    private final CloudinaryService cloudinaryService;

    // 관리자 여부 (ROLE 이 ADMIN 이고 탈퇴 상태가 아니면 true)
    public boolean isAdmin(long memberId) {
        try {
            HashMap<String, Object> map = new HashMap<String, Object>();
            map.put("memberId", memberId);
            return inquiryMapper.selectAdminCnt(map) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 비밀글 값 정리 (1 / 0)
    private int secretValue(Object v) {
        String s = String.valueOf(v);
        return ("1".equals(s) || "true".equals(s)) ? 1 : 0;
    }

    // 1:1문의 목록 (전체 공개, 검색 + 페이징)
    public HashMap<String, Object> getInquiryList(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            // 페이징 계산
            int page = Integer.parseInt(String.valueOf(map.getOrDefault("page", "1")));
            int pageSize = 10;
            map.put("startNum", (page - 1) * pageSize);
            map.put("pageSize", pageSize);

            List<Inquiry> list = inquiryMapper.selectInquiryList(map);
            int cnt = inquiryMapper.selectInquiryCnt(map);

            resultMap.put("list", list);
            resultMap.put("cnt", cnt);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 1:1문의 상세 (비밀글은 작성자/관리자만, 이미지 목록 포함)
    public HashMap<String, Object> getInquiry(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            Inquiry info = inquiryMapper.selectInquiry(map);

            if (info == null) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "존재하지 않는 문의입니다.");
                return resultMap;
            }

            boolean secret = Boolean.TRUE.equals(info.getIsSecret());
            boolean owner = String.valueOf(info.getMemberId()).equals(String.valueOf(map.get("viewerId")));
            boolean admin = "Y".equals(map.get("isAdmin"));

            if (secret && !owner && !admin) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "비밀글입니다.");
                return resultMap;
            }

            resultMap.put("info", info);
            resultMap.put("imageList", inquiryMapper.selectInquiryImageList(map));
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 1:1문의 등록 (이미지 함께 저장)
    @Transactional
    public HashMap<String, Object> addInquiry(
            HashMap<String, Object> map,
            MultipartFile[] imageFiles) {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            map.put("isSecret", secretValue(map.get("isSecret")));

            List<HashMap<String, Object>> uploadedList = uploadInquiryImages(map, imageFiles);

            inquiryMapper.insertInquiry(map);

            insertInquiryImages(map, uploadedList);

            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return resultMap;
    }

    // 1:1문의 수정 (작성자만, 답변 대기 상태만)
    @Transactional
    public HashMap<String, Object> updateInquiry(
            HashMap<String, Object> map,
            MultipartFile[] imageFiles) {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            map.put("isSecret", secretValue(map.get("isSecret")));

            // 작성자 및 WAIT 상태 확인
            int cnt = inquiryMapper.updateInquiry(map);

            if (cnt == 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "수정할 수 없는 문의입니다. (답변 완료 또는 권한 없음)");
                return resultMap;
            }

            // 기존 이미지 목록
            List<HashMap<String, Object>> oldImageList = inquiryMapper.selectInquiryImageList(map);

            // 화면에서 유지하기로 한 이미지 ID
            List<Long> keepImageIds = new Gson().fromJson(
                    String.valueOf(map.get("keepImageIds")),
                    new TypeToken<List<Long>>() {
                    }.getType());

            Set<Long> keepImageIdSet = new HashSet<>();

            if (keepImageIds != null) {
                keepImageIdSet.addAll(keepImageIds);
            }

            List<Long> deleteImageIds = new ArrayList<>();
            List<BaseImage> deleteImageList = new ArrayList<>();

            for (HashMap<String, Object> img : oldImageList) {
                long imageId = ((Number) img.get("imageId")).longValue();

                if (!keepImageIdSet.contains(imageId)) {
                    deleteImageIds.add(imageId);

                    BaseImage image = new BaseImage();
                    image.setCloudinaryPublicId(
                            (String) img.get("cloudinaryPublicId"));

                    deleteImageList.add(image);
                }
            }

            // 삭제 대상으로 선택된 기존 이미지 DB 기록 제거
            if (!deleteImageIds.isEmpty()) {
                map.put("imageIds", deleteImageIds);
                inquiryMapper.deleteInquiryImageByIds(map);
            }

            // 신규 이미지 업로드 및 본문 토큰 URL 교체
            List<HashMap<String, Object>> uploadedList = uploadInquiryImages(map, imageFiles);

            // 교체된 본문 내용 다시 저장
            inquiryMapper.updateInquiry(map);

            // 신규 이미지 DB 저장
            insertInquiryImages(map, uploadedList);

            // DB 커밋 후 삭제 대상 기존 Cloudinary 이미지 삭제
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

    // 1:1문의 답변 등록/수정 (관리자, 컨트롤러에서 권한 확인함)
    public HashMap<String, Object> answerInquiry(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            inquiryMapper.updateInquiryAnswer(map);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 1:1문의 삭제 (작성자 또는 관리자, 이미지 기록도 함께 삭제)
    @Transactional
    public HashMap<String, Object> removeInquiry(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            Inquiry info = inquiryMapper.selectInquiry(map);

            if (info == null) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "존재하지 않는 문의입니다.");
                return resultMap;
            }

            boolean owner = String.valueOf(info.getMemberId())
                    .equals(String.valueOf(map.get("viewerId")));
            boolean admin = "Y".equals(map.get("isAdmin"));

            if (!owner && !admin) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "회원님이 작성한 문의만 삭제할 수 있어요.");
                return resultMap;
            }

            // 삭제할 이미지 목록 조회
            List<HashMap<String, Object>> oldImageList = inquiryMapper.selectInquiryImageList(map);

            List<BaseImage> deleteImageList = new ArrayList<>();

            for (HashMap<String, Object> img : oldImageList) {
                BaseImage image = new BaseImage();
                image.setCloudinaryPublicId(
                        (String) img.get("cloudinaryPublicId"));

                deleteImageList.add(image);
            }

            // DB 이미지 기록 및 문의 삭제
            inquiryMapper.deleteInquiryImage(map);
            inquiryMapper.deleteInquiry(map);

            // DB 커밋 후 Cloudinary 이미지 삭제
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

    // 신규 이미지 Cloudinary 업로드 및 본문 토큰 교체
    private List<HashMap<String, Object>> uploadInquiryImages(
            HashMap<String, Object> map,
            MultipartFile[] imageFiles) {

        List<MultipartFile> validFileList = cloudinaryService.getValidFileList(imageFiles);

        List<HashMap<String, Object>> uploadedList = new ArrayList<>();

        if (validFileList.isEmpty()) {
            return uploadedList;
        }

        List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(
                null,
                validFileList.toArray(new MultipartFile[0]));

        uploadedList = cloudinaryService.uploadImages(fileList, "inquiry");

        // DB 롤백 시 신규 Cloudinary 이미지 삭제
        cloudinaryService.registerUploadedImageRollback(uploadedList);

        Object imageKeysJson = map.get("imageKeys");

        List<String> imageKeys = new Gson().fromJson(
                String.valueOf(imageKeysJson),
                new TypeToken<List<String>>() {
                }.getType());

        if (imageKeys == null || imageKeys.size() != uploadedList.size()) {
            throw new IllegalArgumentException("문의 이미지 정보가 일치하지 않습니다.");
        }

        String content = String.valueOf(map.get("inqContent"));

        for (int i = 0; i < uploadedList.size(); i++) {
            HashMap<String, Object> image = uploadedList.get(i);

            String token = "__INQUIRY_IMAGE_" + imageKeys.get(i) + "__";

            if (!content.contains(token)) {
                throw new IllegalArgumentException("문의 본문에서 이미지 정보를 찾을 수 없습니다.");
            }

            content = content.replace(token, String.valueOf(image.get("imageUrl")));
        }

        map.put("inqContent", content);

        return uploadedList;
    }

    // Cloudinary 이미지 정보를 INQ_IMAGE에 저장
    private void insertInquiryImages(
            HashMap<String, Object> map,
            List<HashMap<String, Object>> uploadedList) {

        // 기존 이미지의 마지막 순서 확인
        List<HashMap<String, Object>> existingImageList = inquiryMapper.selectInquiryImageList(map);

        int order = 1;

        for (HashMap<String, Object> image : existingImageList) {
            Object displayOrder = image.get("displayOrder");

            if (displayOrder instanceof Number) {
                order = Math.max(order, ((Number) displayOrder).intValue() + 1);
            }
        }

        // 신규 이미지 저장
        for (HashMap<String, Object> image : uploadedList) {
            image.put("inqId", map.get("inqId"));
            image.put("displayOrder", order++);

            inquiryMapper.insertInquiryImage(image);
        }
    }
}
