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
                <h2 class="grade-title">{{ categoryName ? categoryName + ' · ' : '' }}{{ packageGradeName }} 패키지</h2>

                <!-- 패키지 목록 -->
                <div class="package-list">

                    <div class="package-item" v-for="item in packageList" :key="item.packageId"
                        @click="fnPackageView(item.packageId)">

                        <div class="package-thumbnail" :class="{ 'sold-out': item.packageStatus === 'SOLD_OUT' }">

                            <img class="package-thumbnail-image"
                                :src="item.thumbnailUrl || '${pageContext.request.contextPath}/resources/upload/common/no-image.png'"
                                :alt="item.packageName">

                            <img v-if="item.packageStatus === 'SOLD_OUT'" class="sold-out-image"
                                src="${pageContext.request.contextPath}/resources/upload/common/soldout.png" alt="품절">
                        </div>

                        <div class="package-info">
                            <p>{{ item.packageName }}</p>
                        </div>

                    </div>

                </div>

                <!-- 페이지네이션 -->
                <div class="pagination" v-if="maxPage > 0">

                    <button @click="fnChangePage(1)" :disabled="page == 1" aria-label="처음">
                        «
                    </button>

                    <button @click="fnChangePage(page - 1)" :disabled="page == 1" aria-label="이전">
                        ‹
                    </button>

                    <button v-for="n in maxPage" :key="n" :class="{ active: page == n }" @click="fnChangePage(n)">
                        {{ n }}
                    </button>

                    <button @click="fnChangePage(page + 1)" :disabled="page == maxPage" aria-label="다음">
                        ›
                    </button>

                    <button @click="fnChangePage(maxPage)" :disabled="page == maxPage" aria-label="마지막">
                        »
                    </button>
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
                    packageGrade: "${packageGrade}",
                    packageGradeName: "",
                    packageList: [],

                    // 목록에서 선택했던 카테고리 (대상 또는 목적)
                    targetType: "",
                    purposeType: "",
                    categoryName: "",

                    page: 1,
                    limit: 9,
                    offset: 0,
                    maxPage: 0,
                    totalCount: 0
                };
            },

            methods: {
                // 패키지 등급별 목록 조회 (선택한 대상/목적 카테고리 안에서만)
                fnList: function () {
                    let self = this;

                    let param = {
                        packageGrade: self.packageGrade,
                        page: self.page
                    };

                    // 가족, 연인 같은 대상 카테고리
                    if (self.targetType) {
                        param.targetType = self.targetType;
                    }

                    // 생일·기념일, 감사·답례 같은 목적 카테고리
                    if (self.purposeType) {
                        param.purposeType = self.purposeType;
                    }

                    $.ajax({
                        url: "grade.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,
                        success: function (data) {
                            self.packageList = data.packageList || [];
                            self.totalCount = data.totalCount || 0;
                            self.maxPage = Math.ceil(self.totalCount / self.limit);
                        }
                    });
                },
                // 페이지 변경
                fnChangePage: function (page) {

                    if (page < 1 || page > this.maxPage) {
                        return;
                    }

                    this.page = page;
                    this.offset = (page - 1) * this.limit;

                    this.fnList();

                    // 화면 상단 이동
                    const target = document.querySelector(".grade-title");

                    if (target) {
                        target.scrollIntoView({ behavior: "smooth", block: "start" });
                    }
                },

                // 패키지 상세 조회 (선택한 카테고리 정보를 같이 넘김)
                fnPackageView: function (packageId) {
                    let url = "view.do?packageId=" + packageId;

                    if (this.targetType) {
                        url += "&target=" + this.targetType;
                    } else if (this.purposeType) {
                        url += "&purpose=" + this.purposeType;
                    }

                    location.href = url;
                }

            },

            mounted() {
                let self = this;

                if (!self.packageGrade) {
                    self.packageGrade = "BASIC";
                }

                let gradeNameList = {
                    BASIC: "Basic",
                    STANDARD: "Standard",
                    PREMIUM: "Premium",
                    LUXURY: "Luxury"
                };

                self.packageGradeName = gradeNameList[self.packageGrade] || "Basic";

                // 주소에서 선택했던 카테고리 읽기 (list.jsp 의 더보기가 target / purpose 로 넘겨줌)
                const params = new URLSearchParams(window.location.search);
                const qTarget = (params.get("target") || "").trim();
                const qPurpose = (params.get("purpose") || "").trim();

                let targetNameList = {
                    FAMILY: "가족",
                    COUPLE: "연인",
                    FRIEND: "친구",
                    COLLEAGUE: "동료",
                    SELF: "나에게"
                };

                let purposeNameList = {
                    BIRTHDAY_ANNIVERSARY: "생일·기념일",
                    THANKS: "감사·답례",
                    CONGRATULATIONS: "축하·응원",
                    COMFORT: "위로·격려",
                    HEART: "마음전달"
                };

                if (qTarget && targetNameList[qTarget]) {
                    self.targetType = qTarget;
                    self.categoryName = targetNameList[qTarget];
                } else if (qPurpose && purposeNameList[qPurpose]) {
                    self.purposeType = qPurpose;
                    self.categoryName = purposeNameList[qPurpose];
                }

                self.fnList();
            }
        });

        app.mount('#app');
    </script>
