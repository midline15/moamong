
package com.mori.moamong.product.service;

import lombok.RequiredArgsConstructor;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mori.moamong.dto.Product;
import com.mori.moamong.dto.ProductImage;
import com.mori.moamong.product.mapper.ProductMapper;

@RequiredArgsConstructor
@Service
public class ProductService {

	private final ProductMapper productMapper;

	public List<Product> getProductListByMainCategory(HashMap<String, Object> map) {
		List<Product> list = new ArrayList<>();

		try {
			list = productMapper.selectProductListByMainCategory(map);
		} catch (Exception e) {
			System.out.println(e.getMessage());
		}

		return list;
	}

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

	public int getProductCountBySubCategory(HashMap<String, Object> map) {
		int totalCount = 0;

		try {
			totalCount = productMapper.selectProductCountBySubCategory(map);
		} catch (Exception e) {
			System.out.println(e.getMessage());
		}

		return totalCount;
	}

	// 상품 정보 조회 (관리자용)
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

	// 상품 정보 조회 (고객용)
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

	// 상품 등록
	@Transactional(rollbackFor = Exception.class)
	public int addProduct(HashMap<String, Object> map, MultipartFile thumbnailImage, MultipartFile[] productImageList) {

		int result = 0;
		List<HashMap<String, Object>> imageList = new ArrayList<>();

		try {
			validateProductStatus(map, false);

			int stockQuantity = Integer.parseInt(map.get("stockQuantity").toString());

			if (stockQuantity <= 0 && "SELLING".equals(map.get("productStatus"))) {
				map.put("productStatus", "SOLD_OUT");
			}

			String productDescription = (String) map.get("productDescription");

			if (productDescription == null) {
				productDescription = "";
			}

			String previewUrlJson = (String) map.get("previewUrlList");

			String[] previewUrlList = new Gson().fromJson(previewUrlJson, String[].class);

			if (productImageList != null && productImageList.length > 0) {

				if (previewUrlList == null || previewUrlList.length != productImageList.length) {
					throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
				}
			}

			if (thumbnailImage != null || productImageList != null) {
				imageList = uploadProductImage(thumbnailImage,
						productImageList != null ? productImageList : new MultipartFile[0]);
			}

			if (productImageList != null && previewUrlList != null) {

				int imageMapIndex = thumbnailImage != null && !thumbnailImage.isEmpty() ? 1 : 0;

				for (int i = 0; i < productImageList.length; i++) {

					MultipartFile file = productImageList[i];

					if (file == null || file.isEmpty()) {
						continue;
					}

					HashMap<String, Object> imageMap = imageList.get(imageMapIndex++);

					productDescription = productDescription.replace(previewUrlList[i],
							imageMap.get("imageUrl").toString());
				}
			}

			map.put("productDescription", productDescription);

			result = productMapper.insertProduct(map);

			if (result > 0) {

				long productId = Long.parseLong(map.get("productId").toString());

				for (HashMap<String, Object> imageMap : imageList) {
					imageMap.put("productId", productId);
					productMapper.insertProductImage(imageMap);
				}

			} else {
				throw new RuntimeException("상품 등록에 실패했습니다.");
			}

		} catch (Exception e) {

			System.out.println(e.getMessage());

			for (HashMap<String, Object> imageMap : imageList) {

				File file = new File(System.getProperty("user.dir") + "/src/main/webapp" + imageMap.get("imageUrl"));

				if (file.exists() && !file.delete()) {
					System.out.println("이미지 파일 삭제 실패: " + file.getAbsolutePath());
				}
			}

			throw new RuntimeException(e);
		}

		return result;
	}

	// 이미지 파일 저장
	private List<HashMap<String, Object>> uploadProductImage(MultipartFile thumbnailImage,
			MultipartFile[] productImageList) {

		List<HashMap<String, Object>> imageList = new ArrayList<>();

		try {

			String uploadPath = System.getProperty("user.dir") + "/src/main/webapp/resources/upload/product/";

			File folder = new File(uploadPath);

			if (!folder.exists() && !folder.mkdirs()) {
				throw new RuntimeException("이미지 업로드 폴더 생성 실패");
			}

			if (!folder.isDirectory() || !folder.canWrite()) {
				throw new RuntimeException("이미지 업로드 폴더에 접근할 수 없습니다.");
			}

			if (thumbnailImage != null && !thumbnailImage.isEmpty()) {
				saveProductImage(thumbnailImage, "THUMBNAIL", 0, imageList, uploadPath);
			}

			int displayOrder = 1;

			if (productImageList != null) {

				for (MultipartFile file : productImageList) {

					if (file != null && !file.isEmpty()) {
						saveProductImage(file, "DETAIL", displayOrder++, imageList, uploadPath);
					}
				}
			}

		} catch (Exception e) {

			System.out.println(e.getMessage());

			for (HashMap<String, Object> imageMap : imageList) {

				File file = new File(System.getProperty("user.dir") + "/src/main/webapp" + imageMap.get("imageUrl"));

				if (file.exists() && !file.delete()) {
					System.out.println("이미지 파일 삭제 실패: " + file.getAbsolutePath());
				}
			}

			throw new RuntimeException(e);
		}

		return imageList;
	}

