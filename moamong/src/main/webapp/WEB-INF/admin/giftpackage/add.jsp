<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
	<!DOCTYPE html>
	<html lang="ko">

	<head>
		<meta charset="UTF-8">
		<meta name="viewport" content="width=device-width, initial-scale=1.0">
		<title>패키지 등록</title>

		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/adminLayout.css">
		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/giftpackage/add.css?v=2">
		<link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/summernote/0.8.20/summernote-lite.min.css">

		<script src="https://code.jquery.com/jquery-3.7.1.min.js"></script>
		<script src="https://cdnjs.cloudflare.com/ajax/libs/summernote/0.8.20/summernote-lite.min.js"></script>
		<script src="https://cdnjs.cloudflare.com/ajax/libs/summernote/0.8.20/lang/summernote-ko-KR.min.js"></script>
		<script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
	</head>

	<body>

		<%@ include file="/WEB-INF/common/adminHeader.jsp" %>

			<div class="adm-shell">
				<%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

					<main class="adm-main">
						<div id="app" class="admin-package-add">

							<div class="page-title">
								<h2>패키지 등록</h2>
							</div>

							<!-- 기본 정보 -->
							<section class="form-section">
								<h3>기본 정보</h3>

								<div class="form-row">
									<label>패키지명</label>
									<input type="text" v-model="packageInfo.packageName" placeholder="패키지명을 입력하세요.">
								</div>

								<div class="form-row editor-row">
									<label>패키지 설명</label>
									<div id="packageDescriptionEditor"></div>
								</div>

								<div class="form-row">
									<label>패키지 등급</label>
									<select v-model="packageInfo.packageGrade">
										<option value="">등급 선택</option>
										<option value="BASIC">BASIC</option>
										<option value="STANDARD">STANDARD</option>
										<option value="PREMIUM">PREMIUM</option>
										<option value="LUXURY">LUXURY</option>
									</select>
								</div>

								<div class="form-row">
									<label>판매 가격</label>
									<input type="number" min="0" v-model.number="packageInfo.packagePrice">
								</div>

								<div class="form-row">
									<label>판매 상태</label>
									<select v-model="packageInfo.packageStatus">
										<option value="SELLING">판매중</option>
										<option value="SOLD_OUT">품절</option>
										<option value="HIDDEN">숨김</option>
									</select>
								</div>
							</section>

							<!-- 패키지 구성 상품 -->
							<section class="form-section">
								<h3>패키지 구성 상품</h3>

								<!-- 메인 상품 -->
								<div class="extra-box main-product-box">

									<div class="section-header">
										<h4>메인 상품</h4>
										<span>필수 · 1개</span>
									</div>

									<p>고객 상세 화면에서 변경할 수 없는 기본 상품입니다.</p>

									<table class="package-table">
										<thead>
											<tr>
												<th>상품명</th>
												<th>대분류</th>
												<th>소분류</th>
												<th>가격</th>
												<th>수량</th>
												<th>관리</th>
											</tr>
										</thead>

										<tbody>
											<tr v-if="packageItemList[0].productId">
												<td>{{ packageItemList[0].productName }}</td>
												<td>{{ packageItemList[0].mainCategoryName || '-' }}</td>
												<td>{{ packageItemList[0].subCategoryName || '-' }}</td>
												<td>{{ fnFormatPrice(packageItemList[0].productPrice) }}원</td>
												<td>
													<input type="number" min="1"
														v-model.number="packageItemList[0].quantity">
												</td>
												<td>
													<button type="button" class="btn btn-delete"
														@click="fnRemoveItem(0)">삭제</button>
												</td>
											</tr>

											<tr v-else>
												<td colspan="6" class="empty-list">메인 상품을 선택하세요.</td>
											</tr>
										</tbody>
									</table>

									<button type="button" class="btn btn-add" @click="fnOpenProductSearch('MAIN', 0)">
										메인 상품 선택
									</button>
								</div>

								<!-- 구성 상품 전체 -->
								<div class="extra-box sub-product-wrapper">

									<div class="section-header">
										<h4>구성 상품</h4>
										<span>필수 · 3개</span>
									</div>

									<p>각 구성 상품은 고객이 관리자가 허용한 상품으로 변경할 수 있습니다.</p>

									<!-- SUB 상품 3개 -->
									<div v-for="(item, index) in packageItemList.slice(1)" :key="index"
										class="extra-box sub-product-box">

										<h4>SUB {{ index + 1 }}</h4>

										<table class="package-table">
											<thead>
												<tr>
													<th>상품명</th>
													<th>대분류</th>
													<th>소분류</th>
													<th>가격</th>
													<th>수량</th>
													<th>관리</th>
												</tr>
											</thead>

											<tbody>
												<tr v-if="packageItemList[index + 1].productId">
													<td>{{ packageItemList[index + 1].productName }}</td>
													<td>{{ packageItemList[index + 1].mainCategoryName || '-' }}</td>
													<td>{{ packageItemList[index + 1].subCategoryName || '-' }}</td>
													<td>{{ fnFormatPrice(packageItemList[index + 1].productPrice) }}원
													</td>
													<td>
														<input type="number" min="1"
															v-model.number="packageItemList[index + 1].quantity">
													</td>
													<td>
														<button type="button" class="btn btn-delete"
															@click="fnRemoveItem(index + 1)">
															삭제
														</button>
													</td>
												</tr>

												<tr v-else>
													<td colspan="6" class="empty-list">기본 구성 상품을 선택하세요.</td>
												</tr>
											</tbody>
										</table>

										<button type="button" class="btn btn-add"
											@click="fnOpenProductSearch('SUB', index + 1)">
											기본 상품 선택
										</button>

										<!-- 고객 변경 허용 상품 -->
										<div class="section-header">
											<strong>고객 변경 허용 상품</strong>

											<button type="button" class="btn btn-add"
												:disabled="!packageItemList[index + 1].productId"
												@click="fnOpenProductSearch('OPTION', index + 1)">
												변경 가능 상품 추가
											</button>
										</div>

										<table class="package-table">
											<thead>
												<tr>
													<th>상품명</th>
													<th>상품 가격</th>
													<th>추가 금액</th>
													<th>관리</th>
												</tr>
											</thead>

											<tbody>
												<tr v-for="(option, optionIndex) in packageItemList[index + 1].optionList"
													:key="option.productId">

													<td>{{ option.productName }}</td>
													<td>{{ fnFormatPrice(option.productPrice) }}원</td>
													<td>
														<input type="number" min="0"
															v-model.number="option.additionalPrice">
													</td>
													<td>
														<button type="button" class="btn btn-delete"
															@click="fnRemoveOption(index + 1, optionIndex)">
															삭제
														</button>
													</td>
												</tr>

												<tr v-if="packageItemList[index + 1].optionList.length === 0">
													<td colspan="4" class="empty-list">변경 허용 상품이 없습니다.</td>
												</tr>
											</tbody>
										</table>
									</div>
								</div>
							</section>

							<!-- 추천 대상 -->
							<section class="form-section">
								<h3>추천 대상</h3>

								<div class="check-list">
									<label v-for="target in targetOptions" :key="target.value">
										<input type="checkbox" :value="target.value" v-model="packageTargetList">
										{{ target.name }}
									</label>
								</div>
							</section>

							<!-- 선물 목적 -->
							<section class="form-section">
								<h3>선물 목적</h3>

								<div class="check-list">
									<label v-for="purpose in purposeOptions" :key="purpose.value">
										<input type="checkbox" :value="purpose.value" v-model="packagePurposeList">
										{{ purpose.name }}
									</label>
								</div>
							</section>

							<!-- 추가 옵션 -->
							<section class="form-section">
								<div class="section-header">
									<h3>패키지 추가 옵션</h3>
									<button type="button" class="btn btn-add" @click="fnAddExtra">
										옵션 그룹 추가
									</button>
								</div>

								<div class="extra-box" v-for="(extra, index) in packageExtraList" :key="index">

									<div class="form-row">
										<label>옵션 유형</label>
										<select v-model="extra.extraType">
											<option value="">유형 선택</option>
											<option value="MESSAGE_CARD">메시지 카드</option>
											<option value="GIFT_WRAPPING">선물 포장 옵션</option>
											<option value="SHOPPING_BAG">쇼핑백 추가 옵션</option>
										</select>
									</div>

									<div class="form-row">
										<label>옵션 그룹명</label>
										<input type="text" v-model="extra.extraName" placeholder="예: 포장 색상">
									</div>

									<div class="form-row">
										<label>필수 여부</label>
										<select v-model.number="extra.isRequired">
											<option :value="1">필수</option>
											<option :value="0">선택</option>
										</select>
									</div>

									<div class="section-header">
										<strong>선택 항목</strong>
										<button type="button" class="btn btn-add" @click="fnAddExtraOption(extra)">
											항목 추가
										</button>
									</div>

									<div class="option-row" v-for="(option, optionIndex) in extra.optionList"
										:key="optionIndex">

										<input type="text" v-model="option.optionName" placeholder="항목명">
										<input type="number" min="0" v-model.number="option.additionalPrice"
											placeholder="추가 금액">

										<button type="button" class="btn btn-delete"
											@click="fnRemoveExtraOption(extra, optionIndex)">
											삭제
										</button>
									</div>

									<button type="button" class="btn btn-delete" @click="fnRemoveExtra(index)">
										옵션 그룹 삭제
									</button>
								</div>
							</section>

							<!-- 썸네일 -->
							<section class="form-section">
								<h3>패키지 이미지</h3>

								<div class="form-row image-form-row">
									<label>썸네일 이미지</label>

									<div class="image-upload">
										<input ref="thumbnailInput" type="file" accept="image/*"
											@change="fnSelectThumbnail">

										<div v-if="thumbnailFile" class="image-item thumbnail-item">
											<p>{{ thumbnailFile.name }}</p>
											<img :src="thumbnailPreview" alt="대표 이미지 미리보기">

											<button type="button" class="btn btn-delete" @click="fnRemoveThumbnail">
												삭제
											</button>
										</div>

										<p v-else class="thumbnail-empty">선택한 대표 이미지가 없습니다.</p>
									</div>
								</div>
							</section>

							<!-- 버튼 -->
							<div class="form-buttons">
								<button type="button" class="btn btn-cancel" @click="fnMoveList">
									취소
								</button>

								<button type="button" class="btn btn-save" @click="fnAddPackage">
									패키지 등록
								</button>
							</div>

							<!-- 상품 검색 모달 -->
							<div class="modal-background" v-if="showProductModal">
								<div class="product-modal">

									<div class="section-header">
										<h3>
											{{ productSelectMode === 'OPTION'
											? '변경 허용 상품 검색'
											: '패키지 기본 상품 검색' }}
										</h3>

										<button type="button" @click="fnCloseProductSearch">닫기</button>
									</div>

									<div class="search-area">
										<input type="text" v-model="productKeyword" placeholder="상품명을 입력하세요."
											@keyup.enter="fnSearchProduct">

										<button type="button" class="btn btn-search" @click="fnSearchProduct">
											검색
										</button>
									</div>

									<table class="package-table">
										<thead>
											<tr>
												<th>상품 번호</th>
												<th>상품명</th>
												<th>대분류</th>
												<th>소분류</th>
												<th>가격</th>
												<th>선택</th>
											</tr>
										</thead>

										<tbody>
											<tr v-for="product in searchProductList" :key="product.productId">
												<td>{{ product.productId }}</td>
												<td>{{ product.productName }}</td>
												<td>{{ product.mainCategoryName || '-' }}</td>
												<td>{{ product.subCategoryName || '-' }}</td>
												<td>{{ fnFormatPrice(product.price) }}원</td>
												<td>
													<button type="button" class="btn btn-add"
														@click="fnAddProduct(product)">
														선택
													</button>
												</td>
											</tr>

											<tr v-if="searchProductList.length === 0">
												<td colspan="6" class="empty-list">검색 결과가 없습니다.</td>
											</tr>
										</tbody>
									</table>

									<div class="pagination">
										<button type="button" @click="fnChangeProductPage(productPage - 1)"
											:disabled="productPage <= 1">
											이전
										</button>

										<span>{{ productPage }} / {{ productTotalPage }}</span>

										<button type="button" @click="fnChangeProductPage(productPage + 1)"
											:disabled="productPage >= productTotalPage">
											다음
										</button>
									</div>
								</div>
							</div>

						</div>
					</main>
			</div>

			<script>
				const contextPath = "${pageContext.request.contextPath}";
				const {createApp} = Vue;

				// Vue data 초기화에 사용할 상품 객체
				function createPackageItem(role, order) {
					return {
						productId: null,
						productName: "",
						mainCategoryName: "",
						subCategoryName: "",
						productPrice: 0,
						quantity: 1,
						itemRole: role,
						itemOrder: order,
						optionList: []
					};
				}

				createApp({
					data() {
						return {
							packageInfo: {
								packageName: "",
								packageDescription: "",
								packageGrade: "",
								packagePrice: 0,
								packageStatus: "SELLING"
							},

							// MAIN 1개 + SUB 3개
							packageItemList: [
								createPackageItem("MAIN", 1),
								createPackageItem("SUB", 2),
								createPackageItem("SUB", 3),
								createPackageItem("SUB", 4)
							],

							packageTargetList: [],
							packagePurposeList: [],
							packageExtraList: [],

							targetOptions: [
								{value: "FAMILY", name: "가족"},
								{value: "COUPLE", name: "연인"},
								{value: "FRIEND", name: "친구"},
								{value: "COLLEAGUE", name: "동료"},
								{value: "SELF", name: "나에게"}
							],

							purposeOptions: [
								{value: "BIRTHDAY_ANNIVERSARY", name: "생일ㆍ기념일"},
								{value: "THANKS", name: "감사ㆍ답례"},
								{value: "CONGRATULATIONS", name: "축하ㆍ응원"},
								{value: "COMFORT", name: "위로ㆍ격려"},
								{value: "HEART", name: "마음전달"}
							],

							thumbnailFile: null,
							thumbnailPreview: "",
							packageImageList: [],

							showProductModal: false,
							productSelectMode: "",
							productTargetIndex: -1,

							productKeyword: "",
							searchProductList: [],
							productPage: 1,
							productPageSize: 10,
							productTotalCount: 0
						};
					},

					computed: {
						productTotalPage() {
							return Math.max(1, Math.ceil(
								this.productTotalCount / this.productPageSize
							));
						}
					},

					mounted() {
						this.fnInitEditor();
					},

					methods: {

						fnInitEditor() {
							$("#packageDescriptionEditor").summernote({
								height: 400,
								lang: "ko-KR",
								placeholder: "패키지 설명을 입력하세요.",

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
									onImageUpload: (files) => {
										Array.from(files).forEach(file => {
											this.fnUploadEditorImage(file);
										});
									},

									onMediaDelete: (target) => {
										const imageUrl = $(target).attr("src");

										this.packageImageList =
											this.packageImageList.filter(
												image => image.previewUrl !== imageUrl
											);
									}
								}
							});
						},

						fnUploadEditorImage(file) {
							if (!file.type.startsWith("image/")) {
								alert("이미지 파일만 첨부할 수 있습니다.");
								return;
							}

							if (file.size > 5 * 1024 * 1024) {
								alert("이미지는 5MB 이하만 첨부할 수 있습니다.");
								return;
							}

							const reader = new FileReader();

							reader.onload = (event) => {
								const imageUrl = event.target.result;

								this.packageImageList.push({
									file: file,
									previewUrl: imageUrl
								});

								$("#packageDescriptionEditor").summernote(
									"insertImage", imageUrl
								);
							};

							reader.readAsDataURL(file);
						},

						fnFormatPrice(price) {
							return Number(price || 0).toLocaleString();
						},

						fnOpenProductSearch(mode, index) {
							this.productSelectMode = mode;
							this.productTargetIndex = index;

							this.showProductModal = true;
							this.productPage = 1;
							this.productKeyword = "";

							this.fnSearchProduct();
						},

						fnCloseProductSearch() {
							this.showProductModal = false;
						},

						// 패키지 구성 상품 전용 조회
						fnSearchProduct() {
							$.ajax({
								url: contextPath + "/admin/product/package-option/list.dox",
								type: "POST",
								data: {
									page: this.productPage,
									pageSize: this.productPageSize,
									searchType: "productName",
									keyword: this.productKeyword
								},

								success: (res) => {
									this.searchProductList = res.productList || [];
									this.productTotalCount = Number(res.totalCount || 0);
								},

								error: () => {
									alert("상품 목록을 불러오지 못했습니다.");
								}
							});
						},

						fnChangeProductPage(page) {
							if (page < 1 || page > this.productTotalPage) return;

							this.productPage = page;
							this.fnSearchProduct();
						},

						fnAddProduct(product) {

							// MAIN 또는 SUB 기본 상품 지정
							if (this.productSelectMode === "MAIN" ||
								this.productSelectMode === "SUB") {

								const duplicate = this.packageItemList.some(
									(item, index) =>
										index !== this.productTargetIndex &&
										String(item.productId) === String(product.productId)
								);

								if (duplicate) {
									alert("이미 기본 구성 상품으로 지정된 상품입니다.");
									return;
								}

								const item = this.packageItemList[this.productTargetIndex];

								item.productId = product.productId;
								item.productName = product.productName;
								item.mainCategoryName = product.mainCategoryName || "";
								item.subCategoryName = product.subCategoryName || "";
								item.productPrice = product.price;
								item.quantity = 1;
								item.optionList = [];

								this.fnCloseProductSearch();
								return;
							}

							// SUB 변경 허용 상품 지정
							if (this.productSelectMode === "OPTION") {

								const item = this.packageItemList[this.productTargetIndex];

								if (String(item.productId) === String(product.productId)) {
									alert("기본 상품은 변경 허용 상품에 추가할 수 없습니다.");
									return;
								}

								const exists = item.optionList.some(
									option =>
										String(option.productId) === String(product.productId)
								);

								if (exists) {
									alert("이미 추가된 상품입니다.");
									return;
								}

								item.optionList.push({
									productId: product.productId,
									productName: product.productName,
									productPrice: product.price,
									additionalPrice: 0
								});

								this.fnCloseProductSearch();
							}
						},

						fnRemoveItem(index) {
							if (!confirm("선택한 상품을 삭제하시겠습니까?")) return;

							const role = index === 0 ? "MAIN" : "SUB";
							const order = index + 1;

							this.packageItemList[index] =
								createPackageItem(role, order);
						},

						fnRemoveOption(index, optionIndex) {
							this.packageItemList[index].optionList.splice(optionIndex, 1);
						},

						fnAddExtra() {
							this.packageExtraList.push({
								extraType: "",
								extraName: "",
								isRequired: 1,
								optionList: []
							});
						},

						fnRemoveExtra(index) {
							this.packageExtraList.splice(index, 1);
						},

						fnAddExtraOption(extra) {
							extra.optionList.push({
								optionName: "",
								additionalPrice: 0
							});
						},

						fnRemoveExtraOption(extra, index) {
							extra.optionList.splice(index, 1);
						},

						fnSelectThumbnail(event) {
							const file = event.target.files[0];

							if (!file) return;

							if (!file.type.startsWith("image/")) {
								alert("이미지 파일만 선택할 수 있습니다.");
								event.target.value = "";
								return;
							}

							if (file.size > 5 * 1024 * 1024) {
								alert("썸네일 이미지는 5MB 이하만 선택할 수 있습니다.");
								event.target.value = "";
								return;
							}

							if (this.thumbnailPreview) {
								URL.revokeObjectURL(this.thumbnailPreview);
							}

							this.thumbnailFile = file;
							this.thumbnailPreview = URL.createObjectURL(file);
						},

						fnRemoveThumbnail() {
							if (this.thumbnailPreview) {
								URL.revokeObjectURL(this.thumbnailPreview);
							}

							this.thumbnailFile = null;
							this.thumbnailPreview = "";
							this.$refs.thumbnailInput.value = "";
						},

						fnMoveList() {
							location.href = contextPath + "/admin/package/list.do";
						},

						fnAddPackage() {

							if (!this.packageInfo.packageName.trim()) {
								alert("패키지명을 입력하세요.");
								return;
							}

							if (!this.packageInfo.packageGrade) {
								alert("패키지 등급을 선택하세요.");
								return;
							}

							if (!Number.isInteger(this.packageInfo.packagePrice) ||
								this.packageInfo.packagePrice < 0) {
								alert("판매 가격을 확인하세요.");
								return;
							}

							if (!this.packageItemList[0].productId) {
								alert("메인 상품을 선택하세요.");
								return;
							}

							for (let i = 1; i <= 3; i++) {
								if (!this.packageItemList[i].productId) {
									alert("SUB 상품 3개를 모두 선택하세요.");
									return;
								}
							}

							for (const item of this.packageItemList) {
								if (!Number.isInteger(item.quantity) || item.quantity < 1) {
									alert("구성 상품의 수량을 확인하세요.");
									return;
								}

								if (item.optionList.some(option =>
									!Number.isInteger(option.additionalPrice) ||
									option.additionalPrice < 0
								)) {
									alert("변경 허용 상품의 추가 금액을 확인하세요.");
									return;
								}
							}

							for (const extra of this.packageExtraList) {
								if (!extra.extraType || !extra.extraName.trim()) {
									alert("추가 옵션 그룹을 확인하세요.");
									return;
								}

								if (extra.optionList.length === 0) {
									alert("추가 옵션의 선택 항목을 등록하세요.");
									return;
								}

								if (extra.optionList.some(option =>
									!option.optionName.trim() ||
									!Number.isInteger(option.additionalPrice) ||
									option.additionalPrice < 0
								)) {
									alert("추가 옵션 항목을 확인하세요.");
									return;
								}
							}

							const formData = new FormData();

							const descriptionHtml =
								$("#packageDescriptionEditor").summernote("code");

							formData.append("packageName", this.packageInfo.packageName);
							formData.append("packageDescription", descriptionHtml);
							formData.append("packageGrade", this.packageInfo.packageGrade);
							formData.append("packagePrice", this.packageInfo.packagePrice);
							formData.append("packageStatus", this.packageInfo.packageStatus);

							// MAIN 1개 + SUB 3개
							formData.append(
								"packageItemList",
								JSON.stringify(this.packageItemList)
							);

							formData.append(
								"packageTargetList",
								JSON.stringify(this.packageTargetList)
							);

							formData.append(
								"packagePurposeList",
								JSON.stringify(this.packagePurposeList)
							);

							formData.append(
								"packageExtraList",
								JSON.stringify(this.packageExtraList)
							);

							// 썸네일
							if (this.thumbnailFile) {
								formData.append("thumbnailImage", this.thumbnailFile);
							}

							// 에디터 이미지
							const imageSrcList = $("<div>")
								.html(descriptionHtml)
								.find("img")
								.map(function () {
									return $(this).attr("src");
								})
								.get();

							const usedImageList = this.packageImageList.filter(
								image => imageSrcList.includes(image.previewUrl)
							);

							usedImageList.forEach(image => {
								formData.append("packageImageList", image.file);
							});

							formData.append(
								"previewUrlList",
								JSON.stringify(
									usedImageList.map(image => image.previewUrl)
								)
							);

							$.ajax({
								url: contextPath + "/admin/package/add.dox",
								type: "POST",
								data: formData,
								processData: false,
								contentType: false,

								success: (res) => {
									if (res.result > 0 || res.result === "success") {
										alert("패키지가 등록되었습니다.");
										this.fnMoveList();
									} else {
										alert(res.msg || "패키지 등록에 실패했습니다.");
									}
								},

								error: () => {
									alert("패키지 등록 중 오류가 발생했습니다.");
								}
							});
						}
					},

					beforeUnmount() {
						if (this.thumbnailPreview) {
							URL.revokeObjectURL(this.thumbnailPreview);
						}

						$("#packageDescriptionEditor").summernote("destroy");
					}

				}).mount("#app");
			</script>

	</body>

	</html>