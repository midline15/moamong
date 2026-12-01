package com.mori.moamong.event.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.Event;
import com.mori.moamong.dto.EventImage;
import com.mori.moamong.event.mapper.EventMapper;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class EventService {

    private final EventMapper eventMapper;
    private final CloudinaryService cloudinaryService;

    // 이벤트 목록 (상태 필터 + 페이징, 카드 6개씩)
    public HashMap<String, Object> getEventList(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            // 페이징 계산
            int page = Integer.parseInt(String.valueOf(map.getOrDefault("page", "1")));
            int pageSize = 6;
            map.put("startNum", (page - 1) * pageSize);
            map.put("pageSize", pageSize);

            List<Event> list = eventMapper.selectEventList(map);
            int cnt = eventMapper.selectEventCnt(map);

            resultMap.put("list", list);
            resultMap.put("cnt", cnt);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 이벤트 상세 (이미지 목록 포함)
    public HashMap<String, Object> getEvent(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            Event info = eventMapper.selectEvent(map);

            if (info == null) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "존재하지 않는 이벤트입니다.");
            } else {
                resultMap.put("info", info);
                resultMap.put("imageList", eventMapper.selectEventImageList(map));
                resultMap.put("result", "success");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 이벤트 등록 (이미지 함께 저장)
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> addEvent(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            eventMapper.insertEvent(map); // 생성된 eventId가 map에 담김
            saveEventImages(map, getEventImageList(map));
            resultMap.put("result", "success");
        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 이벤트 수정
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> updateEvent(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            // 기존 이미지 목록 조회
            List<EventImage> oldImageList = eventMapper.selectEventImageList(map);

            // 수정 요청으로 전달된 이미지 목록 파싱
            List<HashMap<String, Object>> newImageList = getEventImageList(map);

            // 기존 이미지 ID와 정보 수집
            HashMap<Long, EventImage> oldImageMap = new HashMap<>();

            for (EventImage oldImage : oldImageList) {
                oldImageMap.put(oldImage.getImageId(), oldImage);
            }

            // 요청 이미지 검증 및 유지할 이미지 ID 수집
            Set<Long> keepImageIdSet = new HashSet<>();
            Set<String> publicIdSet = new HashSet<>();

            for (HashMap<String, Object> img : newImageList) {
                
                Long imageId = toLong(img.get("imageId"));

                String publicId = img.get("cloudinaryPublicId") == null
                        ? null
                        : String.valueOf(img.get("cloudinaryPublicId"));

                String imageUrl = String.valueOf(img.get("imageUrl"));
                String imageType = String.valueOf(img.get("imageType"));

                System.out.println("이미지 ID: " + imageId);
                System.out.println("이미지 URL: " + imageUrl);
                System.out.println("Cloudinary Public ID: " + publicId);
                System.out.println("이미지 유형: " + imageType);
                System.out.println("전달된 이미지 데이터: " + img);

                // 이미지 URL 필수 확인
                if ("null".equals(imageUrl) || imageUrl.isBlank()) {
                    throw new IllegalArgumentException("이미지 정보가 올바르지 않습니다.");
                }

                // 이미지 유형 확인
                if (!"THUMBNAIL".equals(imageType)
                        && !"DETAIL".equals(imageType)) {
                    throw new IllegalArgumentException("잘못된 이미지 유형입니다.");
                }

                // 중복 이미지 등록 방지
                String duplicateKey = publicId != null
                        ? publicId
                        : imageUrl;

                if (!publicIdSet.add(duplicateKey)) {
                    throw new IllegalArgumentException("중복된 이미지가 전달되었습니다.");
                }

                if (imageId != null) {

                    // 기존 DB 이미지인지 확인
                    EventImage oldImage = oldImageMap.get(imageId);

                    if (oldImage == null
                            || !java.util.Objects.equals(publicId, oldImage.getCloudinaryPublicId())
                            || !imageUrl.equals(oldImage.getImageUrl())
                            || !imageType.equals(oldImage.getImageType())) {
                        throw new IllegalArgumentException("잘못된 기존 이미지 정보입니다.");
                    }

                    // 기존 이미지 중복 ID 방지
                    if (!keepImageIdSet.add(imageId)) {
                        throw new IllegalArgumentException("중복된 이미지 ID입니다.");
                    }

                } else {

                    // 신규 이미지는 Cloudinary 이벤트 폴더에 업로드된 이미지여야 함
                    if (publicId == null
                            || !publicId.startsWith("moamong/event/")
                            || publicId.length() <= "moamong/event/".length()) {
                        throw new IllegalArgumentException("허용되지 않은 이미지입니다.");
                    }
                }
            }

            // 삭제 대상 이미지 수집
            List<EventImage> deleteImageList = new ArrayList<>();

            for (EventImage oldImage : oldImageList) {
                if (!keepImageIdSet.contains(oldImage.getImageId())) {
                    deleteImageList.add(oldImage);

                    HashMap<String, Object> deleteMap = new HashMap<>();
                    deleteMap.put("eventId", map.get("eventId"));
                    deleteMap.put("imageId", oldImage.getImageId());

                    eventMapper.deleteEventImageById(deleteMap);
                }
            }

            // 이벤트 정보 수정
            eventMapper.updateEvent(map);

            // 이미지 저장 및 순서 갱신
            saveEventImages(map, newImageList);

            // DB 커밋 성공 후 삭제 대상 Cloudinary 이미지 삭제
            cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);

            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return resultMap;
    }

    // 이벤트 삭제 (논리 삭제)
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> removeEvent(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            eventMapper.updateEventDelete(map);
            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return resultMap;
    }

    // 요청으로 전달된 이벤트 이미지 목록 파싱
    private List<HashMap<String, Object>> getEventImageList(HashMap<String, Object> map) {
        List<HashMap<String, Object>> imageList = new ArrayList<>();

        // 썸네일
        Object thumb = map.get("thumbnail");

        if (thumb != null && !String.valueOf(thumb).trim().isEmpty()
                && !"null".equals(String.valueOf(thumb))) {

            HashMap<String, Object> img = new Gson().fromJson(
                    String.valueOf(thumb),
                    new TypeToken<HashMap<String, Object>>() {
                    }.getType());

            if (img != null) {
                img.put("imageType", "THUMBNAIL");
                img.put("displayOrder", 0);
                imageList.add(img);
            }
        }

        // 본문 이미지
        Object json = map.get("images");

        if (json != null && !String.valueOf(json).trim().isEmpty()
                && !"null".equals(String.valueOf(json))) {

            List<HashMap<String, Object>> images = new Gson().fromJson(
                    String.valueOf(json),
                    new TypeToken<List<HashMap<String, Object>>>() {
                    }.getType());

            if (images != null) {
                int order = 1;

                for (HashMap<String, Object> img : images) {
                    img.put("imageType", "DETAIL");
                    img.put("displayOrder", order++);
                    imageList.add(img);
                }
            }
        }

        return imageList;
    }

    // 이벤트 이미지 저장 및 순서 갱신
    private void saveEventImages(
            HashMap<String, Object> map,
            List<HashMap<String, Object>> imageList) {

        for (HashMap<String, Object> img : imageList) {
            img.put("eventId", map.get("eventId"));

            Long imageId = toLong(img.get("imageId"));

            if (imageId != null) {
                // 기존 이미지: 표시 순서만 변경
                HashMap<String, Object> updateMap = new HashMap<>();
                updateMap.put("eventId", map.get("eventId"));
                updateMap.put("imageId", imageId);
                updateMap.put("displayOrder", img.get("displayOrder"));

                eventMapper.updateEventImageDisplayOrder(updateMap);

            } else {
                // 새 이미지: DB에 등록
                eventMapper.insertEventImage(img);
            }
        }
    }

    private Long toLong(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            return null;
        }

        return Long.parseLong(String.valueOf(value).split("\\.")[0]);
    }

    // 메인 슬라이더용 이벤트 목록
    public HashMap<String, Object> getMainEventList() {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            resultMap.put("list", eventMapper.selectMainEventList());
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

}