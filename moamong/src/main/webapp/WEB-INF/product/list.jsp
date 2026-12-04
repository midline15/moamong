<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">

        <title>모아몽</title>

        <!-- jQuery -->
        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>

        <!-- Vue -->
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>

        <script src="/js/page-change.js"></script>

        <!-- 공통 CSS -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/product/list.css">

    </head>

    <body>

        <!-- 공통 헤더 -->
        <%@ include file="/WEB-INF/common/header.jsp" %>

            <div id="app">

                <div class="page-banner">
                    <img src="${pageContext.request.contextPath}/assets/banner/productBanner.png" alt="모아몽 단품">
                </div>

                <h2 class="sr-only">단품</h2>

                <!-- 대분류 메뉴 -->
                <div class="main-category">

                    <!-- 전체보기 -->
                    <button :class="{ active: categoryId === 'ALL' }" @click="fnAllView">
                        전체보기
                    </button>

                    <!-- 대분류 목록 -->
                    <button v-for="category in mainCategoryList" :key="category.categoryId"
                        :class="{ active: categoryId == category.categoryId }"
                        @click="fnSelectCategory(category.categoryId)">

                        {{ category.categoryName }}

                    </button>

                </div>

                <!-- 대분류 선택 시: 소분류별 상품 영역 -->
                <div class="sub-category-list" v-if="categoryId !== 'ALL'">

                    <div class="sub-category" v-for="subCategory in subCategoryList" :key="subCategory.categoryId">

                        <div class="sub-category-header">

                            <h3>{{ subCategory.categoryName }}</h3>

                            <button class="more-button" @click="fnSubCategoryList(subCategory.categoryId)">

                                더 보기

                            </button>

                        </div>

                        <div class="product-list">

                            <div class="product-item"
                                v-for="product in productList.filter(item => item.categoryId == subCategory.categoryId)"
                                :key="product.productId" @click="fnProductView(product.productId)">

                                <!-- 상품 썸네일 -->
                                <div class="product-thumbnail"
                                    :class="{ 'sold-out': product.productStatus === 'SOLD_OUT' }">

                                    <img class="product-thumbnail-image"
                                        :src="product.thumbnailUrl || '${pageContext.request.contextPath}/resources/upload/common/no-image.png'"
                                        :alt="product.productName">

                                    <!-- 품절 이미지 -->
                                    <img v-if="product.productStatus === 'SOLD_OUT'" class="sold-out-image"
                                        src="${pageContext.request.contextPath}/resources/upload/common/soldout.png"
                                        alt="품절">

                                </div>

                                <div class="product-info">
                                    <p>{{ product.productName }}</p>
                                </div>

                            </div>

                        </div>

                    </div>

                </div>

                <!-- 전체보기 선택 시: 전체 상품 목록 -->
                <div class="sub-category-list" v-else>

                    <div class="sub-category">

                        <div class="sub-category-header">
                            <h3>전체</h3>
                        </div>

                        <div class="product-list all-list">

                            <div class="product-item" v-for="product in allProductList" :key="product.productId"
                                @click="fnProductView(product.productId)">

                                <!-- 상품 썸네일 -->
                                <div class="product-thumbnail"
                                    :class="{ 'sold-out': product.productStatus === 'SOLD_OUT' }">

                                    <img class="product-thumbnail-image"
                                        :src="product.thumbnailUrl || '${pageContext.request.contextPath}/resources/upload/common/no-image.png'"
                                        :alt="product.productName">

                                    <!-- 품절 이미지 -->
                                    <img v-if="product.productStatus === 'SOLD_OUT'" class="sold-out-image"
                                        src="${pageContext.request.contextPath}/resources/upload/common/soldout.png"
                                        alt="품절">

                                </div>

                                <div class="product-info">
                                    <p>{{ product.productName }}</p>
                                </div>

                            </div>

                        </div>

                        <!-- 전체보기 페이지네이션 -->
                        <div class="pagination" v-if="allMaxPage > 0">

                            <button @click="fnAllPage(1)" :disabled="allPage === 1">
                                «
                            </button>

                            <button @click="fnAllPage(allPage - 1)" :disabled="allPage === 1">
                                ‹
                            </button>

                            <button v-for="n in allMaxPage" :key="n" :class="{ active: allPage === n }"
                                @click="fnAllPage(n)">

                                {{ n }}

                            </button>

                            <button @click="fnAllPage(allPage + 1)" :disabled="allPage === allMaxPage">
                                ›
                            </button>

                            <button @click="fnAllPage(allMaxPage)" :disabled="allPage === allMaxPage">
                                »
                            </button>

                        </div>

                    </div>

                </div>

            </div>

            <!-- 공통 푸터 -->
            <%@ include file="/WEB-INF/common/footer.jsp" %>

                <script>

                    const app = Vue.createApp({

                        data() {

                            return {

                                // 현재 선택한 대분류 ID
                                // 숫자는 대분류, ALL은 전체보기
                                categoryId: 1,

                                // 대분류 목록
                                mainCategoryList: [],

                                // 소분류 목록
                                subCategoryList: [],

                                // 대분류별 상품 목록
                                productList: [],

                                // 전체 상품 목록
                                allProductList: [],

                                // 전체보기 현재 페이지
                                allPage: 1,

                                // 전체보기 페이지당 상품 수
                                allLimit: 12,

                                // 전체보기 최대 페이지
                                allMaxPage: 0

                            };

                        },

                        methods: {

                            // 대분류별 상품 목록 조회
                            fnList: function () {

                                let self = this;

                                let param = {

                                    categoryId: self.categoryId === "ALL" ? 1 : self.categoryId

                                };

                                $.ajax({

                                    url: "list.dox",
                                    dataType: "json",
                                    type: "POST",
                                    data: param,

                                    success: function (data) {

                                        self.mainCategoryList = data.mainCategoryList;
                                        self.subCategoryList = data.subCategoryList;
                                        self.productList = data.productList;

                                    }

                                });

                            },

                            // 대분류 선택
                            fnSelectCategory: function (categoryId) {

                                // 선택한 대분류 ID 저장
                                this.categoryId = categoryId;

                                // URL에 카테고리 정보 반영
                                const url = new URL(window.location.href);

                                url.searchParams.delete("view");
                                url.searchParams.delete("page");
                                url.searchParams.set("categoryId", categoryId);

                                // 페이지 이동 없이 URL 변경
                                window.history.replaceState({}, "", url);

                                // 선택한 대분류 상품 조회
                                this.fnList();

                            },

                            // 전체보기 선택
                            fnAllView: function () {

                                // 전체보기 상태 및 첫 페이지 설정
                                this.categoryId = "ALL";
                                this.allPage = 1;

                                // URL에 전체보기 상태 반영
                                const url = new URL(window.location.href);

                                url.searchParams.delete("categoryId");
                                url.searchParams.set("view", "all");
                                url.searchParams.set("page", 1);

                                // 페이지 이동 없이 URL 변경
                                window.history.replaceState({}, "", url);

                                // 전체 상품 조회
                                this.fnAllList();

                            },

                            // 전체 상품 조회
                            fnAllList: function () {

                                let self = this;

                                $.ajax({

                                    url: "all.dox",
                                    dataType: "json",
                                    type: "POST",

                                    data: {

                                        limit: self.allLimit,
                                        offset: (self.allPage - 1) * self.allLimit

                                    },

                                    success: function (data) {

                                        // 전체 상품 목록 저장
                                        self.allProductList = data.productList || [];

                                        // 전체 페이지 수 계산
                                        self.allMaxPage = Math.ceil(
                                            (data.totalCount || 0) / self.allLimit
                                        );

                                    }

                                });

                            },

                            // 전체보기 페이지 이동
                            fnAllPage: function (page) {

                                // 페이지 범위 확인
                                if (page < 1 || page > this.allMaxPage) {
                                    return;
                                }

                                // 현재 페이지 저장
                                this.allPage = page;

                                // URL에 페이지 정보 반영
                                const url = new URL(window.location.href);

                                url.searchParams.set("view", "all");
                                url.searchParams.set("page", page);

                                // 페이지 이동 없이 URL 변경
                                window.history.replaceState({}, "", url);

                                // 변경된 페이지 상품 조회
                                this.fnAllList();

                                // 화면 상단 이동
                                const target = document.querySelector(".main-category");

                                if (target) {
                                    target.scrollIntoView({ behavior: "smooth", block: "start" });
                                }

                            },

                            // 소분류 더 보기
                            fnSubCategoryList: function (categoryId) {

                                // 상위 대분류 정보 전달
                                let mainCategoryId = this.categoryId;

                                location.href = "subList.do?categoryId=" + categoryId
                                    + "&mainCategoryId=" + mainCategoryId;

                            },

                            // 상품 상세 페이지 이동
                            fnProductView: function (productId) {

                                // 상세 페이지 주소 생성
                                let url = "view.do?productId=" + productId;

                                // 전체보기 상태 전달
                                if (this.categoryId === "ALL") {

                                    url += "&view=all&page=" + this.allPage;

                                } else {

                                    // 선택한 대분류 상태 전달
                                    url += "&categoryId=" + this.categoryId;

                                }

                                location.href = url;

                            }

                        },

                        mounted() {

                            // 현재 URL 파라미터 조회
                            const params = new URLSearchParams(window.location.search);

                            // 전체보기 상태 복원
                            if (params.get("view") === "all") {

                                this.categoryId = "ALL";
                                this.allPage = Number(params.get("page")) || 1;

                                // 카테고리 메뉴와 전체 상품 목록 조회
                                this.fnList();
                                this.fnAllList();

                                return;

                            }

                            // 선택한 대분류 상태 복원
                            const categoryId = params.get("categoryId");

                            if (categoryId && /^\d+$/.test(categoryId) && Number(categoryId) > 0) {

                                this.categoryId = Number(categoryId);

                            }

                            // 선택된 대분류 상품 조회
                            this.fnList();

                        }

                    });

                    app.mount('#app');

                </script>

    </body>

    </html>