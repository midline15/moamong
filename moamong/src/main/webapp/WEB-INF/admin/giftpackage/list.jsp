<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

	<!DOCTYPE html>
	<html lang="ko">

	<head>
		<meta charset="UTF-8">
		<meta name="viewport" content="width=device-width, initial-scale=1.0">
		<title>상품(패키지) 관리</title>

		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/adminLayout.css">
		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/giftpackage/list.css">

		<script src="https://code.jquery.com/jquery-3.7.1.min.js"></script>
		<script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
	</head>

	<body>

		<%@ include file="/WEB-INF/common/adminHeader.jsp" %>

			<div class="adm-shell">

				<%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

					<main class="adm-main">

						<div id="app" class="admin-package">

							<div class="page-title">
								<h2>상품(패키지) 관리</h2>
							</div>

							<!-- 검색 영역 -->
							<div class="search-area">

								<select v-model="searchStatus">
									<option value="">전체 상태</option>
									<option value="SELLING">판매중</option>
									<option value="SOLD_OUT">품절</option>
									<option value="HIDDEN">숨김</option>
								</select>

								<select v-model="searchType">
									<option value="all">전체</option>
									<option value="packageName">패키지명</option>
									<option value="packageId">패키지 번호</option>
								</select>

								<input type="text" v-model="keyword" placeholder="검색어를 입력하세요." @keyup.enter="fnSearch">

								<button type="button" class="btn btn-search" @click="fnSearch">
									검색
								</button>

								<button type="button" class="btn btn-reset" @click="fnReset">
									초기화
								</button>

							</div>

							<!-- 목록 헤더 -->
							<div class="list-header">

								<span>총 {{ totalCount }}건</span>

								<button type="button" class="btn btn-add" @click="fnMoveAdd">
									패키지 등록
								</button>

							</div>

							<!-- 패키지 목록 -->
							<table class="package-table">

								<thead>
									<tr>
										<th>번호</th>
										<th>이미지</th>
										<th>패키지명</th>
										<th>등급</th>
										<th>가격</th>
										<th>판매량</th>
										<th>상태</th>
										<th>등록일</th>
										<th>관리</th>
									</tr>
								</thead>

								<tbody>

									<tr v-for="item in packageList" :key="item.packageId">

										<td>{{ item.packageId }}</td>

										<td>
											<img v-if="item.thumbnailUrl" :src="item.thumbnailUrl" class="thumbnail"
												alt="패키지 이미지">

											<div v-else class="no-image">
												이미지 없음
											</div>
										</td>

										<td class="package-name">
											{{ item.packageName }}
										</td>

										<td>{{ item.packageGrade }}</td>

										<td>
											{{ fnFormatNumber(item.packagePrice) }}원
										</td>

										<td>
											{{ fnFormatNumber(item.totalSales) }}개
										</td>

										<td>
											<span class="status" :class="fnStatusClass(item.packageStatus)">
												{{ fnStatusName(item.packageStatus) }}
											</span>
										</td>

										<td>{{ item.createdAt }}</td>

										<td>
											<button type="button" class="btn btn-edit"
												@click="fnMoveEdit(item.packageId)">
												수정
											</button>
										</td>

									</tr>

									<tr v-if="packageList.length === 0">
										<td colspan="9" class="empty-list">
											조회된 패키지가 없습니다.
										</td>
									</tr>

								</tbody>

							</table>

							<!-- 페이지네이션 -->
							<div class="pagination" v-if="totalPage > 0">

								<button type="button" :disabled="currentPage === 1"
									@click="fnMovePage(currentPage - 1)">
									이전
								</button>

								<button type="button" v-for="page in pageList" :key="page"
									:class="{ active: currentPage === page }" @click="fnMovePage(page)">
									{{ page }}
								</button>

								<button type="button" :disabled="currentPage === totalPage"
									@click="fnMovePage(currentPage + 1)">
									다음
								</button>

							</div>

						</div>

					</main>

			</div>

			<script>

				const contextPath = "${pageContext.request.contextPath}";

				const app = Vue.createApp({

					data() {
						return {

							packageList: [],

							searchStatus: "",
							searchType: "all",
							keyword: "",

							currentPage: 1,
							pageSize: 10,

							totalCount: 0,
							totalPage: 0

						};
					},

					computed: {

						pageList() {

							const pages = [];

							const start = Math.floor((this.currentPage - 1) / 5) * 5 + 1;
							const end = Math.min(start + 4, this.totalPage);

							for (let i = start; i <= end; i++) {
								pages.push(i);
							}

							return pages;
						}

					},

					methods: {

						// 패키지 목록 조회
						fnGetList() {

							const self = this;

							$.ajax({

								url: contextPath + "/admin/package/list.dox",
								type: "POST",
								dataType: "json",

								data: {

									packageStatus: self.searchStatus,
									searchType: self.searchType,
									keyword: self.keyword.trim(),

									page: self.currentPage,
									pageSize: self.pageSize

								},

								success(res) {

									self.packageList = res.packageList || [];
									self.totalCount = Number(res.totalCount || 0);

									self.totalPage = Math.ceil(
										self.totalCount / self.pageSize
									);

									// 검색 결과가 줄어 현재 페이지가 범위를 벗어난 경우
									if (self.totalPage > 0 && self.currentPage > self.totalPage) {
										self.currentPage = self.totalPage;
										self.fnGetList();
									}

								},

								error(err) {
									console.error("패키지 목록 조회 실패", err);
									alert("패키지 목록을 불러오지 못했습니다.");
								}

							});

						},

						// 검색
						fnSearch() {

							this.currentPage = 1;
							this.fnGetList();

						},

						// 검색 초기화
						fnReset() {

							this.searchStatus = "";
							this.searchType = "all";
							this.keyword = "";

							this.currentPage = 1;

							this.fnGetList();

						},

						// 페이지 이동
						fnMovePage(page) {

							if (page < 1 || page > this.totalPage) {
								return;
							}

							this.currentPage = page;
							this.fnGetList();

						},

						// 패키지 등록 페이지
						fnMoveAdd() {

							location.href = contextPath + "/admin/package/add.do";

						},

						// 패키지 수정 페이지
						fnMoveEdit(packageId) {

							location.href =
								contextPath + "/admin/package/edit.do?packageId=" + packageId;

						},

						// 숫자 형식
						fnFormatNumber(value) {

							return Number(value || 0).toLocaleString();

						},

						// 패키지 상태명
						fnStatusName(status) {

							const names = {

								SELLING: "판매중",
								SOLD_OUT: "품절",
								HIDDEN: "숨김",
								DELETE: "삭제"

							};

							return names[status] || status;

						},

						// 패키지 상태 CSS
						fnStatusClass(status) {

							const classes = {

								SELLING: "status-selling",
								SOLD_OUT: "status-soldout",
								HIDDEN: "status-hidden",
								DELETE: "status-delete"

							};

							return classes[status] || "";

						}

					},

					mounted() {

						this.fnGetList();

					}

				});

				app.mount("#app");

			</script>

	</body>

	</html>