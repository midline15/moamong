
package com.mori.moamong.product.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.common.service.CloudinaryService;
import com.mori.moamong.dto.BaseImage;
import com.mori.moamong.dto.Product;
import com.mori.moamong.dto.ProductImage;
import com.mori.moamong.giftpackage.mapper.GiftPackageMapper;
import com.mori.moamong.product.mapper.ProductMapper;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class ProductService {

	private final ProductMapper productMapper;
	private final GiftPackageMapper giftPackageMapper;
	private final CloudinaryService cloudinaryService;

	// 메인 카테고리에 해당하는 상품 목록 조회
	public List<Product> getProductListByMainCategory(HashMap<String, Object> map) {
		List<Product> list = new ArrayList<>();
		try {
			list = productMapper.selectProductListByMainCategory(map);
		} catch (Exception e) {
			System.out.println(e.getMessage());
		}
		return list;
	}

	// 서브 카테고리에 해당하는 상품 목록 조회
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

	// 서브 카테고리의 전체 상품 개수 조회
	public int getProductCountBySubCategory(HashMap<String, Object> map) {
		int totalCount = 0;
		try {
			totalCount = productMapper.selectProductCountBySubCategory(map);
		} catch (Exception e) {
			System.out.println(e.getMessage());
		}
		return totalCount;
	}

	// 상품 정보와 이미지 목록 조회 (관리자용)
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

	// 상품 정보와 이미지 목록 조회 (고객용)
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

	// =========================================================
	// 상품 등록
	// =========================================================

	// 상품 정보와 이미지를 함께 등록
	@Transactional(rollbackFor = Exception.class)
	public int addProduct(HashMap<String, Object> map, MultipartFile thumbnailImage, MultipartFile[] productImageList) {

		List<HashMap<String, Object>> uploadedList = new ArrayList<>();
		boolean synchronizationRegistered = false;

		try {
			validateProductStatus(map, false);
			applyStockProductStatus(map);

			String productDescription = map.get("productDescription") == null ? ""
					: map.get("productDescription").toString();

			String previewUrlJson = (String) map.get("previewUrlList");

			String[] previewUrlList = previewUrlJson == null || previewUrlJson.isBlank() ? new String[0]
					: new Gson().fromJson(previewUrlJson, String[].class);

			List<MultipartFile> newFileList = cloudinaryService.getValidFileList(productImageList);

			if (previewUrlList.length != newFileList.size()) {
				throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
			}

			List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(thumbnailImage,
					newFileList.toArray(new MultipartFile[0]));

			uploadedList = cloudinaryService.uploadImages(fileList, "product");

			int detailIndex = 0;

			for (int i = 0; i < newFileList.size(); i++) {
				HashMap<String, Object> imageMap = uploadedList
						.get((thumbnailImage != null && !thumbnailImage.isEmpty() ? 1 : 0) + detailIndex++);

				productDescription = productDescription.replace(previewUrlList[i], imageMap.get("imageUrl").toString());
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

			cloudinaryService.registerUploadedImageRollback(uploadedList);
			synchronizationRegistered = true;

			return result;

		} catch (Exception e) {
			if (!synchronizationRegistered) {
				cloudinaryService.deleteUploadedImages(uploadedList);
			}

			System.out.println(e.getMessage());
			throw new RuntimeException(e);
		}
	}

	// =========================================================
	// 상품 수정
	// =========================================================

	// 상품 정보 수정 및 이미지 추가, 삭제, 순서 변경
	@Transactional(rollbackFor = Exception.class)
	public int editProduct(HashMap<String, Object> map, MultipartFile thumbnailImage,
			MultipartFile[] productImageList) {

		List<BaseImage> deleteImageList = new ArrayList<>();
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

			List<HashMap<String, Object>> imageOrderList = new Gson().fromJson(imageOrderJson,
					new TypeToken<List<HashMap<String, Object>>>() {
					}.getType());

			if (imageOrderList == null) {
				throw new RuntimeException("상품 이미지 목록이 올바르지 않습니다.");
			}

			List<MultipartFile> newFileList = cloudinaryService.getValidFileList(productImageList);

			String previewUrlJson = (String) map.get("previewUrlList");

			List<String> previewUrlList = previewUrlJson == null || previewUrlJson.isBlank() ? new ArrayList<>()
					: new Gson().fromJson(previewUrlJson, new TypeToken<List<String>>() {
					}.getType());

			if (previewUrlList == null || previewUrlList.size() != newFileList.size()) {
				throw new RuntimeException("이미지 미리보기 정보가 일치하지 않습니다.");
			}

			Set<Long> keepImageIdSet = new HashSet<>();
			Set<Integer> usedFileIndexSet = new HashSet<>();

			// 이미지 목록 검증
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

			List<HashMap<String, Object>> fileList = cloudinaryService.createImageFileList(thumbnailImage,
					newFileList.toArray(new MultipartFile[0]));

			uploadedList = cloudinaryService.uploadImages(fileList, "product");

			cloudinaryService.registerUploadedImageRollback(uploadedList);
			synchronizationRegistered = true;

			HashMap<String, Object> thumbnailMap = null;
			List<HashMap<String, Object>> uploadedDetailList = new ArrayList<>();

			for (HashMap<String, Object> image : uploadedList) {

				if ("THUMBNAIL".equals(image.get("imageType"))) {
					thumbnailMap = image;

				} else if ("DETAIL".equals(image.get("imageType"))) {
					uploadedDetailList.add(image);
				}
			}

			String productDescription = map.get("productDescription") == null ? ""
					: map.get("productDescription").toString();

			int displayOrder = 1;

			// 최종 이미지 순서 반영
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

					productDescription = productDescription.replace(previewUrlList.get(fileIndex),
							newImage.get("imageUrl").toString());

					productMapper.insertProductImage(newImage);
				}

				displayOrder++;
			}

			// 제외된 기존 상세 이미지 삭제
			for (ProductImage image : oldImageList) {

				if ("DETAIL".equals(image.getImageType()) && !keepImageIdSet.contains(image.getImageId())) {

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

			// 재고에 따라 상품 판매 상태 자동 변경
			applyStockProductStatus(map);

			map.put("productDescription", productDescription);

			int result = productMapper.updateProduct(map);

			if (result <= 0) {
				throw new RuntimeException("상품 정보 수정에 실패했습니다.");
			}

			// 단품 상태 변경에 따라 연결된 패키지 상태도 갱신
			giftPackageMapper.updatePackageStatusByProduct();

			// DB 커밋 성공 후 기존 Cloudinary 이미지 삭제
			cloudinaryService.registerOldImageDeletionAfterCommit(deleteImageList);

			return result;

		} catch (Exception e) {

			if (!synchronizationRegistered) {
				cloudinaryService.deleteUploadedImages(uploadedList);
			}

			System.out.println(e.getMessage());
			throw new RuntimeException(e);
		}
	}

	// =========================================================
	// 공통 처리 메서드
	// =========================================================

	// 재고 수량에 따라 상품 판매 상태 자동 변경
	private void applyStockProductStatus(HashMap<String, Object> map) {

	    int stockQuantity = Integer.parseInt(map.get("stockQuantity").toString());

	    // 재고가 0이면 판매중 상태를 품절로 변경
	    if (stockQuantity <= 0 && "SELLING".equals(map.get("productStatus"))) {
	        map.put("productStatus", "SOLD_OUT");
	    }
	}

	// 상품 상태값 검증
	private void validateProductStatus(HashMap<String, Object> map, boolean allowDelete) {

		Object statusObject = map.get("productStatus");

		if (statusObject == null) {
			throw new RuntimeException("상품 상태값이 없습니다.");
		}

		String status = statusObject.toString();

		boolean validStatus = "SELLING".equals(status) || "SOLD_OUT".equals(status) || "HIDDEN".equals(status);

		if (allowDelete && "DELETE".equals(status)) {
			validStatus = true;
		}

		if (!validStatus) {
			throw new RuntimeException("올바른 상품 상태값이 아닙니다.");
		}
	}

	// =========================================================
	// 상품 상태 및 관리자 상품 조회
	// =========================================================

	// 상품 상태 수정 (판매, 품절, 숨김, 삭제)
	@Transactional(rollbackFor = Exception.class)
	public int editProductStatus(HashMap<String, Object> map) {

		try {
			if (map.get("productId") == null) {
				return 0;
			}

			validateProductStatus(map, true);

			int result = productMapper.updateProductStatus(map);

			if (result > 0) {
				// 단품 상태 변경에 따라 연결된 패키지 상태도 갱신
				giftPackageMapper.updatePackageStatusByProduct();
			}

			return result;

		} catch (Exception e) {
			System.out.println(e.getMessage());
			throw new RuntimeException(e);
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

	// 패키지 구성 상품 선택용 목록 조회
	public List<Product> getPackageProductList(HashMap<String, Object> map) {

		List<Product> list = new ArrayList<>();

		try {
			int pageSize = Integer.parseInt(map.getOrDefault("pageSize", "10").toString());

			int offset = Integer.parseInt(map.getOrDefault("offset", "0").toString());

			map.put("pageSize", pageSize);
			map.put("offset", offset);

			list = productMapper.selectPackageProductList(map);

		} catch (Exception e) {
			System.out.println(e.getMessage());
		}

		return list;
	}

	// 패키지 구성 상품 선택용 전체 개수 조회
	public int getPackageProductCount(HashMap<String, Object> map) {

		int totalCount = 0;

		try {
			totalCount = productMapper.selectPackageProductCount(map);
		} catch (Exception e) {
			System.out.println(e.getMessage());
		}

		return totalCount;
	}
}
