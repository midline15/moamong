
package com.mori.moamong.giftpackage.service;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.dto.GiftPackage;
import com.mori.moamong.dto.GiftPackageItem;
import com.mori.moamong.giftpackage.mapper.GiftPackageMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GiftPackageService {

	private final GiftPackageMapper giftPackageMapper;

	private final Gson gson = new Gson();

	// 패키지 목록 조회
	public List<GiftPackage> getPackageList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageList(map);
	}

	// 등급별 패키지 목록 조회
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

	// 등급별 패키지 개수 조회
	public int getPackageCountByGrade(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageCountByGrade(map);
	}

	// 패키지 상세 조회 및 조회수 증가
	@Transactional
	public GiftPackage getPackageInfo(HashMap<String, Object> map) {
		giftPackageMapper.updatePackageViewCount(map);
		return giftPackageMapper.selectPackageInfo(map);
	}

	// 관리자 패키지 상세 조회
	public GiftPackage getAdminPackageInfo(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageInfo(map);
	}

	// 구성 상품 조회
	public List<?> getPackageItemList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageItemList(map);
	}

	// 관리자 구성 상품 조회
	public List<GiftPackageItem> getAdminPackageItemList(HashMap<String, Object> map) {
		return giftPackageMapper.selectAdminPackageItemList(map);
	}

	// 구성 상품 교체 옵션 조회
	public List<?> getPackageItemOptionList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageItemOptionList(map);
	}

	// 추가 옵션 그룹 조회
	public List<?> getPackageExtraList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageExtraList(map);
	}

	// 추가 옵션 항목 조회
	public List<?> getPackageExtraOptionList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageExtraOptionList(map);
	}

	// 추천 대상 조회
	public List<HashMap<String, Object>> getPackageTargetList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageTargetList(map);
	}

	// 선물 목적 조회
	public List<HashMap<String, Object>> getPackagePurposeList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackagePurposeList(map);
	}

	// 패키지 이미지 조회
	public List<HashMap<String, Object>> getPackageImageList(HashMap<String, Object> map) {
		return giftPackageMapper.selectPackageImageList(map);
	}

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

		// 구성 상품 상태에 따라 패키지 상태 동기화
		giftPackageMapper.updatePackageStatusByProduct();

		return giftPackageMapper.selectAdminPackageList(map);
	}

	// 관리자 패키지 전체 개수
	public int getAdminPackageCount(HashMap<String, Object> map) {
		return giftPackageMapper.selectAdminPackageCount(map);
	}

	// 패키지 등록
	@Transactional
	public int addPackage(HashMap<String, Object> map, MultipartFile thumbnailImage, MultipartFile[] packageImageList) {

		List<HashMap<String, Object>> uploadedImageList = new ArrayList<>();

		try {
			List<HashMap<String, Object>> itemList = parseList(map.get("packageItemList"));
			List<String> targetList = parseStringList(map.get("packageTargetList"));
			List<String> purposeList = parseStringList(map.get("packagePurposeList"));
			List<HashMap<String, Object>> extraList = parseList(map.get("packageExtraList"));

			String packageName = String.valueOf(map.get("packageName")).trim();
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

			for (HashMap<String, Object> item : itemList) {
				int quantity = toInt(item.get("quantity"));

				if (item.get("productId") == null || quantity < 1) {
					throw new RuntimeException("구성 상품 정보를 확인하세요.");
				}

				validatePackageItemOptionList(item);
			}

			// 등록할 기본 구성 상품 판매 상태 및 재고 확인
			validateAvailablePackageProducts(itemList);

			uploadedImageList = uploadPackageImage(thumbnailImage, packageImageList);

			map.put("packageName", packageName);

			int result = giftPackageMapper.insertPackage(map);

			if (result <= 0) {
				throw new RuntimeException("패키지 등록에 실패했습니다.");
			}

			Object packageId = map.get("packageId");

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

			for (String target : targetList) {
				HashMap<String, Object> targetMap = new HashMap<>();

				targetMap.put("packageId", packageId);
				targetMap.put("targetType", target);

				giftPackageMapper.insertPackageTarget(targetMap);
			}

			for (String purpose : purposeList) {
				HashMap<String, Object> purposeMap = new HashMap<>();

				purposeMap.put("packageId", packageId);
				purposeMap.put("purposeType", purpose);

				giftPackageMapper.insertPackagePurpose(purposeMap);
			}

			insertExtraList(packageId, extraList);

			for (HashMap<String, Object> image : uploadedImageList) {
				image.put("packageId", packageId);
				giftPackageMapper.insertPackageImage(image);
			}

			// 등록한 구성 상품 상태에 따라 패키지 상태 동기화
			giftPackageMapper.updatePackageStatusByProduct();

			return result;

		} catch (Exception e) {
			deletePackageImages(uploadedImageList);
			throw new RuntimeException(e.getMessage(), e);
		}
	}

	// 패키지 수정
	@Transactional
	public int editPackage(HashMap<String, Object> map, MultipartFile thumbnailImage,
			MultipartFile[] packageImageList) {

		List<HashMap<String, Object>> uploadedImageList = new ArrayList<>();
		List<HashMap<String, Object>> deleteImageList = new ArrayList<>();

		try {
			Object packageId = map.get("packageId");

			if (packageId == null || String.valueOf(packageId).isBlank()) {
				throw new RuntimeException("패키지 번호가 없습니다.");
			}

			// 기존 기본 구성 상품의 판매 상태 및 재고 확인
			validateExistingPackageItemsAvailable(map);

			List<HashMap<String, Object>> oldImageList = giftPackageMapper.selectPackageImageList(map);
			List<?> oldItemList = giftPackageMapper.selectPackageItemList(map);

			Set<String> oldItemIdSet = new HashSet<>();

			for (Object obj : oldItemList) {
				GiftPackageItem item = (GiftPackageItem) obj;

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

			for (HashMap<String, Object> item : itemList) {
				int quantity = toInt(item.get("quantity"));

				if (item.get("productId") == null || quantity < 1) {
					throw new RuntimeException("구성 상품 정보를 확인하세요.");
				}

				validatePackageItemOptionList(item);
			}

			// 수정 요청으로 전달된 기본 구성 상품 판매 상태 및 재고 확인
			validateAvailablePackageProducts(itemList);

			// 상세 이미지 순서 정보 필수 확인
			if (map.get("packageImageOrderList") == null) {
				throw new RuntimeException("상세 이미지 순서 정보가 없습니다.");
			}

			List<HashMap<String, Object>> imageOrderList = parseList(map.get("packageImageOrderList"));

			uploadedImageList = uploadPackageImage(thumbnailImage, packageImageList);

			List<HashMap<String, Object>> newThumbnailList = new ArrayList<>();
			List<HashMap<String, Object>> newDetailList = new ArrayList<>();

			for (HashMap<String, Object> image : uploadedImageList) {
				if ("THUMBNAIL".equals(image.get("imageType"))) {
					newThumbnailList.add(image);
				} else {
					newDetailList.add(image);
				}
			}

			// 기존 이미지 ID 조회
			HashMap<String, HashMap<String, Object>> oldImageMap = new HashMap<>();

			for (HashMap<String, Object> image : oldImageList) {
				oldImageMap.put(String.valueOf(toInt(image.get("imageId"))), image);
			}

			int result = giftPackageMapper.updatePackage(map);

			if (result <= 0) {
				throw new RuntimeException("패키지 정보 수정에 실패했습니다.");
			}

			// 구성 상품 수정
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

				HashMap<String, Object> optionDeleteMap = new HashMap<>();

				optionDeleteMap.put("packageId", packageId);
				optionDeleteMap.put("packageItemId", packageItemId);

				giftPackageMapper.deletePackageItemOptionById(optionDeleteMap);

				insertPackageItemOptionList(packageItemId, item);
			}

			for (String oldItemId : oldItemIdSet) {
				if (!newItemIdSet.contains(oldItemId)) {
					HashMap<String, Object> deleteMap = new HashMap<>();

					deleteMap.put("packageId", packageId);
					deleteMap.put("packageItemId", oldItemId);

					giftPackageMapper.deletePackageItemOptionById(deleteMap);
					giftPackageMapper.deletePackageItemById(deleteMap);
				}
			}

			// 대상 수정
			giftPackageMapper.deletePackageTarget(map);

			for (String target : targetList) {
				HashMap<String, Object> targetMap = new HashMap<>();

				targetMap.put("packageId", packageId);
				targetMap.put("targetType", target);

				giftPackageMapper.insertPackageTarget(targetMap);
			}

			// 목적 수정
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
					HashMap<String, Object> oldImage = oldImageMap.get(imageId);

					if (oldImage == null || !"DETAIL".equals(oldImage.get("imageType"))) {
						throw new RuntimeException("이미지 정보가 올바르지 않습니다.");
					}

					if (!keepImageIdSet.add(imageId)) {
						throw new RuntimeException("중복된 이미지 정보가 있습니다.");
					}

					HashMap<String, Object> orderMap = new HashMap<>();

					orderMap.put("packageId", packageId);
					orderMap.put("imageId", toInt(order.get("imageId")));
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

			// 유지되지 않은 기존 상세 이미지만 삭제
			for (HashMap<String, Object> oldImage : oldImageList) {
				if ("DETAIL".equals(oldImage.get("imageType"))) {
					String imageId = String.valueOf(toInt(oldImage.get("imageId")));

					if (!keepImageIdSet.contains(imageId)) {
						HashMap<String, Object> deleteMap = new HashMap<>();

						deleteMap.put("packageId", packageId);
						deleteMap.put("imageId", toInt(oldImage.get("imageId")));

						int deleteResult = giftPackageMapper.deletePackageImageById(deleteMap);

						if (deleteResult > 0) {
							deleteImageList.add(oldImage);
						}
					}
				}
			}

			// 썸네일 교체
			boolean thumbnailRemoved = Boolean.parseBoolean(String.valueOf(map.get("thumbnailRemoved")));

			if ((thumbnailImage != null && !thumbnailImage.isEmpty()) || thumbnailRemoved) {
				for (HashMap<String, Object> oldImage : oldImageList) {
					if ("THUMBNAIL".equals(oldImage.get("imageType"))) {
						HashMap<String, Object> deleteMap = new HashMap<>();

						deleteMap.put("packageId", packageId);
						deleteMap.put("imageId", oldImage.get("imageId"));

						int deleteResult = giftPackageMapper.deletePackageImageById(deleteMap);

						if (deleteResult > 0) {
							deleteImageList.add(oldImage);
						}
					}
				}

				for (HashMap<String, Object> image : newThumbnailList) {
					image.put("packageId", packageId);
					image.put("displayOrder", 0);

					int insertResult = giftPackageMapper.insertPackageImage(image);

					if (insertResult <= 0) {
						throw new RuntimeException("썸네일 등록에 실패했습니다.");
					}
				}
			}

			// 수정한 구성 상품 상태에 따라 패키지 상태 동기화
			giftPackageMapper.updatePackageStatusByProduct();

			// DB 커밋 후 기존 파일 삭제
			deletePackageImagesAfterCommit(deleteImageList);

			return result;

		} catch (Exception e) {
			deletePackageImages(uploadedImageList);
			throw new RuntimeException(e.getMessage(), e);
		}
	}

	// 기존 패키지 기본 구성 상품 판매 상태 및 재고 확인
	private void validateExistingPackageItemsAvailable(HashMap<String, Object> map) {
		int unavailableCount = giftPackageMapper.selectUnavailablePackageItemCount(map);

		if (unavailableCount > 0) {
			throw new RuntimeException("현재 패키지에 판매 중이 아니거나 재고가 없는 구성 상품이 있습니다. 단품 상품 상태와 재고를 먼저 확인하세요.");
		}
	}

	// 등록 또는 수정할 기본 구성 상품 판매 상태 및 재고 확인
	private void validateAvailablePackageProducts(List<HashMap<String, Object>> itemList) {
		Set<Long> productIdSet = new HashSet<>();

		for (HashMap<String, Object> item : itemList) {
			String itemRole = String.valueOf(item.getOrDefault("itemRole", "MAIN")).trim().toUpperCase();

			if (!"MAIN".equals(itemRole) && !"SUB".equals(itemRole)) {
				throw new RuntimeException("기본 구성 상품 유형을 확인하세요.");
			}

			Object productId = item.get("productId");

			if (productId == null || String.valueOf(productId).isBlank()) {
				throw new RuntimeException("구성 상품 정보를 확인하세요.");
			}

			try {
				productIdSet.add(new BigDecimal(String.valueOf(productId)).longValueExact());
			} catch (Exception e) {
				throw new RuntimeException("구성 상품 번호가 올바르지 않습니다.");
			}
		}

		if (productIdSet.isEmpty()) {
			throw new RuntimeException("패키지 기본 구성 상품을 추가하세요.");
		}

		HashMap<String, Object> validationMap = new HashMap<>();
		validationMap.put("productIdList", new ArrayList<>(productIdSet));

		int unavailableCount = giftPackageMapper.selectUnavailablePackageProductCount(validationMap);

		if (unavailableCount > 0) {
			throw new RuntimeException("판매 중이 아니거나 재고가 없는 단품이 포함되어 있습니다. 판매 중이며 재고가 있는 상품만 패키지에 등록할 수 있습니다.");
		}
	}

	// 패키지 논리 삭제
	@Transactional
	public int removePackage(HashMap<String, Object> map) {
		if (map.get("packageId") == null) {
			throw new RuntimeException("패키지 번호가 없습니다.");
		}

		return giftPackageMapper.deletePackage(map);
	}

	// 구성상품 교체 옵션 유효성 검사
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

			if (additionalPrice != null && !String.valueOf(additionalPrice).isBlank()) {
				if (toInt(additionalPrice) < 0) {
					throw new RuntimeException("교체 상품 추가 금액을 확인하세요.");
				}
			}
		}
	}

	// 구성상품 교체 옵션 등록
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

	// 이미지 업로드
	private List<HashMap<String, Object>> uploadPackageImage(MultipartFile thumbnailImage,
			MultipartFile[] packageImageList) {

		List<HashMap<String, Object>> imageList = new ArrayList<>();

		String uploadPath = System.getProperty("user.dir") + "/src/main/webapp/resources/upload/giftpackage/";

		File directory = new File(uploadPath);

		if (!directory.exists()) {
			directory.mkdirs();
		}

		try {
			if (thumbnailImage != null && !thumbnailImage.isEmpty()) {
				imageList.add(savePackageImage(thumbnailImage, "THUMBNAIL", 0, uploadPath));
			}

			int displayOrder = 1;

			if (packageImageList != null) {
				for (MultipartFile file : packageImageList) {
					if (file == null || file.isEmpty()) {
						continue;
					}

					imageList.add(savePackageImage(file, "DETAIL", displayOrder++, uploadPath));
				}
			}

			return imageList;

		} catch (Exception e) {
			deletePackageImages(imageList);
			throw new RuntimeException("이미지 업로드에 실패했습니다.", e);
		}
	}

	// 이미지 파일 저장
	private HashMap<String, Object> savePackageImage(MultipartFile file, String imageType, int displayOrder,
			String uploadPath) throws Exception {

		String originalName = file.getOriginalFilename();

		if (originalName == null || originalName.lastIndexOf(".") < 0) {
			throw new RuntimeException("이미지 파일 형식이 올바르지 않습니다.");
		}

		String extension = originalName.substring(originalName.lastIndexOf(".") + 1).toLowerCase();

		if (!List.of("jpg", "jpeg", "png", "gif", "bmp").contains(extension)) {
			throw new RuntimeException("지원하지 않는 이미지 형식입니다.");
		}

		if (ImageIO.read(file.getInputStream()) == null) {
			throw new RuntimeException("이미지 파일이 올바르지 않습니다.");
		}

		String savedName = UUID.randomUUID() + "." + extension;

		File saveFile = new File(uploadPath + savedName);

		file.transferTo(saveFile);

		HashMap<String, Object> imageMap = new HashMap<>();

		imageMap.put("imageUrl", "/resources/upload/giftpackage/" + savedName);
		imageMap.put("imageOriginName", originalName);
		imageMap.put("imageName", savedName);
		imageMap.put("imageSize", String.valueOf(file.getSize()));
		imageMap.put("imageType", imageType);
		imageMap.put("displayOrder", displayOrder);

		return imageMap;
	}

	// 업로드한 이미지 파일 삭제
	private void deletePackageImages(List<HashMap<String, Object>> imageList) {
		if (imageList == null) {
			return;
		}

		for (HashMap<String, Object> image : imageList) {
			Object imageUrl = image.get("imageUrl");

			if (imageUrl == null) {
				continue;
			}

			File file = new File(System.getProperty("user.dir") + "/src/main/webapp" + imageUrl);

			if (file.exists()) {
				file.delete();
			}
		}
	}

	// DB 커밋 후 기존 파일 삭제
	private void deletePackageImagesAfterCommit(List<HashMap<String, Object>> imageList) {
		if (imageList == null || imageList.isEmpty()) {
			return;
		}

		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			deletePackageImages(imageList);
			return;
		}

		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				deletePackageImages(imageList);
			}
		});
	}
}
