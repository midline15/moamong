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
        <script src="${pageContext.request.contextPath}/js/page-change.js"></script>

        <!-- 공통 CSS -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/package/list.css">
    </head>

    <body>

        <!-- 공통 헤더 -->
        <%@ include file="/WEB-INF/common/header.jsp" %>

            <div id="app">

                <!-- 상단 배너 -->
                <div class="page-banner">
                    <img src="${pageContext.request.contextPath}/assets/banner/giftPackageBanner.png" alt="모아몽 선물 패키지">
                </div>

                <h2 class="sr-only">패키지</h2>

                <!-- 대상 / 목적 카테고리 -->
                <div class="main-category">

                    <!-- 전체보기 -->
                    <button :class="{ active: selectedCategory == 'ALL' }" @click="fnCategorySelect('ALL')">
                        전체보기
                    </button>

                    <!-- 대상 카테고리 -->
                    <button v-for="item in targetCategoryList" :key="item.code"
                        :class="{ active: selectedCategory == item.code }" @click="fnCategorySelect(item.code)">
                        {{ item.name }}
                    </button>

                    <!-- 목적 카테고리 -->
                    <button v-for="item in purposeCategoryList" :key="item.code"
                        :class="{ active: selectedCategory == item.code }" @click="fnCategorySelect(item.code)">
                        {{ item.name }}
                    </button>

                </div>

                <!-- 카테고리 선택 시: 등급별 목록 -->
                <template v-if="selectedCategory !== 'ALL'">

                    <!-- 패키지 목록 영역 -->
                    <template v-for="grade in packageGradeList" :key="grade.code">

                        <div class="package-section" v-if="fnGradeList(grade.code).length > 0">

                            <!-- 등급 제목 및 더보기 -->
                            <div class="sub-category-header">
                                <h3>{{ grade.name }}</h3>

                                <button class="more-button" @click="fnGradeMore(grade.code)">
                                    더보기
                                </button>
                            </div>

                            <!-- 등급별 패키지 목록 -->
                            <div class="package-list">

                                <div class="package-item" v-for="item in fnGradeList(grade.code)" :key="item.packageId"
                                    @click="fnPackageView(item.packageId)">

                                    <!-- 썸네일 -->
                                    <div class="package-thumbnail"
                                        :class="{ 'sold-out': item.packageStatus === 'SOLD_OUT' }">

                                        <img class="package-thumbnail-image"
                                            :src="item.thumbnailUrl || '/images/no-image.png'" :alt="item.packageName">

                                        <img v-if="item.packageStatus === 'SOLD_OUT'" class="sold-out-image"
                                            src="${pageContext.request.contextPath}/resources/upload/common/soldout.png"
                                            alt="품절">
                                    </div>

                                    <div class="package-info">
                                        <p>{{ item.packageName }}</p>
                                    </div>

                                </div>

                            </div>
                        </div>

                    </template>

                </template>

                <!-- 전체보기 선택 시: 전체 목록 -->
                <div class="package-section" v-else>

                    <div class="sub-category-header">
                        <h3>전체</h3>
                    </div>

                    <div class="package-list all-list">

                        <div class="package-item" v-for="item in packageList" :key="item.packageId"
                            @click="fnPackageView(item.packageId)">

                            <!-- 썸네일 -->
                            <div class="package-thumbnail" :class="{ 'sold-out': item.packageStatus === 'SOLD_OUT' }">

                                <img class="package-thumbnail-image" :src="item.thumbnailUrl || '/images/no-image.png'"
                                    :alt="item.packageName">

                                <img v-if="item.packageStatus === 'SOLD_OUT'" class="sold-out-image"
                                    src="${pageContext.request.contextPath}/resources/upload/common/soldout.png"
                                    alt="품절">
                            </div>

                            <div class="package-info">
                                <p>{{ item.packageName }}</p>
                            </div>

                        </div>

                    </div>

                    <!-- 전체보기 페이지네이션 (목록 div 바깥!) -->
                    <div class="pagination" v-if="allMaxPage > 0">

                        <button @click="fnAllPage(1)" :disabled="allPage === 1" aria-label="처음">«</button>
                        <button @click="fnAllPage(allPage - 1)" :disabled="allPage === 1" aria-label="이전">‹</button>

                        <button v-for="n in allMaxPage" :key="n" :class="{ active: allPage === n }"
                            @click="fnAllPage(n)">
                            {{ n }}
                        </button>

                        <button @click="fnAllPage(allPage + 1)" :disabled="allPage === allMaxPage"
                            aria-label="다음">›</button>
                        <button @click="fnAllPage(allMaxPage)" :disabled="allPage === allMaxPage"
                            aria-label="마지막">»</button>

                    </div>

                </div>

            </div>

            <!-- 공통 푸터 -->
            <%@ include file="/WEB-INF/common/footer.jsp" %>

                <script>
                    const app = Vue.createApp({

                        data() {
                            return {
                                selectedCategory: "FAMILY",
                                targetType: "FAMILY",
                                purposeType: "",

                                targetCategoryList: [
                                    { code: "FAMILY", name: "가족" },
                                    { code: "COUPLE", name: "연인" },
                                    { code: "FRIEND", name: "친구" },
                                    { code: "COLLEAGUE", name: "동료" },
                                    { code: "SELF", name: "나에게" }
                                ],

                                purposeCategoryList: [
                                    { code: "BIRTHDAY_ANNIVERSARY", name: "생일·기념일" },
                                    { code: "THANKS", name: "감사·답례" },
                                    { code: "CONGRATULATIONS", name: "축하·응원" },
                                    { code: "COMFORT", name: "위로·격려" },
                                    { code: "HEART", name: "마음전달" }
                                ],

                                packageGradeList: [
                                    { code: "BASIC", name: "Basic" },
                                    { code: "STANDARD", name: "Standard" },
                                    { code: "PREMIUM", name: "Premium" },
                                    { code: "LUXURY", name: "Luxury" }
                                ],

                                packageList: [],
                                // 전체보기 페이징
                                allPage: 1,
                                allLimit: 12,
                                allMaxPage: 0
                            };
                        },

                        methods: {

                            // 대상 / 목적 카테고리 선택
                            fnCategorySelect: function (code) {

                                if (this.selectedCategory === code) {
                                    return;
                                }

                                this.selectedCategory = code;

                                const url = new URL(window.location.href);

                                // 기존 카테고리 파라미터 초기화
                                url.searchParams.delete("target");
                                url.searchParams.delete("purpose");
                                url.searchParams.delete("view");
                                url.searchParams.delete("page");

                                // 전체보기
                                if (code === "ALL") {

                                    this.targetType = "";
                                    this.purposeType = "";
                                    this.packageList = [];
                                    this.allPage = 1;

                                    url.searchParams.set("view", "all");
                                    url.searchParams.set("page", 1);

                                    window.history.replaceState({}, "", url);

                                    this.fnAllList();
                                    return;
                                }

                                // 대상 카테고리
                                if (this.targetCategoryList.some(item => item.code === code)) {

                                    this.targetType = code;
                                    this.purposeType = "";

                                    url.searchParams.set("target", code);

                                } else {

                                    // 목적 카테고리
                                    this.targetType = "";
                                    this.purposeType = code;

                                    url.searchParams.set("purpose", code);
                                }

                                // URL에 선택한 카테고리 반영
                                window.history.replaceState({}, "", url);

                                this.packageList = [];
                                this.fnList();
                            },

                            // 전체 패키지 목록 조회
                            // 전체 패키지 목록 조회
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
                                        self.packageList = data.packageList || [];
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

                                const url = new URL(window.location.href);
                                url.searchParams.set("view", "all");
                                url.searchParams.set("page", page);
                                window.history.replaceState({}, "", url);

                                this.fnAllList();

                                const target = document.querySelector(".main-category");

                                if (target) {
                                    target.scrollIntoView({ behavior: "smooth", block: "start" });
                                }
                            },

                            // 패키지 목록 조회
                            fnList: function () {

                                let self = this;

                                let param = {
                                    targetType: self.targetType,
                                    purposeType: self.purposeType
                                };

                                $.ajax({
                                    url: "list.dox",
                                    dataType: "json",
                                    type: "POST",
                                    data: param,

                                    success: function (data) {
                                        self.packageList = data.packageList || [];
                                    }
                                });
                            },

                            // 등급별 패키지 목록 조회
                            fnGradeList: function (packageGrade) {

                                return this.packageList
                                    .filter(item => item.packageGrade == packageGrade)
                                    .slice(0, 5);
                            },

                            // 등급별 더보기
                            fnGradeMore: function (packageGrade) {

                                let url = "grade.do?packageGrade=" + packageGrade;

                                if (this.selectedCategory === "ALL") {

                                    url += "&view=all";

                                } else if (this.targetType) {

                                    url += "&target=" + this.targetType;

                                } else if (this.purposeType) {

                                    url += "&purpose=" + this.purposeType;
                                }

                                location.href = url;
                            },

                            // 패키지 상세 조회
                            fnPackageView: function (packageId) {

                                let url = "view.do?packageId=" + packageId;

                                if (this.selectedCategory === "ALL") {

                                    url += "&view=all&page=" + this.allPage;

                                } else if (this.targetType) {

                                    url += "&target=" + this.targetType;

                                } else if (this.purposeType) {

                                    url += "&purpose=" + this.purposeType;
                                }

                                location.href = url;
                            }

                        },

                        mounted() {

                            const params = new URLSearchParams(window.location.search);

                            const qTarget = (params.get("target") || "").trim();
                            const qPurpose = (params.get("purpose") || "").trim();

                            // 전체보기 상태 복원
                            if (params.get("view") === "all") {

                                this.selectedCategory = "ALL";
                                this.targetType = "";
                                this.purposeType = "";
                                this.allPage = Number(params.get("page")) || 1;

                                this.fnAllList();
                                return;
                            }

                            // 한글명·가운뎃점·영문코드 매칭
                            const normalize = (s) => s.replace(/[ㆍ·\s]/g, "");

                            // 대상 카테고리 복원
                            if (qTarget) {

                                const found = this.targetCategoryList.find(
                                    item => item.code === qTarget ||
                                        normalize(item.name) === normalize(qTarget)
                                );

                                if (found) {

                                    this.selectedCategory = found.code;
                                    this.targetType = found.code;
                                    this.purposeType = "";

                                }

                            } else if (qPurpose) {

                                // 목적 카테고리 복원
                                const found = this.purposeCategoryList.find(
                                    item => item.code === qPurpose ||
                                        normalize(item.name) === normalize(qPurpose)
                                );

                                if (found) {

                                    this.selectedCategory = found.code;
                                    this.targetType = "";
                                    this.purposeType = found.code;

                                }
                            }

                            // 선택된 카테고리 기준 목록 조회
                            this.fnList();
                        }

                    });

                    app.mount('#app');
                </script>

    </body>

    </html>