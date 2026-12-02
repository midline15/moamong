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
                    <button :class="{ active: categoryId === 'ALL' }" @click="fnAllView">전체보기</button>

                    <button v-for="category in mainCategoryList" :key="category.categoryId"
                        :class="{ active: categoryId == category.categoryId }"
                        @click="categoryId = category.categoryId; fnList()">
                        {{ category.categoryName }}
                    </button>
                </div>

                <!-- 대분류 선택 시: 소분류별 상품 영역 (기존 그대로) -->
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

                                <img :src="product.thumbnailUrl || '/images/no-image.png'" :alt="product.productName">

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

                                <img :src="product.thumbnailUrl || '/images/no-image.png'" :alt="product.productName">

                                <div class="product-info">
                                    <p>{{ product.productName }}</p>
                                </div>

                            </div>
                        </div>

                        <!-- 페이지네이션 -->
                        <div class="pagination" v-if="allMaxPage > 0">
                            <button @click="fnAllPage(1)" :disabled="allPage === 1">«</button>
                            <button @click="fnAllPage(allPage - 1)" :disabled="allPage === 1">‹</button>

                            <button v-for="n in allMaxPage" :key="n" :class="{ active: allPage === n }"
                                @click="fnAllPage(n)">
                                {{ n }}
                            </button>

                            <button @click="fnAllPage(allPage + 1)" :disabled="allPage === allMaxPage">›</button>
                            <button @click="fnAllPage(allMaxPage)" :disabled="allPage === allMaxPage">»</button>
                        </div>

                    </div>
                </div>
            </div>


            <!-- 공통 푸터 -->
            <%@ include file="/WEB-INF/common/footer.jsp" %>
    </body>

    </html>

    <script>
        const app = Vue.createApp({
            data() {
                return {
                    categoryId: 1,
                    mainCategoryList: [],
                    subCategoryList: [],
                    productList: [],

                    // 전체보기
                    allProductList: [],
                    allPage: 1,
                    allLimit: 12,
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

                // 전체보기 (첫 페이지)
                fnAllView: function () {
                    this.categoryId = "ALL";
                    this.allPage = 1;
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
                            self.allProductList = data.productList || [];
                            self.allMaxPage = Math.ceil((data.totalCount || 0) / self.allLimit);
                        }
                    });
                },

                // 전체보기 페이지 이동
                fnAllPage: function (page) {
                    if (page < 1 || page > this.allMaxPage) {
                        return;
                    }

                    this.allPage = page;
                    this.fnAllList();
                    window.scrollTo({ top: 0, behavior: "smooth" });
                },

                fnSubCategoryList: function (categoryId) {
                    location.href = "subList.do?categoryId=" + categoryId;
                },
                fnProductView: function (productId) {
                    location.href = "view.do?productId=" + productId;
                }
            }, // methods
            mounted() {
                let self = this;

                const params = new URLSearchParams(window.location.search);

                // 사이드바에서 ?view=all 로 들어온 경우 전체보기로 시작
                if (params.get("view") === "all") {
                    self.fnList();      // 대분류 버튼 목록 로딩
                    self.fnAllView();   // 전체 상품 로딩
                    return;
                }

                self.fnList();
            }
        });

        app.mount('#app');
    </script>