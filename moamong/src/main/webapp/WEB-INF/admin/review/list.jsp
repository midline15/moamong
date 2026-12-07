<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ko">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">

    <title>리뷰 관리</title>

    <script src="https://code.jquery.com/jquery-3.7.1.js"></script>
    <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
    <script src="/js/page-change.js"></script>

    <link rel="stylesheet" href="/css/admin/adminLayout.css">
    <link rel="stylesheet" href="/css/admin/review/list.css">

    <!-- Flatpickr -->
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/flatpickr/dist/flatpickr.min.css">
    <script src="https://cdn.jsdelivr.net/npm/flatpickr"></script>
    <script src="https://cdn.jsdelivr.net/npm/flatpickr/dist/l10n/ko.js"></script>
</head>

<body>

    <%@ include file="/WEB-INF/common/adminHeader.jsp" %>

    <div class="adm-shell">

        <%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

        <main class="adm-main">

            <div id="app">

                <!-- 페이지 제목 -->
                <div class="page-title">
                    <h3>리뷰 관리</h3>
                </div>

                <div class="content-area">

                    <!-- 1. 리뷰 통계 -->
                    <div class="review-stats">

                        <!-- 전체 리뷰 -->
                        <div class="stats-card"
                             role="button" tabindex="0"
                             @click="fnStatsFilter('ALL')"
                             @keydown.enter="fnStatsFilter('ALL')"
                             :class="{ selected: activeStatsFilter === 'ALL' }">

                            <div class="stats-title">
                                <span>전체 리뷰</span>
                                <svg class="stats-icon icon-review" viewBox="0 0 24 24" fill="none"
                                    stroke="currentColor" stroke-width="1.8"
                                    stroke-linecap="round" stroke-linejoin="round">
                                    <path d="M21 11.5a8.4 8.4 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.4 8.4 0 0 1-3.8-.9L3 21l1.9-5.7a8.4 8.4 0 0 1-.9-3.8A8.5 8.5 0 0 1 8.7 3.9a8.4 8.4 0 0 1 3.8-.9h.5a8.5 8.5 0 0 1 8 8v.5z"/>
                                </svg>
                            </div>

                            <div class="stats-value">
                                <strong>{{ reviewStats.totalReview }}</strong>건
                            </div>
                        </div>

                        <!-- 평균 별점 -->
                        <div class="stats-card"
                             role="button" tabindex="0"
                             @click="fnStatsFilter('RATING')"
                             @keydown.enter="fnStatsFilter('RATING')"
                             :class="{ selected: activeStatsFilter === 'RATING' }">

                            <div class="stats-title">
                                <span>평균 별점</span>
                                <svg class="stats-icon icon-rating" viewBox="0 0 24 24" fill="none"
                                    stroke="currentColor" stroke-width="1.8"
                                    stroke-linecap="round" stroke-linejoin="round">
                                    <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
                                </svg>
                            </div>

                            <div class="stats-value">
                                <strong>{{ reviewStats.avgRating ?? 0 }}</strong>점
                            </div>
                        </div>

                        <!-- 숨김 리뷰 -->
                        <div class="stats-card"
                             role="button" tabindex="0"
                             @click="fnStatsFilter('HIDDEN')"
                             @keydown.enter="fnStatsFilter('HIDDEN')"
                             :class="{ selected: activeStatsFilter === 'HIDDEN' }">

                            <div class="stats-title">
                                <span>숨김 리뷰</span>
                                <svg class="stats-icon icon-hidden" viewBox="0 0 24 24" fill="none"
                                    stroke="currentColor" stroke-width="1.8"
                                    stroke-linecap="round" stroke-linejoin="round">
                                    <path d="M3 3l18 18"/>
                                    <path d="M10.6 10.6a2 2 0 0 0 2.8 2.8"/>
                                    <path d="M9.9 5.2A10.8 10.8 0 0 1 12 5c5 0 8.3 4.5 9 7-.3 1.1-1 2.2-1.8 3.2"/>
                                    <path d="M6.2 6.2C4 7.5 2.5 10 2 12c.7 2.5 4 7 10 7 1.1 0 2.1-.2 3-.5"/>
                                </svg>
                            </div>

                            <div class="stats-value">
                                <strong>{{ reviewStats.hiddenReview }}</strong>건
                            </div>
                        </div>

                        <!-- 사진 리뷰 -->
                        <div class="stats-card"
                             role="button" tabindex="0"
                             @click="fnStatsFilter('PHOTO')"
                             @keydown.enter="fnStatsFilter('PHOTO')"
                             :class="{ selected: activeStatsFilter === 'PHOTO' }">

                            <div class="stats-title">
                                <span>사진 리뷰</span>
                                <svg class="stats-icon icon-photo" viewBox="0 0 24 24" fill="none"
                                    stroke="currentColor" stroke-width="1.8"
                                    stroke-linecap="round" stroke-linejoin="round">
                                    <rect x="3" y="3" width="18" height="18" rx="2"/>
                                    <circle cx="8.5" cy="8.5" r="1.5"/>
                                    <path d="m21 15-5-5L5 21"/>
                                </svg>
                            </div>

                            <div class="stats-value">
                                <strong>{{ reviewStats.photoReview }}</strong>건
                            </div>
                        </div>

                    </div>

                    <!-- 2. 리뷰 검색 -->
                    <div class="review-search">

                        <h3>리뷰 검색</h3>

                        <div class="search-row">

                            <div class="search-item">
                                <label>검색어</label>
                                <input type="text" v-model="keyword"
                                    placeholder="작성자, 상품명 또는 리뷰 내용"
                                    @keyup.enter="fnSearch">
                            </div>

                            <div class="search-item">
                                <label>리뷰 상태</label>
                                <select v-model="reviewStatus">
                                    <option value="">전체 상태</option>
                                    <option value="ACTIVE">정상</option>
                                    <option value="HIDDEN">숨김</option>
                                    <option value="DELETE">삭제</option>
                                </select>
                            </div>

                            <div class="search-item">
                                <label>별점</label>
                                <select v-model="rating">
                                    <option value="">전체 별점</option>
                                    <option value="5">5점</option>
                                    <option value="4">4점</option>
                                    <option value="3">3점</option>
                                    <option value="2">2점</option>
                                    <option value="1">1점</option>
                                </select>
                            </div>

                            <div class="search-item">
                                <label>상품 유형</label>
                                <select v-model="reviewType">
                                    <option value="">전체 유형</option>
                                    <option value="PRODUCT">일반 상품</option>
                                    <option value="PACKAGE">패키지</option>
                                </select>
                            </div>

                        </div>

                        <div class="search-row date-search-row">

                            <div class="search-item">
                                <label>작성 시작일시</label>
                                <input type="text"
                                    id="startDate"
                                    v-model="startDate"
                                    placeholder="시작 날짜와 시간 선택"
                                    autocomplete="off">
                            </div>

                            <div class="search-item">
                                <label>작성 종료일시</label>
                                <input type="text"
                                    id="endDate"
                                    v-model="endDate"
                                    placeholder="종료 날짜와 시간 선택"
                                    autocomplete="off">
                            </div>

                        </div>

                        <div class="search-buttons">

                            <button class="btn-reset" @click="fnReset">
                                초기화
                            </button>

                            <button class="btn-search" @click="fnSearch">
                                검색
                            </button>

                        </div>

                    </div>

                    <!-- 3. 리뷰 목록 -->
                    <div class="review-list">

                        <div class="list-header">
                            <h3>리뷰 목록</h3>
                            <span>총 {{ totalCount }}건</span>
                        </div>

                        <table class="review-table">

                            <thead>
                                <tr>
                                    <th>상품 정보</th>
                                    <th>작성자</th>
                                    <th>별점</th>
                                    <th>리뷰 내용 및 사진</th>
                                    <th>작성일</th>
                                    <th>상태</th>
                                    <th>관리</th>
                                </tr>
                            </thead>

                            <tbody>

                                <tr v-for="review in reviewList" :key="review.reviewId">

                                    <!-- 상품 정보 -->
                                    <td class="product-info">

                                        <a v-if="review.reviewType === 'PRODUCT'"
                                           :href="'/product/view.do?productId=' + review.productId"
                                           class="product-link">

                                            <img v-if="review.productThumb"
                                                :src="review.productThumb"
                                                alt="상품 이미지"
                                                class="product-thumb">

                                            <span v-else class="no-image">
                                                이미지 없음
                                            </span>

                                            <div>
                                                <span class="product-type">일반 상품</span>
                                                <strong>{{ review.productName || '-' }}</strong>
                                            </div>

                                        </a>

                                        <a v-else
                                           :href="'/package/view.do?packageId=' + review.packageId"
                                           class="product-link">

                                            <img v-if="review.productThumb"
                                                :src="review.productThumb"
                                                alt="패키지 이미지"
                                                class="product-thumb">

                                            <span v-else class="no-image">
                                                이미지 없음
                                            </span>

                                            <div>
                                                <span class="product-type">패키지</span>
                                                <strong>{{ review.productName || '-' }}</strong>
                                            </div>

                                        </a>

                                    </td>

                                    <!-- 작성자 -->
                                    <td>
                                        {{ review.memberName || '-' }}
                                    </td>

                                    <!-- 별점 -->
                                    <td class="review-rating">
                                        <span>★</span>
                                        {{ review.rating }}점
                                    </td>

                                    <!-- 리뷰 내용 및 사진 -->
                                    <td class="review-content">

                                        <div class="review-text">
                                            {{ review.reviewContent || '-' }}
                                        </div>

                                        <div class="review-images"
                                             v-if="review.imageList && review.imageList.length > 0">

                                            <img v-for="(image, index) in review.imageList.slice(0, 3)"
                                                :key="image.imageId || index"
                                                :src="image.imageUrl"
                                                alt="리뷰 사진"
                                                class="review-thumb">

                                            <span v-if="review.imageList.length > 3" class="more-images">
                                                +{{ review.imageList.length - 3 }}
                                            </span>

                                        </div>

                                    </td>

                                    <!-- 작성일 -->
                                    <td>
                                        {{ review.createdAt || '-' }}
                                    </td>

                                    <!-- 리뷰 상태 -->
                                    <td>
                                        <span class="status-badge"
                                            :class="fnStatusClass(review.reviewStatus)">
                                            {{ fnStatusName(review.reviewStatus) }}
                                        </span>
                                    </td>

                                    <!-- 관리 -->
                                    <td>

                                        <button v-if="review.reviewStatus === 'ACTIVE'"
                                            class="btn-hide"
                                            @click="fnChangeStatus(review, 'HIDDEN')">
                                            숨김
                                        </button>

                                        <button v-else-if="review.reviewStatus === 'HIDDEN'"
                                            class="btn-restore"
                                            @click="fnChangeStatus(review, 'ACTIVE')">
                                            복구
                                        </button>

                                        <button v-if="review.reviewStatus !== 'DELETE'"
                                            class="btn-hide"
                                            @click="fnChangeStatus(review, 'DELETE')">
                                            삭제
                                        </button>

                                        <!-- 삭제된 리뷰 관리 -->
                                        <template v-if="review.reviewStatus === 'DELETE'">

                                            <button class="btn-restore"
                                                @click="fnChangeStatus(review, 'ACTIVE')">
                                                복구
                                            </button>

                                            <button class="btn-remove-screen"
                                                @click="fnRemoveFromScreen(review)">
                                                화면에서 제거
                                            </button>

                                        </template>

                                    </td>

                                </tr>

                                <!-- 조회 결과 없음 -->
                                <tr v-if="reviewList.length === 0">
                                    <td colspan="7">
                                        조회된 리뷰가 없습니다.
                                    </td>
                                </tr>

                            </tbody>

                        </table>

                        <!-- 페이지 이동 -->
                        <div class="pagination">

                            <button @click="fnPage(1)" :disabled="currentPage == 1">
                                처음
                            </button>

                            <button @click="fnPage(currentPage - 1)" :disabled="currentPage == 1">
                                이전
                            </button>

                            <button v-for="page in visiblePages"
                                :key="page"
                                @click="fnPage(page)"
                                :class="{ active: currentPage == page }">
                                {{ page }}
                            </button>

                            <button @click="fnPage(currentPage + 1)"
                                :disabled="currentPage >= totalPages">
                                다음
                            </button>

                            <button @click="fnPage(totalPages)"
                                :disabled="currentPage >= totalPages">
                                마지막
                            </button>

                        </div>

                    </div>

                </div>

            </div>

        </main>

    </div>

    <script>

        // Flatpickr 인스턴스
        let startDatePicker = null;
        let endDatePicker = null;

        const app = Vue.createApp({

            data() {

                return {

                    // 검색 조건
                    keyword: "",
                    reviewStatus: "",
                    rating: "",
                    reviewType: "",
                    startDate: "",
                    endDate: "",

                    // 통계 카드 필터
                    activeStatsFilter: "ALL",
                    photoOnly: "",
                    sortType: "",

                    // 페이지 정보
                    currentPage: 1,
                    pageSize: 10,

                    // 리뷰 목록
                    reviewList: [],

                    // 전체 리뷰 수
                    totalCount: 0,

                    // 리뷰 통계
                    reviewStats: {
                        totalReview: 0,
                        avgRating: 0,
                        hiddenReview: 0,
                        photoReview: 0
                    }

                };

            },

            computed: {

                // 전체 페이지 수
                totalPages() {

                    return Math.max(
                        1,
                        Math.ceil(this.totalCount / this.pageSize)
                    );

                },

                // 화면에 표시할 페이지 번호
                visiblePages() {

                    let pageGroupSize = 5;

                    let startPage =
                        Math.floor((this.currentPage - 1) / pageGroupSize)
                        * pageGroupSize + 1;

                    let endPage = Math.min(
                        startPage + pageGroupSize - 1,
                        this.totalPages
                    );

                    let pages = [];

                    for (let i = startPage; i <= endPage; i++) {
                        pages.push(i);
                    }

                    return pages;

                }

            },

            methods: {

                // 날짜 선택창 초기화
                fnInitDatePicker() {

                    flatpickr.localize(flatpickr.l10ns.ko);

                    startDatePicker = flatpickr("#startDate", {

                        enableTime: true,
                        time_24hr: true,
                        minuteIncrement: 5,
                        dateFormat: "Y-m-d H:i",
                        allowInput: true,

                        onChange: (selectedDates, dateStr) => {

                            this.startDate = dateStr;

                            // 종료일은 시작일보다 이전 날짜를 선택할 수 없음
                            if (endDatePicker) {

                                endDatePicker.set(
                                    "minDate",
                                    selectedDates[0] || null
                                );

                                // 종료일이 시작일보다 빠르면 초기화
                                if (
                                    this.endDate &&
                                    dateStr &&
                                    this.endDate < dateStr
                                ) {
                                    endDatePicker.clear();
                                }

                            }

                        }

                    });

                    endDatePicker = flatpickr("#endDate", {

                        enableTime: true,
                        time_24hr: true,
                        minuteIncrement: 5,
                        dateFormat: "Y-m-d H:i",
                        allowInput: true,

                        onChange: (selectedDates, dateStr) => {

                            this.endDate = dateStr;

                        }

                    });

                },

                // 관리자 리뷰 목록 조회
                fnList() {

                    let self = this;

                    let param = {

                        keyword: self.keyword,
                        reviewStatus: self.reviewStatus,
                        rating: self.rating,
                        reviewType: self.reviewType,
                        startDate: self.startDate,
                        endDate: self.endDate,

                        // 통계 카드 조회 조건
                        photoOnly: self.photoOnly,
                        sortType: self.sortType,

                        page: self.currentPage

                    };

                    $.ajax({

                        url: "/admin/review/list.dox",
                        type: "POST",
                        dataType: "json",
                        data: param,

                        success: function (data) {

                            if (data.result === "success") {

                                self.reviewList = data.list || [];
                                self.totalCount = Number(data.count) || 0;

                            } else {

                                alert(data.message || "리뷰 목록 조회에 실패했습니다.");

                            }

                        },

                        error: function () {

                            alert("리뷰 목록 조회 중 서버 통신 오류가 발생했습니다.");

                        }

                    });

                },

                // 관리자 리뷰 통계 조회
                fnStats() {

                    let self = this;

                    $.ajax({

                        url: "/admin/review/stats.dox",
                        type: "POST",
                        dataType: "json",

                        success: function (data) {

                            if (data.result === "success") {

                                self.reviewStats = Object.assign(
                                    {},
                                    self.reviewStats,
                                    data.stats || {}
                                );

                            } else {

                                alert(data.message || "리뷰 통계 조회에 실패했습니다.");

                            }

                        },

                        error: function () {

                            alert("리뷰 통계 조회 중 서버 통신 오류가 발생했습니다.");

                        }

                    });

                },

                // 통계 카드 클릭 시 관련 리뷰 조회
                fnStatsFilter(type) {

                    // 기존 검색 조건 초기화
                    this.keyword = "";
                    this.reviewStatus = "";
                    this.rating = "";
                    this.reviewType = "";
                    this.startDate = "";
                    this.endDate = "";

                    // 날짜 선택창 초기화
                    if (startDatePicker) {
                        startDatePicker.clear();
                    }

                    if (endDatePicker) {
                        endDatePicker.clear();
                        endDatePicker.set("minDate", null);
                    }

                    // 통계 필터 초기화
                    this.photoOnly = "";
                    this.sortType = "";

                    // 선택된 통계 카드 저장
                    this.activeStatsFilter = type;

                    // 카드별 조회 조건 설정
                    if (type === "HIDDEN") {
                        this.reviewStatus = "HIDDEN";
                    }

                    if (type === "PHOTO") {
                        this.photoOnly = "Y";
                    }

                    if (type === "RATING") {
                        this.sortType = "RATING";
                    }

                    // 첫 페이지부터 조회
                    this.currentPage = 1;

                    this.fnList();

                },

                // 리뷰 상태 한글 변환
                fnStatusName(status) {

                    const statusMap = {
                        ACTIVE: "정상",
                        HIDDEN: "숨김",
                        DELETE: "삭제"
                    };

                    return statusMap[status] || "-";

                },

                // 리뷰 상태별 배지 CSS
                fnStatusClass(status) {

                    const classMap = {
                        ACTIVE: "active",
                        HIDDEN: "hidden",
                        DELETE: "deleted"
                    };

                    return classMap[status] || "";

                },

                // 리뷰 상태 변경
                fnChangeStatus(review, status) {

                    let message = "";

                    if (status === "HIDDEN") {
                        message = "이 리뷰를 숨김 처리하시겠습니까?";
                    } else if (status === "ACTIVE") {
                        message = "이 리뷰를 다시 정상 상태로 복구하시겠습니까?";
                    } else if (status === "DELETE") {
                        message = "이 리뷰를 삭제 처리하시겠습니까?\n삭제 후에는 삭제 상태로 목록에 표시됩니다.";
                    }

                    if (!confirm(message)) {
                        return;
                    }

                    let self = this;

                    $.ajax({

                        url: "/admin/review/status.dox",
                        type: "POST",
                        dataType: "json",

                        data: {
                            reviewId: review.reviewId,
                            reviewStatus: status
                        },

                        success: function (data) {

                            if (data.result === "success") {

                                alert(data.message || "리뷰 상태가 변경되었습니다.");

                                self.fnList();
                                self.fnStats();

                            } else {

                                alert(data.message || "리뷰 상태 변경에 실패했습니다.");

                            }

                        },

                        error: function () {

                            alert("리뷰 상태 변경 중 서버 통신 오류가 발생했습니다.");

                        }

                    });

                },

                // 삭제된 리뷰를 현재 화면에서만 제거
                fnRemoveFromScreen(review) {

                    if (!confirm("이 리뷰를 현재 화면 목록에서 제거하시겠습니까?\nDB 데이터는 삭제되지 않습니다.")) {
                        return;
                    }

                    // 현재 화면의 리뷰 목록에서 해당 리뷰만 제외
                    this.reviewList = this.reviewList.filter(item => {
                        return item.reviewId !== review.reviewId;
                    });

                    // 화면에 표시되는 전체 개수도 1 감소
                    this.totalCount = Math.max(0, this.totalCount - 1);

                    alert("현재 화면에서 리뷰가 제거되었습니다.");

                },

                // 검색
                fnSearch() {

                    if (
                        this.startDate &&
                        this.endDate &&
                        this.startDate > this.endDate
                    ) {

                        alert("작성 시작일시는 종료일시보다 늦을 수 없습니다.");
                        return;

                    }

                    // 직접 검색하면 통계 카드 선택 해제
                    this.activeStatsFilter = "";
                    this.photoOnly = "";
                    this.sortType = "";

                    this.currentPage = 1;
                    this.fnList();

                },

                // 검색 조건 초기화
                fnReset() {

                    this.keyword = "";
                    this.reviewStatus = "";
                    this.rating = "";
                    this.reviewType = "";

                    // 통계 필터 초기화
                    this.activeStatsFilter = "ALL";
                    this.photoOnly = "";
                    this.sortType = "";

                    // Flatpickr 화면과 Vue 데이터 초기화
                    if (startDatePicker) {
                        startDatePicker.clear();
                    }

                    if (endDatePicker) {
                        endDatePicker.clear();
                        endDatePicker.set("minDate", null);
                    }

                    this.startDate = "";
                    this.endDate = "";

                    this.currentPage = 1;

                    this.fnList();

                },

                // 페이지 이동
                fnPage(page) {

                    page = Number(page);

                    if (page < 1 || page > this.totalPages) {
                        return;
                    }

                    this.currentPage = page;
                    this.fnList();

                }

            },

            mounted() {

                this.fnInitDatePicker();

                this.fnList();
                this.fnStats();

            }

        });

        app.mount("#app");

    </script>

</body>

</html>
