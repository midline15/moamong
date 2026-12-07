<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

	<!DOCTYPE html>
	<html lang="ko">

	<head>
		<meta charset="UTF-8">
		<meta name="viewport" content="width=device-width, initial-scale=1.0">
		<title>상품 수정</title>

		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/adminLayout.css">
		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/product/add.css">
		<link href="https://cdn.jsdelivr.net/npm/summernote@0.8.20/dist/summernote-lite.min.css" rel="stylesheet">
	</head>

	<body>

		<%@ include file="/WEB-INF/common/adminHeader.jsp" %>

			<div class="adm-shell">

				<%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

					<main class="adm-main">

						<div id="app" class="admin-product">

							<div class="page-header">
								<h2>상품(단품) 수정</h2>
								<p>등록된 상품 정보를 수정할 수 있습니다.</p>
							</div>

							<!-- 상품 정보 -->
							<section class="form-section">

								<h3>상품 정보</h3>

								<div class="form-group">
									<label for="productName">상품명</label>
									<input id="productName" type="text" v-model.trim="info.productName">
								</div>

								<div class="form-group">

									<label for="mainCategoryId">대분류</label>

									<select id="mainCategoryId" v-model="selectedMainCategoryId"
										@change="fnMainCategoryChange">

										<option value="">대분류 선택</option>

										<option v-for="category in mainCategoryList" :key="category.categoryId"
											:value="String(category.categoryId)">
											{{ category.categoryName }}
										</option>

									</select>

								</div>

								<div class="form-group">

									<label for="categoryId">소분류</label>

									<select id="categoryId" v-model="info.categoryId"
										:disabled="!selectedMainCategoryId">

										<option value="">소분류 선택</option>

										<option v-for="category in subCategoryList" :key="category.categoryId"
											:value="String(category.categoryId)">
											{{ category.categoryName }}
										</option>

									</select>

								</div>

								<div class="form-group">

									<label for="productDescription">상품 설명</label>
									<textarea id="productDescription"></textarea>

								</div>

								<div class="form-group">
									<label for="price">가격</label>
									<input id="price" type="number" v-model="info.price" min="0">
								</div>

								<div class="form-group">
									<label for="stockQuantity">재고 수량</label>
									<input id="stockQuantity" type="number" v-model="info.stockQuantity" min="0">
								</div>

								<div class="form-group">

									<label for="productStatus">판매 상태</label>

									<select id="productStatus" v-model="info.productStatus">
										<option value="SELLING">판매중</option>
										<option value="SOLD_OUT">품절</option>
										<option value="HIDDEN">숨김</option>
									</select>

								</div>

							</section>

							<!-- 단품 추가 옵션 -->
							<section class="form-section product-extra-section">

								<div class="product-extra-header">

									<h3>단품 추가 옵션</h3>

									<button type="button" class="extra-btn extra-btn-dark" @click="fnAddProductExtra">
										옵션 그룹 추가
									</button>

								</div>

								<div v-for="(extra, extraIndex) in productExtraList"
									:key="extra.productExtraId || extraIndex" class="product-extra-group">

									<div class="extra-field-row">

										<label>옵션 유형</label>

										<select v-model="extra.extraType">

											<option value="">유형 선택</option>
											<option value="GIFT_WRAPPING">선물 포장</option>
											<option value="MESSAGE_CARD">메시지 카드</option>
											<option value="SHOPPING_BAG">쇼핑백</option>

										</select>

									</div>

									<div class="extra-field-row">

										<label>옵션 그룹명</label>

										<input type="text" v-model.trim="extra.extraName" placeholder="예: 포장 색상">

									</div>

									<div class="extra-field-row">

										<label>필수 여부</label>

										<select v-model.number="extra.isRequired">

											<option :value="1">필수</option>
											<option :value="0">선택</option>

										</select>

									</div>

									<div class="extra-option-header">

										<strong>선택 항목</strong>

										<button type="button" class="extra-btn extra-btn-dark"
											@click="fnAddProductExtraOption(extraIndex)">
											항목 추가
										</button>

									</div>

									<div class="extra-option-list" v-if="extra.optionList.length > 0">

										<div v-for="(option, optionIndex) in extra.optionList"
											:key="option.productExtraOptionId || optionIndex" class="extra-option-row">

											<input type="text" v-model.trim="option.optionName" placeholder="항목명">

											<input type="number" v-model.number="option.additionalPrice" min="0"
												placeholder="추가 금액">

											<button type="button" class="extra-btn extra-btn-light"
												@click="fnRemoveProductExtraOption(extraIndex, optionIndex)">
												삭제
											</button>

										</div>

									</div>

									<button type="button" class="extra-btn extra-btn-light extra-group-delete"
										@click="fnRemoveProductExtra(extraIndex)">
										옵션 그룹 삭제
									</button>

								</div>

							</section>

							<!-- 썸네일 이미지 -->
							<section class="form-section">

								<h3>썸네일 이미지</h3>

								<div class="image-upload thumbnail-upload">

									<!-- 실제 파일 입력은 숨김 -->
									<input ref="thumbnailInput" type="file" accept="image/*" @change="fnThumbnailChange"
										hidden>

									<!-- 썸네일 선택 -->
									<button type="button" class="thumbnail-select-btn"
										@click="$refs.thumbnailInput.click()">
										썸네일 이미지 선택
									</button>

									<!-- 기존 이미지 또는 새 이미지 미리보기 -->
									<div v-if="thumbnailUrl || thumbnailPreviewUrl" class="image-item thumbnail-item">

										<p v-if="thumbnailImage">
											새 썸네일: {{ thumbnailImage.name }}
										</p>

										<p v-else>
											현재 썸네일
										</p>

										<img :src="thumbnailPreviewUrl || thumbnailUrl" alt="썸네일 미리보기">

										<button type="button" @click="fnDeleteThumbnail">
											삭제
										</button>

									</div>

									<!-- 이미지가 없는 경우 -->
									<p v-if="!thumbnailUrl && !thumbnailPreviewUrl" class="thumbnail-empty">
										선택한 썸네일 이미지가 없습니다.
									</p>

									<p class="thumbnail-guide">
										새 이미지를 선택하면 기존 썸네일이 교체됩니다.
										새 이미지를 선택하지 않으면 기존 이미지가 유지됩니다.
									</p>

								</div>

							</section>

							<!-- 수정 및 삭제 버튼 -->
							<div class="form-buttons">

								<div class="form-actions">

									<button type="button" class="btn-cancel" @click="fnCancel">
										취소
									</button>

									<button type="button" class="btn-submit" @click="fnProductEdit">
										수정
									</button>

								</div>

								<form class="form-remove">
									<button type="button" class="btn-cancel" @click="fnProductDelete">
										삭제
									</button>
								</form>

							</div>

						</div>

					</main>

			</div>

			<script src="https://code.jquery.com/jquery-3.7.1.js"></script>

			<script src="https://cdn.jsdelivr.net/npm/summernote@0.8.20/dist/summernote-lite.min.js"></script>

			<script src="https://cdn.jsdelivr.net/npm/summernote@0.8.20/dist/lang/summernote-ko-KR.min.js"></script>

			<script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>

			<script src="${pageContext.request.contextPath}/js/page-change.js"></script>

			<script>

				const app = Vue.createApp({

					data() {

						return {

							contextPath: "${pageContext.request.contextPath}",

							productId: "${productId}",

							info: {
								productName: "",
								categoryId: "",
								productDescription: "",
								price: "",
								stockQuantity: "",
								productStatus: ""
							},

							// 카테고리
							mainCategoryList: [],
							subCategoryList: [],
							selectedMainCategoryId: "",

							// 추가 옵션 그룹과 선택 항목
							productExtraList: [],

							// 기존 상세 이미지
							existingDetailImageList: [],

							// 새 상세 이미지
							productImageList: [],

							// 썸네일
							thumbnailImage: null,
							thumbnailUrl: "",
							thumbnailPreviewUrl: "",
							deleteThumbnail: false

						};

					},

					methods: {

						// 대분류 조회
						fnGetMainCategoryList() {

							let self = this;

							$.ajax({

								url: self.contextPath + "/admin/product/category/list.dox",
								type: "POST",
								dataType: "json",

								data: {
									categoryDepth: 1
								},

								success(data) {

									self.mainCategoryList = Array.isArray(data.categoryList)
										? data.categoryList
										: [];

									if (self.info.categoryId) {
										self.fnSetCategory();
									}

								},

								error(xhr) {

									console.log(xhr.responseText);
									alert("대분류를 불러오는 중 오류가 발생했습니다.");

								}

							});

						},

						// 기존 상품의 소분류에 맞는 대분류 설정
						fnSetCategory() {

							let self = this;

							if (!self.info.categoryId || self.mainCategoryList.length === 0) {
								return;
							}

							let requests = self.mainCategoryList.map(function (category) {

								return $.ajax({

									url: self.contextPath + "/admin/product/category/list.dox",
									type: "POST",
									dataType: "json",

									data: {
										parentCategoryId: category.categoryId,
										categoryDepth: 2
									}

								});

							});

							Promise.all(requests).then(function (results) {

								let targetCategoryId = String(self.info.categoryId);

								for (let i = 0; i < results.length; i++) {

									let list = Array.isArray(results[i].categoryList)
										? results[i].categoryList
										: [];

									let exists = list.some(function (category) {
										return String(category.categoryId) === targetCategoryId;
									});

									if (exists) {

										self.selectedMainCategoryId =
											String(self.mainCategoryList[i].categoryId);

										self.subCategoryList = list;

										return;

									}

								}

							}).catch(function (error) {

								console.log(error);
								alert("카테고리 정보를 불러오는 중 오류가 발생했습니다.");

							});

						},

						// 대분류 변경 시 기존 소분류 초기화
						fnMainCategoryChange() {

							this.info.categoryId = "";
							this.subCategoryList = [];

							if (!this.selectedMainCategoryId) {
								return;
							}

							this.fnGetSubCategoryList();

						},

						// 선택한 대분류의 소분류 조회
						fnGetSubCategoryList() {

							let self = this;

							$.ajax({

								url: self.contextPath + "/admin/product/category/list.dox",
								type: "POST",
								dataType: "json",

								data: {
									parentCategoryId: self.selectedMainCategoryId,
									categoryDepth: 2
								},

								success(data) {

									self.subCategoryList = Array.isArray(data.categoryList)
										? data.categoryList
										: [];

								},

								error(xhr) {

									console.log(xhr.responseText);
									alert("소분류를 불러오는 중 오류가 발생했습니다.");

								}

							});

						},

						// 기존 옵션 유형을 현재 유형 코드로 변환
						fnNormalizeExtraType(type) {

							const typeMap = {
								BOX_COLOR: "GIFT_WRAPPING",
								CARD: "MESSAGE_CARD"
							};

							return typeMap[type] || type || "";

						},

						// 기존 옵션 그룹과 선택 항목을 ID 기준으로 연결
						fnSetProductExtraList(extraList, optionList) {

							if (!Array.isArray(extraList)) {
								this.productExtraList = [];
								return;
							}

							optionList = Array.isArray(optionList) ? optionList : [];

							this.productExtraList = extraList.map(extra => ({

								...extra,

								extraType: this.fnNormalizeExtraType(extra.extraType),

								isRequired: Number(extra.isRequired),

								optionList: optionList
									.filter(option =>
										String(option.productExtraId) ===
										String(extra.productExtraId)
									)
									.map(option => ({

										...option,

										additionalPrice: Number(option.additionalPrice || 0)

									}))

							}));

						},

						// 새 옵션 그룹 추가
						fnAddProductExtra() {

							this.productExtraList.push({

								productExtraId: null,
								extraType: "",
								extraName: "",
								isRequired: 1,
								optionList: []

							});

						},

						// 옵션 그룹 삭제
						fnRemoveProductExtra(extraIndex) {

							this.productExtraList.splice(extraIndex, 1);

						},

						// 선택 항목 추가
						fnAddProductExtraOption(extraIndex) {

							this.productExtraList[extraIndex].optionList.push({

								productExtraOptionId: null,
								optionName: "",
								additionalPrice: 0

							});

						},

						// 선택 항목 삭제
						fnRemoveProductExtraOption(extraIndex, optionIndex) {

							this.productExtraList[extraIndex].optionList.splice(optionIndex, 1);

						},

						// 옵션 유형, 그룹명, 필수 여부와 선택 항목 검증
						fnValidateProductExtra() {

							const validTypes = [
								"GIFT_WRAPPING",
								"MESSAGE_CARD",
								"SHOPPING_BAG"
							];

							for (let i = 0; i < this.productExtraList.length; i++) {

								let extra = this.productExtraList[i];

								if (!validTypes.includes(extra.extraType)) {

									alert("옵션 유형을 선택해 주세요.");
									return false;

								}

								if (!extra.extraName || !extra.extraName.trim()) {

									alert("옵션 그룹명을 입력해 주세요.");
									return false;

								}

								if (![0, 1].includes(Number(extra.isRequired))) {

									alert("옵션 필수 여부를 확인해 주세요.");
									return false;

								}

								if (!Array.isArray(extra.optionList) || extra.optionList.length === 0) {

									alert("각 옵션 그룹에 선택 항목을 하나 이상 추가해 주세요.");
									return false;

								}

								for (let j = 0; j < extra.optionList.length; j++) {

									let option = extra.optionList[j];

									if (!option.optionName || !option.optionName.trim()) {

										alert("선택 항목명을 입력해 주세요.");
										return false;

									}

									if (option.additionalPrice === ""
										|| option.additionalPrice === null
										|| option.additionalPrice === undefined
										|| !Number.isInteger(Number(option.additionalPrice))
										|| Number(option.additionalPrice) < 0) {

										alert("추가 금액은 0 이상의 정수로 입력해 주세요.");
										return false;

									}

								}

							}

							return true;

						},

						// 상품 정보와 추가 옵션 및 이미지 목록 조회
						fnProductInfo() {

							let self = this;

							$.ajax({

								url: self.contextPath + "/admin/product/view.dox",
								type: "POST",
								dataType: "json",

								data: {
									productId: self.productId
								},

								success(data) {

									if (!data.info) {

										alert("상품 정보를 불러오지 못했습니다.");
										return;

									}

									// 기존 상품 정보
									self.info = data.info;
									self.info.categoryId = String(data.info.categoryId);

									// 기존 이미지 목록
									let imageList = data.info.productImageList || [];

									// 기존 썸네일
									let thumbnail = imageList.find(function (image) {
										return image.imageType === "THUMBNAIL";
									});

									self.thumbnailUrl = thumbnail
										? self.contextPath + thumbnail.imageUrl
										: "";

									// 기존 상세 이미지
									self.existingDetailImageList = imageList.filter(function (image) {
										return image.imageType === "DETAIL";
									});

									// 기존 추가 옵션 그룹과 선택 항목
									const extraList = data.productExtraList || [];
									const extraOptionList = data.productExtraOptionList || [];

									self.fnSetProductExtraList(
										extraList,
										extraOptionList
									);

									// 기존 상세 설명 표시
									$("#productDescription").summernote(
										"code",
										self.info.productDescription || ""
									);

									// 기존 카테고리 설정
									if (self.mainCategoryList.length > 0) {
										self.fnSetCategory();
									}

								},

								error(xhr) {

									console.log(xhr.responseText);
									alert("상품 정보를 불러오는 중 오류가 발생했습니다.");

								}

							});

						},

						// 썸네일 이미지 변경
						fnThumbnailChange(event) {

							let file = event.target.files[0];

							if (!file) {
								return;
							}

							if (!file.type.startsWith("image/")) {

								alert("이미지 파일만 등록할 수 있습니다.");
								event.target.value = "";
								return;

							}

							if (file.size > 50 * 1024 * 1024) {

								alert("이미지는 50MB 이하만 등록할 수 있습니다.");
								event.target.value = "";
								return;

							}

							if (this.thumbnailPreviewUrl) {
								URL.revokeObjectURL(this.thumbnailPreviewUrl);
							}

							this.thumbnailImage = file;
							this.thumbnailPreviewUrl = URL.createObjectURL(file);
							this.deleteThumbnail = false;

							event.target.value = "";

						},

						// 썸네일 삭제
						fnDeleteThumbnail() {

							if (this.thumbnailPreviewUrl) {
								URL.revokeObjectURL(this.thumbnailPreviewUrl);
							}

							this.thumbnailImage = null;
							this.thumbnailUrl = "";
							this.thumbnailPreviewUrl = "";
							this.deleteThumbnail = true;

							this.$refs.thumbnailInput.value = "";

						},

						// Summernote 상세 이미지 등록
						fnSummernoteImageUpload(files) {

							let self = this;

							for (let i = 0; i < files.length; i++) {

								let file = files[i];

								if (!file.type.startsWith("image/")) {

									alert("이미지 파일만 등록할 수 있습니다.");
									continue;

								}

								if (file.size > 50 * 1024 * 1024) {

									alert("이미지는 50MB 이하만 등록할 수 있습니다.");
									continue;

								}

								let reader = new FileReader();

								reader.onload = function (event) {

									let imageUrl = event.target.result;

									self.productImageList.push({

										file: file,
										previewUrl: imageUrl

									});

									$("#productDescription").summernote(
										"insertImage",
										imageUrl
									);

								};

								reader.readAsDataURL(file);

							}

						},

						// 상품 정보와 이미지 순서를 포함한 FormData 생성
						fnCreateFormData() {

							let self = this;

							let productDescription =
								$("#productDescription").summernote("code");

							let formData = new FormData();

							formData.append("productId", self.productId);
							formData.append("productName", self.info.productName);
							formData.append("categoryId", self.info.categoryId);
							formData.append("productDescription", productDescription);
							formData.append("price", self.info.price);
							formData.append("stockQuantity", self.info.stockQuantity);
							formData.append("productStatus", self.info.productStatus);

							// 추가 옵션 그룹과 선택 항목 전송
							formData.append(
								"productExtraList",
								JSON.stringify(self.productExtraList)
							);

							// 새 썸네일 전송
							if (self.thumbnailImage) {
								formData.append("thumbnailImage", self.thumbnailImage);
							}

							// 썸네일 삭제 여부
							formData.append("deleteThumbnail", self.deleteThumbnail);

							// 에디터에 남아 있는 이미지 확인
							let html = $("<div>").html(productDescription);

							let imageOrderList = [];
							let newImageList = [];
							let previewUrlList = [];

							let hasInvalidImage = false;

							html.find("img").each(function () {

								let imageSrc = $(this).attr("src");

								if (!imageSrc) {
									hasInvalidImage = true;
									return;
								}

								// 기존 이미지 확인
								let imagePath = self.fnNormalizeImageUrl(imageSrc);

								let oldImage = self.existingDetailImageList.find(function (image) {

									return self.fnNormalizeImageUrl(image.imageUrl) === imagePath;

								});

								if (oldImage) {

									imageOrderList.push({

										type: "EXISTING",
										imageId: oldImage.imageId

									});

									return;

								}

								// 새 이미지 확인
								let newImage = self.productImageList.find(function (image) {

									return image.previewUrl === imageSrc;

								});

								if (newImage) {

									let fileIndex = newImageList.length;

									imageOrderList.push({

										type: "NEW",
										fileIndex: fileIndex

									});

									newImageList.push(newImage.file);
									previewUrlList.push(newImage.previewUrl);

									return;

								}

								hasInvalidImage = true;

							});

							// 이미지 매칭 실패 시 저장 중단
							if (hasInvalidImage) {

								alert("에디터에 등록된 이미지 중 처리할 수 없는 이미지가 있습니다.");
								return null;

							}

							// 이미지 순서 및 유형 정보
							formData.append(
								"imageOrderList",
								JSON.stringify(imageOrderList)
							);

							// 새 상세 이미지 파일
							newImageList.forEach(function (file) {

								formData.append("productImageList", file);

							});

							// 새 이미지 미리보기 URL
							formData.append(
								"previewUrlList",
								JSON.stringify(previewUrlList)
							);

							return formData;

						},

						// 상품 정보와 추가 옵션 검증 후 수정 요청
						fnProductEdit() {

							let self = this;

							if (!self.info.productName || !self.info.productName.trim()) {

								alert("상품명을 입력해 주세요.");
								return;

							}

							if (!self.selectedMainCategoryId) {

								alert("대분류를 선택해 주세요.");
								return;

							}

							if (!self.info.categoryId || Number(self.info.categoryId) <= 0) {

								alert("소분류를 선택해 주세요.");
								return;

							}

							if (self.info.price === "" || Number(self.info.price) < 0
								|| !Number.isFinite(Number(self.info.price))) {

								alert("상품 가격을 확인해 주세요.");
								return;

							}

							if (self.info.stockQuantity === "" || Number(self.info.stockQuantity) < 0
								|| !Number.isInteger(Number(self.info.stockQuantity))) {

								alert("재고 수량을 확인해 주세요.");
								return;

							}

							// 추가 옵션 검증
							if (!self.fnValidateProductExtra()) {
								return;
							}

							let formData = self.fnCreateFormData();

							if (!formData) {
								return;
							}

							$.ajax({

								url: self.contextPath + "/product/edit.dox",
								type: "POST",
								dataType: "json",
								data: formData,

								processData: false,
								contentType: false,

								success(data) {

									if (Number(data.result) > 0) {

										alert("상품이 수정되었습니다.");

										location.href =
											self.contextPath + "/admin/product/list.do";

									} else {

										alert("상품 수정에 실패했습니다.");

									}

								},

								error(xhr) {

									console.log(xhr.responseText);
									alert("상품 수정 중 오류가 발생했습니다.");

								}

							});

						},

						// 이미지 URL을 비교할 수 있도록 경로 정규화
						fnNormalizeImageUrl(url) {

							if (!url) {
								return "";
							}

							try {

								let pathname = new URL(url, window.location.origin).pathname;

								if (this.contextPath && pathname.startsWith(this.contextPath + "/")) {
									pathname = pathname.substring(this.contextPath.length);
								}

								return decodeURIComponent(pathname);

							} catch (e) {

								return url.split("?")[0].split("#")[0];

							}

						},

						// 이전 화면으로 이동
						fnCancel() {

							history.back();

						},

						// 상품 삭제
						fnProductDelete() {

							const self = this;

							if (!confirm("상품을 삭제하시겠습니까?")) {
								return;
							}

							$.ajax({

								url: self.contextPath + "/admin/product/remove.dox",
								type: "POST",

								data: {
									productId: self.productId
								},

								success: function (data) {

									if (data.result === "success") {

										alert(data.msg);

										location.href =
											self.contextPath + "/admin/product/list.do";

									} else {

										alert("상품 삭제 중 오류가 발생했습니다.");

									}

								},

								error: function () {

									alert("상품 삭제 중 오류가 발생했습니다.");

								}

							});

						}

					},

					mounted() {

						let self = this;

						// Summernote 에디터 초기화
						$("#productDescription").summernote({

							height: 400,
							lang: "ko-KR",
							placeholder: "상품 상세 설명을 입력해주세요.",

							toolbar: [

								["style", ["style"]],
								["font", ["bold", "italic", "underline", "clear"]],
								["fontname", ["fontname"]],
								["fontsize", ["fontsize"]],
								["color", ["color"]],
								["para", ["ul", "ol", "paragraph"]],
								["table", ["table"]],
								["insert", ["link", "picture"]],
								["view", ["fullscreen", "codeview"]]

							],

							callbacks: {

								onImageUpload(files) {

									self.fnSummernoteImageUpload(files);

								},

								// 에디터에서 삭제한 신규 이미지 목록 정리
								onMediaDelete(target) {

									let imageUrl = $(target).attr("src");

									self.productImageList =
										self.productImageList.filter(function (image) {

											return image.previewUrl !== imageUrl;

										});

								}

							}

						});

						// 카테고리와 기존 상품 정보 조회
						self.fnGetMainCategoryList();
						self.fnProductInfo();

					},

					beforeUnmount() {

						// 썸네일 미리보기 객체 해제
						if (this.thumbnailPreviewUrl) {
							URL.revokeObjectURL(this.thumbnailPreviewUrl);
						}

					}

				});

				app.mount("#app");

			</script>

	</body>

	</html>