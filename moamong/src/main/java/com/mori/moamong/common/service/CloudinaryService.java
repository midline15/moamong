
package com.mori.moamong.common.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.mori.moamong.common.mapper.FileMapper;
import com.mori.moamong.dto.BaseImage;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;
    private final FileMapper fileMapper;
    

    // =========================================================
    // 이미지 파일 검증
    // =========================================================

    // 파일 확장자 및 실제 이미지 데이터 검증
    public void validateImage(MultipartFile file) throws Exception {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("업로드할 이미지가 없습니다.");
        }

        // 원본 파일명 가져오기
        String originalName = file.getOriginalFilename();

        // 파일명이 없거나 확장자가 없는 경우 업로드 차단
        if (originalName == null || !originalName.contains(".")) {
            throw new RuntimeException("올바르지 않은 이미지 파일명입니다.");
        }

        // 파일 확장자 추출
        String extension = originalName.substring(
                originalName.lastIndexOf(".")).toLowerCase();

        // 허용된 이미지 확장자인지 확인
        if (!extension.matches("\\.(jpg|jpeg|png|gif|bmp)")) {
            throw new RuntimeException("지원하지 않는 이미지 형식입니다.");
        }

        // 확장자뿐 아니라 실제 이미지 데이터도 확인
        try (ImageInputStream inputStream = ImageIO.createImageInputStream(file.getInputStream())) {

            if (inputStream == null) {
                throw new RuntimeException("이미지 파일을 읽을 수 없습니다.");
            }

            // 실제 이미지 형식을 읽을 수 있는 Reader 확인
            Iterator<ImageReader> readers = ImageIO.getImageReaders(inputStream);

            if (!readers.hasNext()) {
                throw new RuntimeException("올바르지 않은 이미지 파일입니다.");
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(inputStream);

                // 실제 이미지 파일 형식 확인
                String imageFormat = reader.getFormatName().toLowerCase();

                boolean isJpeg = extension.equals(".jpg")
                        || extension.equals(".jpeg");

                // 확장자와 실제 이미지 형식이 다르면 업로드 차단
                if (isJpeg ? !imageFormat.equals("jpeg")
                        : !extension.equals("." + imageFormat)) {

                    throw new RuntimeException(
                            "파일 확장자와 이미지 형식이 일치하지 않습니다.");
                }

                // 실제 이미지 데이터를 읽을 수 있는지 확인
                reader.read(0);

            } finally {
                // 이미지 Reader 자원 해제
                reader.dispose();
            }
        }
    }

    // =========================================================
    // 이미지 업로드
    // =========================================================

    // 이미지 검증 후 Cloudinary에 업로드
    public HashMap<String, Object> uploadImage(
            MultipartFile file, String folder) throws Exception {

        // 이미지 파일 검증
        validateImage(file);

        // Cloudinary 업로드
        Map<?, ?> uploadResult = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "resource_type", "image",
                        "folder", "moamong/" + folder));

        // 업로드 결과 반환
        HashMap<String, Object> result = new HashMap<>();

        result.put("imageUrl", uploadResult.get("secure_url"));
        result.put("publicId", uploadResult.get("public_id"));

        return result;
    }

    // 여러 이미지 Cloudinary 업로드 및 DB 저장 정보 구성
    public List<HashMap<String, Object>> uploadImages(
            List<HashMap<String, Object>> fileList, String folder) {

        // 업로드한 이미지 정보를 담을 목록
        List<HashMap<String, Object>> imageList = new ArrayList<>();

        try {
            if (fileList == null || fileList.isEmpty()) {
                return imageList;
            }

            for (HashMap<String, Object> fileInfo : fileList) {

                MultipartFile file = (MultipartFile) fileInfo.get("file");

                if (file == null || file.isEmpty()) {
                    continue;
                }

                // 이미지 유형과 표시 순서
                String imageType = (String) fileInfo.get("imageType");
                int displayOrder = ((Number) fileInfo.get("displayOrder")).intValue();

                // Cloudinary 업로드
                HashMap<String, Object> uploadResult = uploadImage(file, folder);

                // DB에 저장할 이미지 정보 구성
                HashMap<String, Object> imageMap = new HashMap<>();

                imageMap.put("imageUrl", uploadResult.get("imageUrl"));
                imageMap.put("cloudinaryPublicId", uploadResult.get("publicId"));
                imageMap.put("imageOriginName", file.getOriginalFilename());
                imageMap.put("imageName", uploadResult.get("publicId"));
                imageMap.put("imageSize", String.valueOf(file.getSize()));
                imageMap.put("imageType", imageType);
                imageMap.put("displayOrder", displayOrder);

                imageList.add(imageMap);
            }

            return imageList;

        } catch (Exception e) {

            // 업로드 도중 실패한 경우 지금까지 업로드한 이미지 삭제
            deleteUploadedImages(imageList);

            throw new RuntimeException("이미지 업로드에 실패했습니다.", e);
        }
    }

    // 썸네일과 상세 이미지 파일 목록 구성
    public List<HashMap<String, Object>> createImageFileList(
            MultipartFile thumbnailImage,
            MultipartFile[] detailImageList) {

        List<HashMap<String, Object>> fileList = new ArrayList<>();

        if (thumbnailImage != null && !thumbnailImage.isEmpty()) {
            HashMap<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("file", thumbnailImage);
            fileInfo.put("imageType", "THUMBNAIL");
            fileInfo.put("displayOrder", 0);
            fileList.add(fileInfo);
        }

        int displayOrder = 1;

        if (detailImageList != null) {
            for (MultipartFile file : detailImageList) {
                if (file == null || file.isEmpty()) {
                    continue;
                }

                HashMap<String, Object> fileInfo = new HashMap<>();
                fileInfo.put("file", file);
                fileInfo.put("imageType", "DETAIL");
                fileInfo.put("displayOrder", displayOrder++);
                fileList.add(fileInfo);
            }
        }

        return fileList;
    }

    // =========================================================
    // 이미지 삭제
    // =========================================================

    // Cloudinary 이미지 삭제
    public void deleteImage(String publicId) throws IOException {

        if (publicId == null || publicId.isBlank()) {
            return;
        }

        cloudinary.uploader().destroy(
                publicId,
                ObjectUtils.emptyMap());
    }

    // 이번 작업에서 새로 업로드한 이미지 전체 삭제
    public void deleteUploadedImages(
            List<HashMap<String, Object>> uploadedList) {

        if (uploadedList == null || uploadedList.isEmpty()) {
            return;
        }

        for (HashMap<String, Object> image : uploadedList) {

            // Cloudinary 이미지 고유 ID 가져오기
            Object publicId = image.get("cloudinaryPublicId");

            // Public ID가 없는 이미지는 삭제하지 않음
            if (publicId == null || publicId.toString().isBlank()) {
                continue;
            }

            try {
                deleteImage(publicId.toString());

            } catch (Exception e) {
                System.out.println(
                        "새 Cloudinary 이미지 삭제 실패: " + e.getMessage());
            }
        }
    }

    // 기존 Cloudinary 이미지 삭제
    public void deleteOldImage(BaseImage image) {

        if (image == null
                || image.getCloudinaryPublicId() == null
                || image.getCloudinaryPublicId().isBlank()) {
            return;
        }

        try {
            // DB에서 이미지 사용 여부 확인
            int usedCnt = fileMapper.selectImageUsedCnt(
                    image.getCloudinaryPublicId());

            // 사용 중인 이미지라면 삭제하지 않음
            if (usedCnt > 0) {
                return;
            }

            deleteImage(image.getCloudinaryPublicId());

        } catch (Exception e) {
            System.out.println(
                    "기존 Cloudinary 이미지 삭제 실패: " + e.getMessage());
        }
    }

    // =========================================================
    // 트랜잭션 처리
    // =========================================================

    // DB 트랜잭션 롤백 시 신규 Cloudinary 이미지 삭제 예약
    public void registerUploadedImageRollback(
            List<HashMap<String, Object>> uploadedList) {

        if (uploadedList == null || uploadedList.isEmpty()) {
            return;
        }

        // 트랜잭션 동기화가 활성화되어 있는지 확인
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                    "트랜잭션 동기화가 활성화되어 있지 않습니다.");
        }

        // 원본 목록 변경의 영향을 받지 않도록 복사
        List<HashMap<String, Object>> targetList = new ArrayList<>(uploadedList);

        // DB 트랜잭션 완료 후 실행할 작업 등록
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        // DB 커밋에 실패하거나 롤백된 경우 이미지 삭제
                        if (status != STATUS_COMMITTED) {
                            deleteUploadedImages(targetList);
                        }
                    }
                });
    }

    // DB 커밋 성공 후 기존 Cloudinary 이미지 삭제 예약
    public void registerOldImageDeletionAfterCommit(
            List<? extends BaseImage> imageList) {

        if (imageList == null || imageList.isEmpty()) {
            return;
        }

        // 원본 목록 변경의 영향을 받지 않도록 복사
        List<? extends BaseImage> targetList = new ArrayList<>(imageList);

        // 트랜잭션 동기화가 활성화되어 있는지 확인
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                    "트랜잭션 동기화가 활성화되어 있지 않습니다.");
        }

        // DB 커밋 이후 실행할 작업 등록
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        for (BaseImage image : targetList) {
                            deleteOldImage(image);
                        }
                    }
                });
    }

    // =========================================================
    // 파일 목록 처리
    // =========================================================

    // 업로드 파일 목록에서 null 또는 빈 파일 제외
    public List<MultipartFile> getValidFileList(MultipartFile[] files) {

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

}
