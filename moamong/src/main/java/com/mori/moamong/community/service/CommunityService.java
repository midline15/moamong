package com.mori.moamong.community.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.community.mapper.CommunityMapper;
import com.mori.moamong.dto.CommunityImage;
import com.mori.moamong.dto.CommunityPost;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class CommunityService {
    private final CommunityMapper communityMapper;
    private final CloudinaryService cloudinaryService;

    private static final int PAGE_SIZE = 5; // 한 번에 불러올 게시글 수
    private static final int MAX_CONTENT = 1000; // 본문 최대 글자 수
    private static final int MAX_COMMENT = 1000; // 댓글 최대 글자 수
    private static final int MAX_IMAGE = 4; // 게시글당 최대 이미지 수
    private static final int MAX_TAG = 10; // 게시글당 최대 해시태그 수
    private static final Pattern TAG_PATTERN = Pattern.compile("#([0-9A-Za-z_가-힣]{1,30})");
    private static final int MAX_PRODUCT = 3; // 게시글당 최대 상품(단품+패키지) 수

    // 상품 종류
    private static final String TYPE_PRODUCT = "PRODUCT"; // 단품
    private static final String TYPE_PACKAGE = "PACKAGE"; // 패키지

    // 상세 페이지 주소 (종류에 따라 다름)
    private String itemUrl(Object type, Object id) {
        if (TYPE_PACKAGE.equals(String.valueOf(type))) {
            return "/package/view.do?packageId=" + id;
        }
        return "/product/view.do?productId=" + id;
    }

    // 게시글 목록 (스크롤 방식, page 번호로 이어서 조회)
    public HashMap<String, Object> getPostList(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            int page = Integer.parseInt(String.valueOf(map.getOrDefault("page", "1")));
            if (page < 1)
                page = 1;
            map.put("startNum", (page - 1) * PAGE_SIZE);
            map.put("pageSize", PAGE_SIZE);

            List<CommunityPost> list = communityMapper.selectPostList(map);
            int cnt = communityMapper.selectPostCnt(map);

            // 이미지, 해시태그, 상품은 한 번에 조회해서 게시글에 붙이기
            if (!list.isEmpty()) {
                List<Long> ids = new ArrayList<Long>();
                for (CommunityPost p : list)
                    ids.add(p.getPostId());
                map.put("postIdList", ids);

                // 1) 이미지를 글 번호별로 묶기
                HashMap<String, List<HashMap<String, Object>>> imageMap = new HashMap<String, List<HashMap<String, Object>>>();
                for (HashMap<String, Object> img : communityMapper.selectPostImageList(map)) {
                    String key = String.valueOf(img.get("postId"));
                    if (!imageMap.containsKey(key))
                        imageMap.put(key, new ArrayList<HashMap<String, Object>>());
                    imageMap.get(key).add(img);
                }

                // 2) 해시태그를 글 번호별로 묶기
                HashMap<String, List<String>> tagMap = new HashMap<String, List<String>>();
                for (HashMap<String, Object> tag : communityMapper.selectPostTagList(map)) {
                    String key = String.valueOf(tag.get("postId"));
                    if (!tagMap.containsKey(key))
                        tagMap.put(key, new ArrayList<String>());
                    tagMap.get(key).add(String.valueOf(tag.get("tagName")));
                }

                // 2-1) 첨부 상품(단품/패키지)을 글 번호별로 묶기 (실패해도 글 목록은 보이게)
                HashMap<String, List<HashMap<String, Object>>> productMap = new HashMap<String, List<HashMap<String, Object>>>();
                try {
                    for (HashMap<String, Object> pr : communityMapper.selectPostProductList(map)) {
                        pr.put("itemUrl", itemUrl(pr.get("itemType"), pr.get("itemId")));
                        String key = String.valueOf(pr.get("postId"));
                        if (!productMap.containsKey(key))
                            productMap.put(key, new ArrayList<HashMap<String, Object>>());
                        productMap.get(key).add(pr);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // 3) 글에 붙이기 (관리자가 지운 글은 비워서 내려줌)
                for (CommunityPost p : list) {
                    if ("HIDDEN".equals(p.getPostStatus())) {
                        p.setImageList(new ArrayList<HashMap<String, Object>>());
                        p.setTagList(new ArrayList<String>());
                        p.setProductList(new ArrayList<HashMap<String, Object>>());
                        continue;
                    }
                    String key = String.valueOf(p.getPostId());
                    p.setImageList(
                            imageMap.containsKey(key) ? imageMap.get(key) : new ArrayList<HashMap<String, Object>>());
                    p.setTagList(tagMap.containsKey(key) ? tagMap.get(key) : new ArrayList<String>());
                    p.setProductList(productMap.containsKey(key) ? productMap.get(key)
                            : new ArrayList<HashMap<String, Object>>());
                }
            }

            resultMap.put("list", list);
            resultMap.put("cnt", cnt);
            resultMap.put("pageSize", PAGE_SIZE);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 최근 7일 구매 상품 (단품 + 패키지)
    public HashMap<String, Object> getBuyList(long memberId) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            HashMap<String, Object> map = new HashMap<String, Object>();
            map.put("memberId", memberId);
            List<HashMap<String, Object>> list = communityMapper.selectBuyList(map);

            // 상세 페이지 주소는 서버에서 내려줌
            for (HashMap<String, Object> b : list) {
                b.put("itemUrl", itemUrl(b.get("itemType"), b.get("itemId")));
            }
            resultMap.put("list", list);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 게시글 등록 (해시태그, 이미지, 구매 상품 함께 저장)
    @Transactional
    public HashMap<String, Object> addPost(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            String content = String.valueOf(map.getOrDefault("postContent", "")).trim();

            if (content.length() > MAX_CONTENT) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "내용은 " + MAX_CONTENT + "자까지 입력할 수 있습니다.");
                return resultMap;
            }

            // 본문에서 해시태그 뽑기 (중복 제거)
            LinkedHashSet<String> tags = new LinkedHashSet<String>();
            Matcher m = TAG_PATTERN.matcher(content);
            while (m.find() && tags.size() < MAX_TAG) {
                tags.add(m.group(1));
            }

            // 본문에서는 해시태그를 빼고 저장
            String text = TAG_PATTERN.matcher(content)
                    .replaceAll("")
                    .replaceAll("[ \\t]{2,}", " ")
                    .trim();

            if (text.isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "내용을 입력해주세요.");
                return resultMap;
            }

            // 제목은 본문 첫 줄 (최대 50자)
            String title = text.split("\n")[0].trim();
            if (title.length() > 50)
                title = title.substring(0, 50);

            // 첨부 상품 검증: 최대 3개, 내가 최근 7일 안에 구매한 단품/패키지만
            List<String> itemKeys = parseItems(map); // "PRODUCT:19", "PACKAGE:36" 형태
            if (itemKeys.size() > MAX_PRODUCT) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "상품은 최대 " + MAX_PRODUCT + "개까지 선택할 수 있습니다.");
                return resultMap;
            }
            if (!itemKeys.isEmpty()) {
                HashSet<String> boughtKeys = new HashSet<String>();
                for (HashMap<String, Object> b : communityMapper.selectBuyList(map)) {
                    boughtKeys.add(String.valueOf(b.get("itemType")) + ":" + String.valueOf(b.get("itemId")));
                }
                if (!boughtKeys.containsAll(itemKeys)) {
                    resultMap.put("result", "fail");
                    resultMap.put("msg", "최근 7일 안에 구매한 상품만 붙일 수 있습니다.");
                    return resultMap;
                }
            }

            map.put("postTitle", title);
            map.put("postContent", text);

            // 이미지 목록 파싱
            List<HashMap<String, Object>> images = parseImages(map);

            // DB 작업 실패 시 신규 Cloudinary 이미지 삭제
            cloudinaryService.registerUploadedImageRollback(images);

            communityMapper.insertPost(map); // 생성된 postId가 map에 담김

            // 해시태그 저장
            for (String tag : tags) {
                HashMap<String, Object> tagMap = new HashMap<String, Object>();
                tagMap.put("postId", map.get("postId"));
                tagMap.put("tagName", tag);
                communityMapper.insertPostHashtag(tagMap);
            }

            // 이미지 저장
            saveImages(map, images);

            // 구매 상품 저장
            int pOrder = 1;
            for (String key : itemKeys) {
                String[] parts = key.split(":");
                HashMap<String, Object> pMap = new HashMap<String, Object>();
                pMap.put("postId", map.get("postId"));
                pMap.put("itemType", parts[0]);
                pMap.put("itemId", Long.parseLong(parts[1]));
                pMap.put("displayOrder", pOrder++);
                communityMapper.insertPostProduct(pMap);
            }

            resultMap.put("result", "success");
        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 화면에서 JSON 으로 넘어온 products([{type:"PRODUCT", id:19}, ...]) 파싱, 중복 제거
    // 결과는 "PRODUCT:19" 같은 문자열 목록
    private List<String> parseItems(HashMap<String, Object> map) {
        String json = String.valueOf(map.getOrDefault("products", "")).trim();
        if (json.isEmpty() || "null".equals(json))
            return new ArrayList<String>();

        List<HashMap<String, Object>> raw = new Gson().fromJson(json,
                new TypeToken<List<HashMap<String, Object>>>() {
                }.getType());

        LinkedHashSet<String> keys = new LinkedHashSet<String>();
        if (raw != null) {
            for (HashMap<String, Object> r : raw) {
                String type = String.valueOf(r.get("type"));
                if (!TYPE_PRODUCT.equals(type) && !TYPE_PACKAGE.equals(type))
                    continue;
                Object id = r.get("id");
                if (!(id instanceof Number))
                    continue;
                keys.add(type + ":" + ((Number) id).longValue());
            }
        }
        return new ArrayList<String>(keys);
    }

    // 관리자 여부 (role 이 ADMIN 이고 활성 계정이면 true)
    public boolean isAdmin(long memberId) {
        try {
            HashMap<String, Object> map = new HashMap<String, Object>();
            map.put("memberId", memberId);
            return communityMapper.selectAdminCnt(map) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 게시글 수정 (본인 글만, 해시태그는 본문에서 다시 뽑아 교체)
    @Transactional
    public HashMap<String, Object> modifyPost(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            String content = String.valueOf(map.getOrDefault("postContent", "")).trim();

            if (content.length() > MAX_CONTENT) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "내용은 " + MAX_CONTENT + "자까지 입력할 수 있습니다.");
                return resultMap;
            }

            // 본문에서 해시태그 뽑기 (중복 제거)
            LinkedHashSet<String> tags = new LinkedHashSet<String>();
            Matcher m = TAG_PATTERN.matcher(content);
            while (m.find() && tags.size() < MAX_TAG) {
                tags.add(m.group(1));
            }

            // 본문에서는 해시태그를 빼고 저장
            String text = TAG_PATTERN.matcher(content).replaceAll("").replaceAll("[ \\t]{2,}", " ").trim();

            if (text.isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "내용을 입력해주세요.");
                return resultMap;
            }

            String title = text.split("\n")[0].trim();
            if (title.length() > 50)
                title = title.substring(0, 50);

            map.put("postTitle", title);
            map.put("postContent", text);

            // 본인 글이 아니거나 삭제/숨김 글이면 0건
            if (communityMapper.updatePost(map) == 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "수정할 수 없는 게시글입니다.");
                return resultMap;
            }

            // 해시태그 교체
            communityMapper.deletePostHashtag(map);
            for (String tag : tags) {
                HashMap<String, Object> tagMap = new HashMap<String, Object>();
                tagMap.put("postId", map.get("postId"));
                tagMap.put("tagName", tag);
                communityMapper.insertPostHashtag(tagMap);
            }

            // 게시글 이미지 수정
            List<CommunityImage> imageList = modifyPostImages(map);

            // 화면에서 바로 갱신할 수 있게 저장된 값을 내려줌
            resultMap.put("postContent", text);
            resultMap.put("tagList", new ArrayList<String>(tags));
            resultMap.put("imageList", imageList);
            resultMap.put("result", "success");

        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 게시글 삭제 (본인 글 또는 관리자, 상태만 DELETED 로 변경)
    public HashMap<String, Object> removePost(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            int cnt = communityMapper.deletePost(map);

            if (cnt == 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "삭제할 수 없는 게시글입니다.");
            } else {
                resultMap.put("result", "success");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 좋아요 토글 (한 계정당 1번, 이미 눌렀으면 취소)
    @Transactional
    public HashMap<String, Object> toggleLike(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            boolean liked;

            if (communityMapper.selectPostLikeExists(map) > 0) {
                communityMapper.deletePostLike(map); // 이미 눌렀으면 취소
                liked = false;
            } else {
                communityMapper.insertPostLike(map); // 처음이면 등록
                liked = true;
            }

            resultMap.put("liked", liked);
            resultMap.put("likeCnt", communityMapper.selectPostLikeCnt(map));
            resultMap.put("result", "success");
        } catch (Exception e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 댓글 목록 (글 하나의 댓글 전체, 화면에서 대댓글로 묶음)
    public HashMap<String, Object> getCommentList(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            resultMap.put("list", communityMapper.selectCommentList(map));
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 댓글 등록 (대댓글은 1단계까지)
    public HashMap<String, Object> addComment(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            String content = String.valueOf(map.getOrDefault("commentContent", "")).trim();

            if (content.isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "댓글 내용을 입력해주세요.");
                return resultMap;
            }
            if (content.length() > MAX_COMMENT) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "댓글은 " + MAX_COMMENT + "자까지 입력할 수 있습니다.");
                return resultMap;
            }
            map.put("commentContent", content);

            // 삭제/숨김 처리된 글에는 댓글을 달 수 없음
            if (communityMapper.selectPostActiveCnt(map) == 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "댓글을 달 수 없는 게시글입니다.");
                return resultMap;
            }

            // 대댓글이면 부모가 같은 글의 최상위 댓글인지 확인
            String parent = String.valueOf(map.getOrDefault("parentCommentId", "")).trim();
            if (parent.isEmpty() || "null".equals(parent)) {
                map.put("parentCommentId", null);
            } else {
                map.put("parentCommentId", Long.parseLong(parent));
                if (communityMapper.selectParentCommentCnt(map) == 0) {
                    resultMap.put("result", "fail");
                    resultMap.put("msg", "답글을 달 수 없는 댓글입니다.");
                    return resultMap;
                }
            }

            communityMapper.insertComment(map);

            resultMap.put("commentCnt", communityMapper.selectCommentCnt(map));
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 댓글 수정 (본인 댓글만, 답글이 달린 댓글은 수정 불가)
    public HashMap<String, Object> modifyComment(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            String content = String.valueOf(map.getOrDefault("commentContent", "")).trim();

            if (content.isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "댓글 내용을 입력해주세요.");
                return resultMap;
            }
            if (content.length() > MAX_COMMENT) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "댓글은 " + MAX_COMMENT + "자까지 입력할 수 있습니다.");
                return resultMap;
            }
            map.put("commentContent", content);

            if (communityMapper.updateComment(map) == 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "수정할 수 없는 댓글입니다. (답글이 달린 댓글은 수정할 수 없어요)");
                return resultMap;
            }

            resultMap.put("commentContent", content);
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 댓글 삭제 (본인 댓글 또는 관리자, 상태만 DELETED 로 변경)
    public HashMap<String, Object> removeComment(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();
        try {
            int cnt = communityMapper.deleteComment(map);

            if (cnt == 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "삭제할 수 없는 댓글입니다.");
            } else {
                resultMap.put("commentCnt", communityMapper.selectCommentCnt(map));
                resultMap.put("result", "success");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }
        return resultMap;
    }

    // 이미지 기록 저장 (화면에서 JSON 문자열로 넘어온 images 처리)
    private void saveImages(
            HashMap<String, Object> map,
            List<HashMap<String, Object>> images) {

        int order = 1;

        for (HashMap<String, Object> img : images) {
            if (order > MAX_IMAGE)
                break;

            img.put("postId", map.get("postId"));
            img.put("imageType", "DETAIL");
            img.put("displayOrder", order++);

            communityMapper.insertPostImage(img);
        }
    }

    // 화면에서 JSON 문자열로 넘어온 images 파싱
    private List<HashMap<String, Object>> parseImages(HashMap<String, Object> map) {

        String json = String.valueOf(map.getOrDefault("images", "")).trim();

        List<HashMap<String, Object>> images = new ArrayList<>();

        if (json.isEmpty() || "null".equals(json))
            return images;

        List<HashMap<String, Object>> rawList = new Gson().fromJson(
                json,
                new TypeToken<List<HashMap<String, Object>>>() {
                }.getType());

        if (rawList == null)
            return images;

        for (HashMap<String, Object> img : rawList) {

            if (img == null) {
                throw new IllegalArgumentException("잘못된 이미지 정보입니다.");
            }

            if (images.size() >= MAX_IMAGE) {
                throw new IllegalArgumentException("이미지는 최대 " + MAX_IMAGE + "장까지 등록할 수 있습니다.");
            }

            String imageUrl = String.valueOf(img.get("imageUrl"));
            String publicId = String.valueOf(img.get("cloudinaryPublicId"));

            // 이미지 주소 확인
            if (imageUrl.isEmpty() || "null".equals(imageUrl)) {
                throw new IllegalArgumentException("이미지 주소가 올바르지 않습니다.");
            }

            // Cloudinary Public ID 확인
            if (!publicId.startsWith("moamong/community/")) {
                throw new IllegalArgumentException("이미지 정보가 올바르지 않습니다.");
            }

            images.add(img);
        }

        return images;
    }

    // 게시글 이미지 수정
    private List<CommunityImage> modifyPostImages(HashMap<String, Object> map) {

        // 기존 DB 이미지 목록
        List<CommunityImage> oldImageList = communityMapper.selectPostImageListByPostId(map);

        // 수정 요청으로 전달된 이미지 목록
        List<HashMap<String, Object>> requestImageList = parseImages(map);

        // 기존 이미지 ID 목록
        Set<Long> oldImageIdSet = new HashSet<Long>();

        for (CommunityImage img : oldImageList) {
            oldImageIdSet.add(img.getImageId());
        }

        // 유지할 기존 이미지 ID 목록
        Set<Long> keepImageIdSet = new HashSet<Long>();

        // 새로 업로드된 이미지 목록
        List<HashMap<String, Object>> newImageList = new ArrayList<HashMap<String, Object>>();

        for (HashMap<String, Object> img : requestImageList) {

            Object imageId = img.get("imageId");

            if (imageId instanceof Number) {

                Long id = ((Number) imageId).longValue();

                // 해당 게시글에 존재하지 않는 이미지 ID면 수정 중단
                if (!oldImageIdSet.contains(id)) {
                    throw new IllegalArgumentException("잘못된 이미지 정보입니다.");
                }

                keepImageIdSet.add(id);

            } else if (imageId == null || "null".equals(String.valueOf(imageId))) {
                newImageList.add(img);
            } else {
                throw new IllegalArgumentException("잘못된 이미지 정보입니다.");
            }
        }

        // 새 이미지: 트랜잭션 롤백 시 Cloudinary 파일 삭제 예약
        if (!newImageList.isEmpty()) {
            cloudinaryService.registerUploadedImageRollback(newImageList);
        }

        // 삭제할 기존 이미지 목록
        List<CommunityImage> deleteImageList = new ArrayList<CommunityImage>();

        for (CommunityImage img : oldImageList) {

            if (!keepImageIdSet.contains(img.getImageId())) {

                HashMap<String, Object> deleteMap = new HashMap<String, Object>();
                deleteMap.put("postId", map.get("postId"));
                deleteMap.put("imageId", img.getImageId());

                communityMapper.deletePostImage(deleteMap);
                deleteImageList.add(img);
            }
        }

        // 최종 이미지 목록 순서대로 DB 반영
        int displayOrder = 1;

        for (HashMap<String, Object> img : requestImageList) {

            Object imageId = img.get("imageId");

            if (imageId instanceof Number) {

                Long id = ((Number) imageId).longValue();

                if (keepImageIdSet.contains(id)) {

                    HashMap<String, Object> orderMap = new HashMap<String, Object>();
                    orderMap.put("postId", map.get("postId"));
                    orderMap.put("imageId", id);
                    orderMap.put("displayOrder", displayOrder);

                    communityMapper.updatePostImageDisplayOrder(orderMap);
                }

            } else if (imageId == null || "null".equals(String.valueOf(imageId))) {

                img.put("postId", map.get("postId"));
                img.put("imageType", "DETAIL");
                img.put("displayOrder", displayOrder);

                communityMapper.insertPostImage(img);
            }

            displayOrder++;
        }

        // 기존 Cloudinary 이미지: DB 커밋 성공 후 삭제 예약
        if (!deleteImageList.isEmpty()) {
            cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);
        }

        // 최종 저장된 이미지 목록 조회
        return communityMapper.selectPostImageListByPostId(map);
    }

}