	// 이미지 파일 검증 및 저장
	private void saveProductImage(MultipartFile file, String imageType, int displayOrder,
			List<HashMap<String, Object>> imageList, String uploadPath) throws Exception {

		String originalName = file.getOriginalFilename();

		if (originalName == null || !originalName.contains(".")) {
			throw new RuntimeException("올바르지 않은 이미지 파일명입니다.");
		}

		String extension = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();

		if (!extension.matches("\\.(jpg|jpeg|png|gif|bmp)")) {
			throw new RuntimeException("지원하지 않는 이미지 형식입니다.");
		}

		try (ImageInputStream inputStream = ImageIO.createImageInputStream(file.getInputStream())) {

			if (inputStream == null) {
				throw new RuntimeException("이미지 파일을 읽을 수 없습니다.");
			}

			Iterator<ImageReader> readers = ImageIO.getImageReaders(inputStream);

			if (!readers.hasNext()) {
				throw new RuntimeException("올바르지 않은 이미지 파일입니다.");
			}

			ImageReader reader = readers.next();

			try {

				reader.setInput(inputStream);

				String imageFormat = reader.getFormatName().toLowerCase();

				boolean isJpeg = extension.equals(".jpg") || extension.equals(".jpeg");

				if (isJpeg ? !imageFormat.equals("jpeg") : !extension.equals("." + imageFormat)) {
					throw new RuntimeException("파일 확장자와 이미지 형식이 일치하지 않습니다.");
				}

				reader.read(0);

			} finally {
				reader.dispose();
			}
		}

		String fileName = UUID.randomUUID().toString() + extension;

		HashMap<String, Object> imageMap = new HashMap<>();

		imageMap.put("imageUrl", "/resources/upload/product/" + fileName);
		imageMap.put("imageOriginName", originalName);
		imageMap.put("imageName", fileName);
		imageMap.put("imageSize", file.getSize());
		imageMap.put("imageType", imageType);
		imageMap.put("displayOrder", displayOrder);

		imageList.add(imageMap);

		File saveFile = new File(uploadPath + fileName);
		file.transferTo(saveFile);
	}

	// 상품 수정 및 이미지 교체
	@Transactional(rollbackFor = Exception.class)
	public int editProduct(HashMap<String, Object> map, MultipartFile thumbnailImage,
			MultipartFile[] productImageList) {

		List<File> deleteFileList = new ArrayList<>();
		List<HashMap<String, Object>> uploadedList = new ArrayList<>();

		try {

			// 상품 ID 확인
			if (map.get("productId") == null) {
				throw new RuntimeException("상품 정보가 없습니다.");
			}

			long productId = Long.parseLong(map.get("productId").toString());

			if (productId <= 0) {
				throw new RuntimeException("올바르지 않은 상품 번호입니다.");
			}

			map.put("productId", productId);

			// 기존 상품 조회
			Product oldProduct = productMapper.selectProductInfo(map);

			if (oldProduct == null) {
				throw new RuntimeException("상품 정보를 찾을 수 없습니다.");
			}

			if ("DELETE".equals(oldProduct.getProductStatus())) {
				throw new RuntimeException("삭제된 상품은 수정할 수 없습니다.");
			}

			validateProductStatus(map, false);

			// 기존 상품 이미지 조회
			List<ProductImage> oldImageList = productMapper.selectProductImageList(map);

			if (oldImageList == null) {
				oldImageList = new ArrayList<>();
			}

			// 기존 이미지 ID 조회용 Map
			HashMap<Long, ProductImage> oldImageMap = new HashMap<>();

			for (ProductImage image : oldImageList) {
				oldImageMap.put(image.getImageId(), image);
			}

			// 이미지 순서 목록 파싱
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

			// 새 상세 이미지 파일 정리
			List<MultipartFile> newFileList = new ArrayList<>();

			if (productImageList != null) {

				for (MultipartFile file : productImageList) {

					if (file != null && !file.isEmpty()) {
						newFileList.add(file);
					}
				}
			}

			// 신규 이미지 미리보기 URL 파싱
			String previewUrlJson = (String) map.get("previewUrlList");

			List<String> previewUrlList = new ArrayList<>();

			if (previewUrlJson != null && !previewUrlJson.isBlank()) {

				previewUrlList = new Gson().fromJson(previewUrlJson, new TypeToken<List<String>>() {
				}.getType());
			}

			if (previewUrlList == null || previewUrlList.size() != newFileList.size()) {
				throw new RuntimeException("이미지 미리보기 정보가 일치하지 않습니다.");
			}

			// 기존 이미지 / 신규 이미지 목록 검증
			Set<Long> keepImageIdSet = new HashSet<>();
			Set<Integer> usedFileIndexSet = new HashSet<>();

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

			// 모든 신규 파일이 최종 이미지 목록에 포함됐는지 확인
			if (usedFileIndexSet.size() != newFileList.size()) {
				throw new RuntimeException("상세 이미지 파일 정보가 일치하지 않습니다.");
			}

			// 썸네일 삭제 여부
			boolean deleteThumbnail = Boolean.parseBoolean(String.valueOf(map.get("deleteThumbnail")));

			// 새 썸네일 및 상세 이미지 업로드
			uploadedList = uploadProductImage(thumbnailImage, newFileList.toArray(new MultipartFile[0]));

			// 트랜잭션 결과에 따른 파일 정리
			List<HashMap<String, Object>> finalUploadedList = uploadedList;

			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

				@Override
				public void afterCommit() {

					for (File file : deleteFileList) {

						if (file.exists() && !file.delete()) {
							System.out.println("이미지 파일 삭제 실패: " + file.getAbsolutePath());
						}
					}
				}

				@Override
				public void afterCompletion(int status) {

					if (status != STATUS_COMMITTED) {

						for (HashMap<String, Object> image : finalUploadedList) {

							File file = new File(
									System.getProperty("user.dir") + "/src/main/webapp" + image.get("imageUrl"));

							if (file.exists() && !file.delete()) {
								System.out.println("이미지 파일 삭제 실패: " + file.getAbsolutePath());
							}
						}
					}
				}
			});

