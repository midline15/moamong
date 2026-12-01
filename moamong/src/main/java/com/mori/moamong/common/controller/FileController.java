
package com.mori.moamong.common.controller;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.mori.moamong.common.mapper.FileMapper;
import com.mori.moamong.common.service.CloudinaryService;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class FileController {

    private final FileMapper fileMapper;
    private final CloudinaryService cloudinaryService;

    // 내가 저장할 수 있는 폴더 (다른 팀원 폴더는 허용하지 않음)
    private static final List<String> ALLOW_TYPE =
            Arrays.asList("community", "inquiry", "notice", "event");

    // 에디터 이미지 업로드 (type: community / inquiry / notice / event)
    @RequestMapping(value = "/common/image-upload.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String imageUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "type", defaultValue = "") String type) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            if (!ALLOW_TYPE.contains(type)) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "허용되지 않은 업로드 위치입니다.");
                return new Gson().toJson(resultMap);
            }

            if (file == null || file.isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "파일이 없습니다.");
                return new Gson().toJson(resultMap);
            }

            // Cloudinary 이미지 업로드 및 이미지 정보 반환
            HashMap<String, Object> imageInfo =
                    cloudinaryService.uploadImage(file, type);

            // 원본 파일명과 확장자
            String originName = file.getOriginalFilename();
            String ext = "";

            if (originName != null && originName.lastIndexOf(".") > -1) {
                ext = originName.substring(originName.lastIndexOf(".") + 1).toLowerCase();
            }

            resultMap.put("result", "success");
            resultMap.put("imageUrl", imageInfo.get("imageUrl"));
            resultMap.put("cloudinaryPublicId", imageInfo.get("publicId"));
            resultMap.put("imageOriginName", originName);
            resultMap.put("imageName", imageInfo.get("publicId"));
            resultMap.put("imageSize", String.valueOf(file.getSize()));
            resultMap.put("imageType", ext);

        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("msg", "업로드에 실패했습니다.");
            e.printStackTrace();
        }

        return new Gson().toJson(resultMap);
    }

    // 에디터 이미지 삭제 (작성 취소 시, 아직 글에 연결되지 않은 임시 파일만)
    @RequestMapping(value = "/common/image-delete.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String imageDelete(
            @RequestParam("cloudinaryPublicId") String cloudinaryPublicId) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        try {
            if (cloudinaryPublicId == null || cloudinaryPublicId.isBlank()) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "이미지 정보가 없습니다.");
                return new Gson().toJson(resultMap);
            }

            // 내가 저장할 수 있는 폴더의 이미지인지 확인
            String[] pathList = cloudinaryPublicId.split("/");

            if (pathList.length < 3
                    || !"moamong".equals(pathList[0])
                    || !ALLOW_TYPE.contains(pathList[1])) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "허용되지 않은 이미지입니다.");
                return new Gson().toJson(resultMap);
            }

            // 이미 DB에 연결된 이미지면 지우지 않음
            if (fileMapper.selectImageUsedCnt(cloudinaryPublicId) > 0) {
                resultMap.put("result", "fail");
                resultMap.put("msg", "이미 사용 중인 이미지는 삭제할 수 없습니다.");
                return new Gson().toJson(resultMap);
            }

            // Cloudinary 이미지 삭제
            cloudinaryService.deleteImage(cloudinaryPublicId);

            resultMap.put("result", "success");

        } catch (Exception e) {
            resultMap.put("result", "fail");
            e.printStackTrace();
        }

        return new Gson().toJson(resultMap);
    }

}
