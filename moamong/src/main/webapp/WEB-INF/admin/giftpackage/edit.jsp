<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
	<!DOCTYPE html>
	<html lang="ko">

	<head>
		<meta charset="UTF-8">
		<meta name="viewport" content="width=device-width, initial-scale=1.0">
		<title>패키지 수정</title>

		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/adminLayout.css">
		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/giftpackage/add.css">

		<script src="https://code.jquery.com/jquery-3.7.1.min.js"></script>
		<script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
	</head>

	<body>
		<%@ include file="/WEB-INF/common/adminHeader.jsp" %>

			<div class="adm-shell">
				<%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

					<main class="adm-main">
						<div id="app" class="admin-package-add">

							<div class="page-title">
								<h2>패키지 수정</h2>
							</div>

							<!-- 기본 정보 -->
							<section class="form-section">
								<h3>기본 정보</h3>

								<div class="form-row">
									<label>패키지명</label>
									<input type="text" v-model="packageInfo.packageName" placeholder="패키지명을 입력하세요.">
								</div>

								<div class="form-row">
									<label>패키지 설명</label>
									<textarea v-model="packageInfo.packageDescription"
										placeholder="패키지 설명을 입력하세요."></textarea>
								</div>

								<div class="form-row">
									<label>패키지 등급</label>
									<select v-model="packageInfo.packageGrade">
										<option value="">등급 선택</option>
										<option value="BASIC">BASIC</option>
										<option value="STANDARD">STANDARD</option>
										<option value="PREMIUM">PREMIUM</option>
									</select>
								</div>

								<div class="form-row">
									<label>판매 가격</label>
									<input type="number" min="0" v-model.number="packageInfo.packagePrice"
										placeholder="판매 가격을 입력하세요.">
								</div>

								<div class="form-row">
									<label>판매 상태</label>
									<select v-model="packageInfo.packageStatus">
										<option value="SELLING">판매중</option>
										<option value="STOP">판매중지</option>
									</select>
								</div>
							</section>

							<!-- 구성 상품 -->
							<section class="form-section">
								<div class="section-header">
									<h3>패키지 구성 상품</h3>
									<button type="button" class="btn btn-add" @click="fnOpenProductSearch">
										단품 상품 추가
									</button>
								</div>

								<table class="package-table">
									<thead>
										<tr>
											<th>순서</th>
											<th>상품명</th>
											<th>상품 가격</th>
											<th>구성 수량</th>
											<th>관리</th>
										</tr>
									</thead>

									<tbody>
										<tr v-for="(item, index) in packageItemList"
											:key="item.packageItemId || item.productId">
											<td>
												<button type="button" @click="fnMoveItem(index, -1)"
													:disabled="index === 0">▲</button>
												<button type="button" @click="fnMoveItem(index, 1)"
													:disabled="index === packageItemList.length - 1">▼</button>
											</td>

											<td>{{ item.productName }}</td>
											<td>{{ fnFormatPrice(item.productPrice) }}원</td>

											<td>
												<input type="number" min="1" v-model.number="item.quantity">
											</td>

											<td>
												<button type="button" class="btn btn-delete"
													@click="fnRemoveItem(index)">삭제</button>
											</td>
										</tr>

										<tr v-if="packageItemList.length === 0">
											<td colspan="5" class="empty-list">구성 상품을 추가하세요.</td>
										</tr>
									</tbody>
								</table>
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
										<input type="text" v-model="extra.extraType" placeholder="옵션 유형">
									</div>

									<div class="form-row">
										<label>옵션 그룹명</label>
										<input type="text" v-model="extra.extraName" placeholder="예: 포장 방식">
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
											@click="fnRemoveExtraOption(extra, optionIndex)">삭제</button>
									</div>

									<button type="button" class="btn btn-delete" @click="fnRemoveExtra(index)">옵션 그룹
										삭제</button>
								</div>
							</section>

							<!-- 이미지 -->
							<section class="form-section">
								<h3>패키지 이미지</h3>

								<div class="form-row">
									<label>대표 이미지</label>
									<input type="file" accept="image/*" @change="fnSelectThumbnail">

									<div v-if="thumbnailPreview" class="image-preview">
										<img :src="thumbnailPreview" alt="대표 이미지 미리보기">
										<button type="button" class="btn btn-delete" @click="fnRemoveThumbnail">
											이미지 제거
										</button>
									</div>
								</div>

								<div class="form-row">
									<label>상세 이미지</label>
									<input type="file" accept="image/*" multiple @change="fnSelectImages">

									<div class="image-list">
										<div class="image-item" v-for="(image, index) in packageImageList" :key="index">
											<img :src="image.preview" alt="상세 이미지 미리보기">

											<div>
												<button type="button" @click="fnMoveImage(index, -1)"
													:disabled="index === 0">▲</button>

												<button type="button" @click="fnMoveImage(index, 1)"
													:disabled="index === packageImageList.length - 1">▼</button>

												<button type="button" class="btn btn-delete"
													@click="fnRemoveImage(index)">삭제</button>
											</div>
										</div>
									</div>
								</div>
							</section>

							<!-- 버튼 -->
							<div class="form-buttons">
								<div class="form-remove">
									<button type="button" class="btn-cancel" @click="fnDeletePackage">
										삭제
									</button>
								</div>

								<div class="form-actions">
									<button type="button" class="btn-cancel" @click="fnMoveList">
										취소
									</button>

									<button type="button" class="btn-submit" @click="fnEditPackage">
										수정
									</button>
								</div>
							</div>
							<!-- 단품 검색 -->
							<div class="modal-background" v-if="showProductModal">
								<div class="product-modal">
									<div class="section-header">
										<h3>단품 상품 검색</h3>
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
												<th>가격</th>
												<th>선택</th>
											</tr>
										</thead>

										<tbody>
											<tr v-for="product in searchProductList" :key="product.productId">
												<td>{{ product.productId }}</td>
												<td>{{ product.productName }}</td>
												<td>{{ fnFormatPrice(product.price) }}원</td>
												<td>
													<button type="button" class="btn btn-add"
														@click="fnAddProduct(product)">추가</button>
												</td>
											</tr>

											<tr v-if="searchProductList.length === 0">
												<td colspan="4" class="empty-list">검색 결과가 없습니다.</td>
											</tr>
										</tbody>
									</table>

									<div class="pagination">
										<button type="button" @click="fnChangeProductPage(productPage - 1)"
											:disabled="productPage <= 1">이전</button>

										<span>{{ productPage }} / {{ productTotalPage }}</span>

										<button type="button" @click="fnChangeProductPage(productPage + 1)"
											:disabled="productPage >= productTotalPage">다음</button>
									</div>
								</div>
							</div>

						</div>
					</main>
			</div>

			<script>
				const contextPath = "${pageContext.request.contextPath}";
				const packageId = "${param.packageId}";
				const {createApp} = Vue;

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

							packageItemList: [],
							packageTargetList: [],
							packagePurposeList: [],
							packageExtraList: [],

							targetOptions: [
								{value: "ALL", name: "전체"},
								{value: "MAN", name: "남성"},
								{value: "WOMAN", name: "여성"},
								{value: "CHILD", name: "어린이"}
							],

							purposeOptions: [
								{value: "BIRTHDAY", name: "생일"},
								{value: "ANNIVERSARY", name: "기념일"},
								{value: "THANKS", name: "감사"},
								{value: "ETC", name: "기타"}
							],

							thumbnailFile: null,
							thumbnailPreview: "",
							thumbnailRemoved: false,

							packageImageList: [],

							showProductModal: false,
							productKeyword: "",
							searchProductList: [],
							productPage: 1,
							productPageSize: 10,
							productTotalCount: 0
						};
					},

					computed: {
						productTotalPage() {
							return Math.max(1, Math.ceil(this.productTotalCount / this.productPageSize));
						}
					},

					mounted() {
						if (!packageId) {
							alert("패키지 번호가 없습니다.");
							this.fnMoveList();
							return;
						}

						this.fnGetPackageInfo();
					},

					methods: {
						fnFormatPrice(price) {
							return Number(price || 0).toLocaleString();
						},

						// 기존 패키지 정보 조회
						fnGetPackageInfo() {
							$.ajax({
								url: contextPath + "/admin/package/view.dox",
								type: "POST",
								data: {packageId: packageId},

								success: (res) => {
									if (!res.info) {
										alert("패키지 정보를 찾을 수 없습니다.");
										this.fnMoveList();
										return;
									}

									this.packageInfo = {
										packageName: res.info.packageName || "",
										packageDescription: res.info.packageDescription || "",
										packageGrade: res.info.packageGrade || "",
										packagePrice: Number(res.info.packagePrice || 0),
										packageStatus: res.info.packageStatus || "SELLING"
									};

									this.packageItemList = (res.packageItemList || []).map(item => ({
										...item,
										quantity: Number(item.quantity || 1),
										itemRole: item.itemRole || "MAIN"
									}));

									this.packageTargetList = (res.packageTargetList || []).map(item =>
										typeof item === "object" ? item.targetType : item
									);

									this.packagePurposeList = (res.packagePurposeList || []).map(item =>
										typeof item === "object" ? item.purposeType : item
									);

									const extraList = res.packageExtraList || [];
									const optionList = res.packageExtraOptionList || [];

									this.packageExtraList = extraList.map(extra => ({
										...extra,
										isRequired: Number(extra.isRequired),
										optionList: optionList
											.filter(option =>
												String(option.packageExtraId) === String(extra.packageExtraId)
											)
											.map(option => ({...option}))
									}));

									const imageList = res.packageImageList || [];

									const thumbnail = imageList.find(image => image.imageType === "THUMBNAIL");
									this.thumbnailPreview = thumbnail ? thumbnail.imageUrl : "";
									this.thumbnailRemoved = false;

									this.packageImageList = imageList
										.filter(image => image.imageType === "DETAIL")
										.sort((a, b) => Number(a.displayOrder) - Number(b.displayOrder))
										.map(image => ({
											...image,
											preview: image.imageUrl,
											file: null,
											isExisting: true
										}));
								},

								error: () => {
									alert("패키지 정보를 불러오지 못했습니다.");
								}
							});
						},

						fnOpenProductSearch() {
							this.showProductModal = true;
							this.productPage = 1;
							this.fnSearchProduct();
						},

						fnCloseProductSearch() {
							this.showProductModal = false;
						},

						fnSearchProduct() {
							$.ajax({
								url: contextPath + "/admin/product/list.dox",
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
							const exists = this.packageItemList.some(
								item => String(item.productId) === String(product.productId)
							);

							if (exists) {
								alert("이미 추가된 상품입니다.");
								return;
							}

							this.packageItemList.push({
								productId: product.productId,
								productName: product.productName,
								productPrice: product.price,
								quantity: 1,
								itemRole: "MAIN",
								itemOrder: this.packageItemList.length + 1
							});
						},

						fnRemoveItem(index) {
							this.packageItemList.splice(index, 1);
							this.fnUpdateItemOrder();
						},

						fnMoveItem(index, direction) {
							const target = index + direction;

							if (target < 0 || target >= this.packageItemList.length) return;

							const temp = this.packageItemList[index];
							this.packageItemList[index] = this.packageItemList[target];
							this.packageItemList[target] = temp;

							this.fnUpdateItemOrder();
						},

						fnUpdateItemOrder() {
							this.packageItemList.forEach((item, index) => {
								item.itemOrder = index + 1;
							});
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

							this.thumbnailFile = file;
							this.thumbnailPreview = URL.createObjectURL(file);
							this.thumbnailRemoved = false;
							event.target.value = "";
						},

						fnRemoveThumbnail() {
							this.thumbnailFile = null;
							this.thumbnailPreview = "";
							this.thumbnailRemoved = true;
						},

						fnSelectImages(event) {
							const files = Array.from(event.target.files);

							files.forEach(file => {
								this.packageImageList.push({
									file: file,
									preview: URL.createObjectURL(file),
									isExisting: false
								});
							});

							event.target.value = "";
						},

						fnRemoveImage(index) {
							this.packageImageList.splice(index, 1);
						},

						fnMoveImage(index, direction) {
							const target = index + direction;

							if (target < 0 || target >= this.packageImageList.length) return;

							const temp = this.packageImageList[index];
							this.packageImageList[index] = this.packageImageList[target];
							this.packageImageList[target] = temp;
						},

						fnMoveList() {
							location.href = contextPath + "/admin/package/list.do";
						},

						// 패키지 수정
						fnEditPackage() {
							if (!this.packageInfo.packageName.trim()) {
								alert("패키지명을 입력하세요.");
								return;
							}

							if (!this.packageInfo.packageGrade) {
								alert("패키지 등급을 선택하세요.");
								return;
							}

							if (!Number.isInteger(Number(this.packageInfo.packagePrice))
								|| this.packageInfo.packagePrice < 0) {
								alert("판매 가격을 확인하세요.");
								return;
							}

							if (this.packageItemList.length === 0) {
								alert("패키지 구성 상품을 추가하세요.");
								return;
							}

							if (this.packageItemList.some(item =>
								!Number.isInteger(Number(item.quantity)) || item.quantity < 1
							)) {
								alert("구성 상품의 수량을 확인하세요.");
								return;
							}

							const formData = new FormData();

							formData.append("packageId", packageId);
							formData.append("packageName", this.packageInfo.packageName);
							formData.append("packageDescription", this.packageInfo.packageDescription);
							formData.append("packageGrade", this.packageInfo.packageGrade);
							formData.append("packagePrice", this.packageInfo.packagePrice);
							formData.append("packageStatus", this.packageInfo.packageStatus);

							formData.append("packageItemList", JSON.stringify(this.packageItemList));
							formData.append("packageTargetList", JSON.stringify(this.packageTargetList));
							formData.append("packagePurposeList", JSON.stringify(this.packagePurposeList));
							formData.append("packageExtraList", JSON.stringify(this.packageExtraList));

							if (this.thumbnailFile) {
								formData.append("thumbnailImage", this.thumbnailFile);
							}

							formData.append("thumbnailRemoved", String(this.thumbnailRemoved));

							const newFiles = [];

							// 화면 순서를 유지하기 위한 이미지 순서 정보
							const imageOrderList = this.packageImageList.map(image => {
								if (image.isExisting) {
									return {
										type: "EXISTING",
										imageId: image.imageId
									};
								}

								const fileIndex = newFiles.push(image.file) - 1;

								return {
									type: "NEW",
									fileIndex: fileIndex
								};
							});

							formData.append("packageImageOrderList", JSON.stringify(imageOrderList));

							this.packageImageList
								.filter(image => image.isExisting)
								.forEach(image => {
									// 기존 이미지 ID는 순서 정보에서 전달
								});

							newFiles.forEach(file => {
								formData.append("packageImageList", file);
							});

							$.ajax({
								url: contextPath + "/admin/package/edit.dox",
								type: "POST",
								data: formData,
								processData: false,
								contentType: false,

								success: (res) => {
									if (res.result === "success") {
										alert("패키지가 수정되었습니다.");
										this.fnMoveList();
									} else {
										alert(res.msg || "패키지 수정에 실패했습니다.");
									}
								},

								error: () => {
									alert("패키지 수정 중 오류가 발생했습니다.");
								}
							});
						},

						// 패키지 삭제
						fnDeletePackage() {
							if (!confirm("정말 삭제하시겠습니까?")) return;

							$.ajax({
								url: contextPath + "/admin/package/remove.dox",
								type: "POST",
								data: {packageId: packageId},

								success: (res) => {
									if (res.result === "success") {
										alert("패키지가 삭제되었습니다.");
										this.fnMoveList();
									} else {
										alert(res.msg || "패키지 삭제에 실패했습니다.");
									}
								},

								error: () => {
									alert("패키지 삭제 중 오류가 발생했습니다.");
								}
							});
						}
					}
				}).mount("#app");
			</script>

	</body>

	</html>