			// 업로드된 썸네일과 상세 이미지 구분
			HashMap<String, Object> thumbnailMap = null;
			List<HashMap<String, Object>> uploadedDetailList = new ArrayList<>();

			for (HashMap<String, Object> image : uploadedList) {

				if ("THUMBNAIL".equals(image.get("imageType"))) {
					thumbnailMap = image;
				} else if ("DETAIL".equals(image.get("imageType"))) {
					uploadedDetailList.add(image);
				}
			}

			// 상세 이미지 최종 반영
			int displayOrder = 1;

			String productDescription = (String) map.get("productDescription");

			if (productDescription == null) {
				productDescription = "";
			}

			for (HashMap<String, Object> image : imageOrderList) {

				String type = String.valueOf(image.get("type"));

				if ("EXISTING".equals(type)) {

					long imageId = ((Number) image.get("imageId")).longValue();

					HashMap<String, Object> updateMap = new HashMap<>();
					updateMap.put("imageId", imageId);
					updateMap.put("productId", productId);
					updateMap.put("displayOrder", displayOrder);

					productMapper.updateProductImageDisplayOrder(updateMap);

				} else if ("NEW".equals(type)) {

					int fileIndex = ((Number) image.get("fileIndex")).intValue();

					HashMap<String, Object> newImage = uploadedDetailList.get(fileIndex);

					newImage.put("productId", productId);
					newImage.put("displayOrder", displayOrder);

					// Summernote 미리보기 URL을 실제 업로드 URL로 변경
					productDescription = productDescription.replace(previewUrlList.get(fileIndex),
							newImage.get("imageUrl").toString());

					productMapper.insertProductImage(newImage);
				}

				displayOrder++;
			}

			map.put("productDescription", productDescription);

			// 최종 목록에서 제외된 기존 상세 이미지 삭제
			for (ProductImage image : oldImageList) {

				if ("DETAIL".equals(image.getImageType()) && !keepImageIdSet.contains(image.getImageId())) {

					HashMap<String, Object> deleteMap = new HashMap<>();
					deleteMap.put("imageId", image.getImageId());
					deleteMap.put("productId", productId);

					productMapper.deleteProductImage(deleteMap);

					deleteFileList
							.add(new File(System.getProperty("user.dir") + "/src/main/webapp" + image.getImageUrl()));
				}
			}

			// 썸네일 처리
			if (thumbnailMap != null || deleteThumbnail) {

				for (ProductImage image : oldImageList) {

					if ("THUMBNAIL".equals(image.getImageType())) {

						HashMap<String, Object> deleteMap = new HashMap<>();
						deleteMap.put("imageId", image.getImageId());
						deleteMap.put("productId", productId);

						productMapper.deleteProductImage(deleteMap);

						deleteFileList.add(
								new File(System.getProperty("user.dir") + "/src/main/webapp" + image.getImageUrl()));
					}
				}

				if (thumbnailMap != null) {
					thumbnailMap.put("productId", productId);
					productMapper.insertProductImage(thumbnailMap);
				}
			}

			// 재고가 0이면 판매중 상태만 자동 품절 처리
			int stockQuantity = Integer.parseInt(map.get("stockQuantity").toString());

			String productStatus = map.get("productStatus").toString();

			if (stockQuantity <= 0 && "SELLING".equals(productStatus)) {
			    map.put("productStatus", "SOLD_OUT");
			}

			// 상품 정보 수정
			int result = productMapper.updateProduct(map);

			if (result <= 0) {
				throw new RuntimeException("상품 정보 수정에 실패했습니다.");
			}

			return result;

		} catch (Exception e) {

			System.out.println(e.getMessage());
			throw new RuntimeException(e);
		}
	}

	// 상품 상태 수정
	public int editProductStatus(HashMap<String, Object> map) {

		try {

			if (map.get("productId") == null) {
				return 0;
			}

			validateProductStatus(map, true);

			return productMapper.updateProductStatus(map);

		} catch (Exception e) {

			System.out.println(e.getMessage());
			return 0;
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
}
