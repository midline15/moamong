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

        <!-- 패키지 상세 CSS -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/package/view.css?v=2">

    </head>

    <body>

        <!-- 공통 헤더 -->
        <%@ include file="/WEB-INF/common/header.jsp" %>

            <div id="app">

                <main class="product-container" v-if="info.packageName">

                    <!-- 패키지명 -->
                    <section class="product-heading">
                        <h2>{{ info.packageName }}</h2>
                    </section>

                    <!-- 패키지 구매 영역 -->
                    <section class="product-main">

                        <!-- 패키지 대표 이미지 -->
                        <div class="product-gallery">

                            <div class="main-image">
                                <img v-if="selectedImageUrl" :src="selectedImageUrl" :alt="info.packageName"
                                    :class="{ 'sold-out-product': info.packageStatus === 'SOLD_OUT' }">

                                <div v-else class="empty-image">
                                    등록된 패키지 이미지가 없습니다.
                                </div>

                                <!-- 품절 이미지 -->
                                <img v-if="info.packageStatus === 'SOLD_OUT'" class="sold-out-image"
                                    src="/resources/upload/common/soldout.png" alt="품절">
                            </div>

                        </div>

                        <!-- 패키지 정보 -->
                        <div class="product-info">

                            <div class="product-title-area">
                                <div>
                                    <h2>{{ info.packageName }}</h2>
                                    <p class="product-category">
                                        모아몽 패키지 · 특별한 순간을 위한 선물
                                    </p>
                                </div>

                                <button type="button" class="wish-btn" :class="{ active: isWished }"
                                    @click="fnWishToggle" :title="isWished ? '찜 해제' : '찜하기'">

                                    {{ isWished ? '♥' : '♡' }}

                                </button>
                            </div>

                            <p class="product-price">
                                {{ Number(info.packagePrice || 0).toLocaleString() }}원
                            </p>

                            <div class="product-benefit">

                                <div class="info-line">
                                    <strong>등급</strong>
                                    <span>{{ packageGradeName }}</span>
                                </div>

                                <div class="info-line">
                                    <strong>쿠폰</strong>

                                    <span>
                                        {{ selectedCoupon ? selectedCoupon.couponName : '적용된 쿠폰 없음' }}
                                    </span>

                                    <span class="info-guide coupon-guide" @click="fnCouponModalOpen">
                                        쿠폰 보기
                                    </span>
                                </div>

                                <!-- 멤버십 적립률 -->
                                <div class="info-line">
                                    <strong>적립</strong>

                                    <span v-if="isLogin === 'true' && memberMembership">
                                        {{ Number(memberMembership.pointRate) }}% 적립
                                    </span>

                                    <span v-else-if="isLogin === 'true'">
                                        적립률 조회 중
                                    </span>

                                    <span v-else>
                                        로그인 후 적립률 확인
                                    </span>

                                    <span class="info-guide" @click="fnMembershipModalOpen">
                                        포인트 안내
                                    </span>
                                </div>

                                <div class="info-line">
                                    <strong>배송</strong>
                                    <span>택배 배송</span>
                                </div>

                            </div>

                            <!-- 추가 옵션 (포장 / 카드 / 쇼핑백 등 관리자 등록 옵션) -->
                            <div class="option-area package-option-area" v-if="packageExtras.length > 0">

                                <div class="option-row" v-for="extra in packageExtras" :key="extra.packageExtraId">

                                    <label>{{ extra.extraName }}</label>

                                    <select v-model="selectedPackageExtras[extra.packageExtraId]">
                                        <option value="">선택 안 함</option>

                                        <option v-for="option in fnExtraOptions(extra.packageExtraId)"
                                            :key="option.packageExtraOptionId" :value="option.packageExtraOptionId">
                                            {{ fnExtraOptionText(option) }}
                                        </option>
                                    </select>

                                </div>

                            </div>

                        </div>

                    </section>

                    <!-- 패키지 구매 및 금액 영역 -->
                    <section class="purchase-section">

                        <!-- 패키지 구성 상품 선택 -->
                        <div class="package-item-select">
                            <h3>패키지 구성 상품 선택</h3>

                            <ul class="pkg-item-list">
                                <li class="pkg-item" v-for="item in packageItems" :key="item.packageItemId"
                                    :class="{ main: item.itemRole === 'MAIN' }">

                                    <div class="pkg-item-head">
                                        <span class="pkg-item-badge">
                                            {{ item.itemRole === 'MAIN' ? '메인' : '구성' }}
                                        </span>
                                        <strong class="pkg-item-name" :title="item.productName">
                                            {{ item.productName }}
                                        </strong>
                                        <span class="pkg-item-fixed" v-if="item.itemRole === 'MAIN'">기본 포함</span>
                                    </div>

                                    <select v-if="item.itemRole !== 'MAIN'"
                                        v-model="selectedPackageItems[item.packageItemId]">

                                        <option :value="item.productId">
                                            {{ item.productName }} (기본)
                                        </option>

                                        <option
                                            v-for="option in packageItemOptions.filter(option => option.packageItemId === item.packageItemId)"
                                            :key="option.packageItemOptionId" :value="option.optionProductId">

                                            {{ option.productName }}
                                            ({{ Number(option.additionalPrice) > 0 ? '+' : '' }}{{
                                            Number(option.additionalPrice).toLocaleString() }}원)

                                        </option>
                                    </select>

                                </li>
                            </ul>
                        </div>

                        <!-- 구매 상품 -->
                        <div class="purchase-product">
                            <span>
                                <strong>구매 상품 :</strong>
                                {{ info.packageName }}
                            </span>

                            <div class="quantity-control">
                                <button type="button" @click="fnQuantityChange(-1)">-</button>

                                <input type="number" v-model.number="quantity" min="1" max="99" @input="fnQuantityMax"
                                    @change="fnQuantityCheck">

                                <button type="button" @click="fnQuantityChange(1)">+</button>
                            </div>
                        </div>

                        <!-- 선택한 옵션 (별도 박스) -->
                        <div class="selected-option-box" v-if="packageExtras.length > 0">
                            <strong>선택한 옵션 :</strong>

                            <ul class="selected-option-list" v-if="selectedExtraList.length > 0">
                                <li v-for="e in selectedExtraList" :key="e.packageExtraOptionId">
                                    {{ fnSelectedOptionText(e) }}
                                </li>
                            </ul>

                            <span class="selected-option-empty" v-else>선택한 옵션 없음</span>
                        </div>

                        <div class="purchase-buttons">

                            <button type="button" class="cart-btn" @click="fnAddCart"
                                :disabled="info.packageStatus !== 'SELLING'">
                                장바구니
                            </button>

                            <button type="button" class="buy-btn" :disabled="info.packageStatus !== 'SELLING'"
                                @click="fnBuy">
                                구매하기
                            </button>

                        </div>

                        <div class="purchase-total">

                            <div>
                                <strong>배송비 :</strong>
                                {{ deliveryFee.toLocaleString() }}원(3만원 이상 무료배송)
                            </div>

                            <div v-if="selectedCouponDiscount > 0">
                                <strong>쿠폰 할인 :</strong>
                                <span>-{{ selectedCouponDiscount.toLocaleString() }}원</span>
                            </div>

                            <div class="total-price">
                                <strong>총 금액 :</strong>
                                <span>{{ totalPrice.toLocaleString() }}원</span>
                            </div>

                        </div>

                    </section>

                    <!-- 패키지 상세 탭 -->
                    <section class="detail-section">

                        <div class="detail-tabs">

                            <button type="button" :class="{ active: activeTab === 'description' }"
                                @click="activeTab = 'description'">
                                상품정보
                            </button>

                            <button type="button" :class="{ active: activeTab === 'review' }" @click="fnReviewTab">
                                리뷰
                            </button>

                            <button type="button" :class="{ active: activeTab === 'inquiry' }" @click="fnInqTab">
                                문의
                            </button>

                        </div>

                        <!-- 패키지 상세 설명 -->
                        <div class="detail-content" v-show="activeTab === 'description'">

                            <div v-if="info.packageDescription" class="description-content"
                                v-html="info.packageDescription">
                            </div>

                            <div v-else class="empty-message">
                                등록된 패키지 상세 설명이 없습니다.
                            </div>

                            <!-- 배송 및 교환 안내 -->
                            <section class="delivery-section">

                                <h3>배송/교환/반품 안내</h3>

                                <div class="delivery-table-area">

                                    <h4>배송안내</h4>

                                    <table class="guide-table">
                                        <tbody>
                                            <tr>
                                                <th>택배 배송</th>
                                                <td>
                                                    <strong>3,000원</strong><br>
                                                    배송 기간은 결제 완료 후 영업일 기준으로 안내됩니다.
                                                </td>
                                            </tr>
                                            <tr>
                                                <th>배송 기간</th>
                                                <td>
                                                    상품 준비 및 배송 상황에 따라 배송 기간이 달라질 수 있습니다.
                                                </td>
                                            </tr>
                                        </tbody>
                                    </table>

                                    <h4>반품/교환</h4>

                                    <table class="guide-table">
                                        <tbody>
                                            <tr>
                                                <th>반품 배송비</th>
                                                <td>왕복 배송비 6,000원</td>
                                            </tr>
                                            <tr>
                                                <th>교환 및 반품 안내</th>
                                                <td>
                                                    <ol>
                                                        <li>상품 수령 후 교환 및 반품 가능 여부를 확인해 주세요.</li>
                                                        <li>상품의 사용 흔적이나 훼손이 있는 경우 제한될 수 있습니다.</li>
                                                        <li>단순 변심에 의한 반품은 배송비가 발생할 수 있습니다.</li>
                                                        <li>상품에 문제가 있는 경우 고객센터로 문의해 주세요.</li>
                                                    </ol>
                                                </td>
                                            </tr>
                                        </tbody>
                                    </table>

                                </div>

                            </section>

                        </div>

                        <!-- 리뷰 -->
                        <%@ include file="/WEB-INF/review/review.jsp" %>

                            <!-- 문의 -->
                            <%@ include file="/WEB-INF/productInq/productInq.jsp" %>

                    </section>

                </main>

                <!-- 패키지 조회 전 -->
                <div class="empty-message" v-else-if="isLoading">
                    패키지 정보를 불러오는 중입니다.
                </div>

                <!-- 패키지 조회 실패 -->
                <div class="empty-message" v-else>
                    패키지 정보를 불러올 수 없습니다.
                </div>

                <!-- 쿠폰 선택 모달 -->
                <div class="coupon-modal" v-if="isCouponModalOpen" @click.self="fnCouponModalClose">

                    <div class="coupon-modal-content">

                        <div class="coupon-modal-header">

                            <h3>사용 가능한 쿠폰</h3>

                            <button type="button" @click="fnCouponModalClose">
                                ✕
                            </button>

                        </div>

                        <div class="coupon-list" v-if="couponList.length > 0">

                            <div class="coupon-item" v-for="coupon in couponList" :key="coupon.memberCouponId" :class="{
                        selected: Number(selectedMemberCouponId) === Number(coupon.memberCouponId),
                        disabled: couponDiscount(coupon) <= 0
                    }">

                                <label>

                                    <input type="radio" name="packageCoupon" :value="coupon.memberCouponId"
                                        v-model="selectedMemberCouponId" :disabled="couponDiscount(coupon) <= 0">

                                    <div>

                                        <strong>{{ coupon.couponName }}</strong>

                                        <p>
                                            {{ couponDiscount(coupon).toLocaleString() }}원 할인
                                        </p>

                                        <small>
                                            {{ coupon.discountType === 'RATE'
                                            ? coupon.discountValue + '% 할인'
                                            : Number(coupon.discountValue).toLocaleString() + '원 할인' }}
                                        </small>

                                        <small v-if="couponDiscount(coupon) <= 0">
                                            최소 주문 금액 미달 또는 적용 불가
                                        </small>

                                    </div>

                                </label>

                            </div>

                        </div>

                        <div v-else class="coupon-empty">
                            보유한 쿠폰이 없습니다.
                        </div>

                        <div class="coupon-modal-footer">

                            <button type="button" @click="fnCouponApply">
                                쿠폰 적용
                            </button>

                        </div>

                    </div>

                </div>


                <!-- 멤버십 적립률 안내 모달 -->
                <div class="membership-modal-overlay" v-if="isMembershipGradeOpen" @click.self="fnMembershipModalClose">

                    <div class="membership-modal">

                        <div class="membership-modal-header">
                            <h3>멤버십 포인트 적립 안내</h3>

                            <button type="button" class="membership-modal-close" @click="fnMembershipModalClose">
                                &times;
                            </button>
                        </div>

                        <div v-if="membershipGradeList.length > 0" class="membership-grade-list">

                            <div class="membership-grade-item" v-for="grade in membershipGradeList"
                                :key="grade.gradeId">

                                <span class="membership-grade-name">
                                    {{ grade.gradeName }}
                                </span>

                                <span class="membership-grade-rate">
                                    {{ Number(grade.pointRate) }}% 적립
                                </span>

                            </div>

                        </div>

                        <div v-else class="membership-modal-message">
                            멤버십 등급 정보를 불러오는 중입니다.
                        </div>

                    </div>

                </div>

            </div>

            <!-- 공통 푸터 -->
            <%@ include file="/WEB-INF/common/footer.jsp" %>

    </body>

    </html>

    <script>
        window.contextPath = "${pageContext.request.contextPath}";
    </script>

    <script src="${pageContext.request.contextPath}/js/review/review.js"></script>
    <script src="${pageContext.request.contextPath}/js/productInq/productInq.js"></script>

    <script>
        const app = Vue.createApp({

            mixins: [
                window.reviewMixin,
                window.inquiryMixin
            ],

            data() {
                return {
                    isAdmin: "${sessionScope.sessionRole}" === "ADMIN",
                    isLogin: "${sessionScope.sessionId != null}",

                    packageId: "${packageId}",

                    info: {},

                    selectedImageUrl: "",

                    // 패키지 구성 상품 선택 목록
                    packageItems: [],
                    packageItemOptions: [],

                    // 패키지 추가 옵션 선택 목록
                    packageExtras: [],
                    packageExtraOptions: [],

                    // 구성 상품별 선택한 상품 ID
                    selectedPackageItems: {},

                    // 추가 옵션 그룹별 선택한 옵션 ID ("" = 선택 안 함)
                    selectedPackageExtras: {},

                    quantity: 1,

                    isWished: false,

                    activeTab: "description",

                    isLoading: true,

                    // 쿠폰
                    isCouponModalOpen: false,
                    couponList: [],
                    selectedMemberCouponId: null,


                    // 멤버십 정보
                    memberMembership: null,

                    // 전체 멤버십 등급 목록
                    membershipGradeList: [],

                    // 멤버십 안내 모달
                    isMembershipGradeOpen: false
                };
            },

            computed: {

                // 구성 상품 교체 추가금 (1개 기준)
                itemOptionUnitPrice() {
                    let sum = 0;

                    this.packageItems.forEach(function (item) {
                        let selectedProductId = this.selectedPackageItems[item.packageItemId];

                        let option = this.packageItemOptions.find(function (o) {
                            return o.packageItemId == item.packageItemId
                                && o.optionProductId == selectedProductId;
                        });

                        if (option) {
                            sum += Number(option.additionalPrice || 0);
                        }
                    }, this);

                    return sum;
                },

                // 현재 선택된 추가 옵션 목록 (선택 안 함 제외)
                selectedExtraList() {
                    let list = [];

                    this.packageExtras.forEach(function (extra) {
                        let optionId = this.selectedPackageExtras[extra.packageExtraId];

                        if (optionId === undefined || optionId === null || optionId === "") {
                            return;
                        }

                        let option = this.packageExtraOptions.find(function (o) {
                            return String(o.packageExtraOptionId) === String(optionId);
                        });

                        if (!option) {
                            return;
                        }

                        list.push({
                            packageExtraId: extra.packageExtraId,
                            packageExtraOptionId: option.packageExtraOptionId,
                            extraName: extra.extraName,
                            optionName: option.optionName,
                            additionalPrice: Number(option.additionalPrice || 0)
                        });
                    }, this);

                    return list;
                },

                // 추가 옵션 금액 합계 (1개 기준)
                extraUnitPrice() {
                    return this.selectedExtraList.reduce(function (sum, e) {
                        return sum + e.additionalPrice;
                    }, 0);
                },

                // 상품 금액 (배송비 제외)
                packageAmount() {
                    let unit = Number(this.info.packagePrice || 0)
                        + this.itemOptionUnitPrice
                        + this.extraUnitPrice;

                    return unit * this.quantity;
                },

                // 배송비
                deliveryFee() {
                    return this.packageAmount >= 30000 ? 0 : 3000;
                },

                // 등급 이름
                packageGradeName() {

                    let gradeNameList = {
                        BASIC: "Basic",
                        STANDARD: "Standard",
                        PREMIUM: "Premium",
                        LUXURY: "Luxury"
                    };

                    return gradeNameList[this.info.packageGrade] || "";
                },

                // 현재 적용된 쿠폰
                selectedCoupon() {

                    return this.couponList.find(function (item) {

                        return Number(item.memberCouponId)
                            === Number(this.selectedMemberCouponId);

                    }, this) || null;

                },

                // 선택한 쿠폰 할인 금액
                selectedCouponDiscount() {

                    return this.selectedCoupon
                        ? this.couponDiscount(this.selectedCoupon)
                        : 0;

                },

                // 최종 금액
                totalPrice() {

                    return Math.max(
                        0,
                        this.packageAmount
                        + this.deliveryFee
                        - this.selectedCouponDiscount
                    );

                }

            },

            watch: {
                // 금액이 바뀌어 선택한 쿠폰이 적용 불가가 되면 다시 고름
                packageAmount() {
                    if (this.couponList.length === 0) {
                        return;
                    }

                    if (this.selectedCoupon && this.couponDiscount(this.selectedCoupon) > 0) {
                        return;
                    }

                    this.fnAutoSelectCoupon();
                }
            },

            methods: {

                // 옵션 그룹별 선택 항목
                fnExtraOptions: function (extraId) {
                    return this.packageExtraOptions.filter(function (o) {
                        return String(o.packageExtraId) === String(extraId);
                    });
                },

                // 옵션 표시 문구 (JSP EL 충돌 방지를 위해 + 연결 사용)
                fnExtraOptionText: function (option) {
                    let price = Number(option.additionalPrice || 0);

                    return price > 0
                        ? option.optionName + " (+" + price.toLocaleString() + "원)"
                        : option.optionName + " (추가 금액 없음)";
                },

                // 선택한 옵션 표시 문구 (예: 메시지 카드 (인사 +400원))
                fnSelectedOptionText: function (e) {
                    let price = Number(e.additionalPrice || 0);

                    return price > 0
                        ? e.extraName + " (" + e.optionName + " +" + price.toLocaleString() + "원)"
                        : e.extraName + " (" + e.optionName + ")";
                },

                // 필수 옵션 검증
                fnValidateExtras: function () {
                    for (let i = 0; i < this.packageExtras.length; i++) {
                        let extra = this.packageExtras[i];

                        if (Number(extra.isRequired) === 1
                            && !this.selectedPackageExtras[extra.packageExtraId]) {
                            alert(extra.extraName + " 옵션을 선택해 주세요.");
                            return false;
                        }
                    }

                    return true;
                },

                // 패키지 정보 조회
                fnPackageView: function () {
                    let self = this;

                    let param = {
                        packageId: self.packageId
                    };

                    $.ajax({
                        url: "view.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,
                        success: function (data) {

                            self.info = data.info || {};

                            // 패키지 구성 상품 목록
                            self.packageItems = data.packageItemList || [];

                            // 각 구성 상품의 기본 상품을 최초 선택값으로 설정
                            let selectedItems = {};

                            self.packageItems.forEach(function (item) {
                                selectedItems[item.packageItemId] = item.productId;
                            });

                            self.selectedPackageItems = selectedItems;

                            // 패키지 구성 상품 교체 옵션 목록
                            self.packageItemOptions = data.packageItemOptionList || [];

                            // 패키지 추가 구성 유형 목록
                            self.packageExtras = data.packageExtraList || [];

                            // 패키지 추가 구성 옵션 목록
                            self.packageExtraOptions = data.packageExtraOptionList || [];

                            // 모든 옵션 그룹의 기본값은 "선택 안 함"
                            let selectedExtras = {};

                            self.packageExtras.forEach(function (extra) {
                                selectedExtras[extra.packageExtraId] = "";
                            });

                            self.selectedPackageExtras = selectedExtras;

                            self.selectedImageUrl = self.info.thumbnailUrl || "";

                            self.isLoading = false;

                            // 품절 패키지 안내
                            if (self.info.packageStatus === "SOLD_OUT") {
                                setTimeout(function () {
                                    alert("현재 품절된 패키지입니다.");
                                }, 100);
                            }

                            // 패키지 정보와 기본 옵션 설정이 끝난 후 쿠폰 조회
                            if (self.isLogin === "true") {
                                self.fnCouponLoad();
                            }

                        },
                        error: function (xhr) {

                            console.log(xhr.responseText);

                            self.isLoading = false;

                            alert("패키지 정보를 불러오지 못했습니다.");

                        }
                    });
                },

                // 수량 변경 (+, - 버튼)
                fnQuantityChange: function (amount) {

                    let nextQuantity = (Number(this.quantity) || 1) + amount;

                    if (nextQuantity < 1) {
                        return;
                    }

                    if (nextQuantity > 99) {
                        alert("최대 99개까지 구매할 수 있습니다.");
                        return;
                    }

                    this.quantity = nextQuantity;

                },

                // 입력 중에는 99 초과만 조용히 보정 (alert 없이)
                fnQuantityMax: function () {

                    if (this.quantity > 99) {
                        this.quantity = 99;
                    }

                },

                // 수량 직접 입력 확인 (입력 완료 시)
                fnQuantityCheck: function () {

                    let q = parseInt(this.quantity, 10);

                    if (isNaN(q) || q < 1) {
                        this.quantity = 1;
                        return;
                    }

                    if (q > 99) {
                        alert("최대 99개까지 구매할 수 있습니다.");
                        q = 99;
                    }

                    this.quantity = q;

                },

                // 찜하기 및 찜 해제
                fnWishToggle: function () {
                    let self = this;

                    let param = {
                        packageId: self.packageId
                    };

                    $.ajax({
                        url: "/wishlist/toggle.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,
                        success: function (data) {

                            if (data.result == "success") {
                                self.isWished = data.wished;
                                alert(data.message);
                            } else {
                                alert(data.message);
                            }

                        },
                        error: function (xhr) {
                            alert(JSON.parse(xhr.responseText).message);
                        }
                    });
                },

                // 장바구니 담기
                fnAddCart: function () {
                    let self = this;

                    // 필수 옵션 검증
                    if (!self.fnValidateExtras()) {
                        return;
                    }

                    // 패키지 구성 상품 선택 정보
                    let packageItems = self.packageItems.map(function (item) {
                        return {
                            packageItemId: item.packageItemId,
                            selectedProductId: self.selectedPackageItems[item.packageItemId]
                        };
                    });

                    // 패키지 추가 옵션 선택 정보 (선택 안 함 제외)
                    let packageExtras = self.selectedExtraList.map(function (e) {
                        return {
                            packageExtraId: e.packageExtraId,
                            packageExtraOptionId: e.packageExtraOptionId
                        };
                    });

                    // 서버 전송 데이터
                    let param = {
                        packageId: self.packageId,
                        quantity: self.quantity,
                        packageItems: packageItems,
                        packageExtras: packageExtras
                    };

                    $.ajax({
                        url: "${pageContext.request.contextPath}/cart/add-json.dox",
                        dataType: "json",
                        type: "POST",
                        contentType: "application/json",
                        data: JSON.stringify(param),
                        success: function (data) {

                            if (data.result === "success") {
                                if (confirm((data.message || "장바구니에 패키지가 담겼습니다.") + "\n장바구니로 이동하시겠습니까?")) {
                                    location.href = "${pageContext.request.contextPath}/cart/list.do";
                                }
                            } else {
                                alert(data.message || "장바구니 담기에 실패했습니다.");

                                if (data.message && data.message.indexOf("로그인") !== -1) {
                                    location.href = "${pageContext.request.contextPath}/member/login.do";
                                }
                            }

                        },
                        error: function (xhr) {

                            if (xhr.status === 401) {
                                alert("로그인이 필요한 서비스입니다.");
                                location.href = "${pageContext.request.contextPath}/member/login.do";
                            } else {
                                alert("장바구니 담기 중 오류가 발생했습니다.");
                            }

                        }
                    });
                },

                // 구매하기
                fnBuy: function () {

                    let self = this;

                    // 필수 옵션 검증 (confirm보다 먼저)
                    if (!self.fnValidateExtras()) {
                        return;
                    }

                    if (!confirm("패키지를 구매하시겠습니까?")) {
                        return;
                    }

                    $.ajax({
                        url: "${pageContext.request.contextPath}/order/direct-buy-json.dox",
                        type: "POST",
                        contentType: "application/json",
                        data: JSON.stringify({
                            packageId: self.packageId,
                            quantity: self.quantity,

                            // 선택한 쿠폰 ID
                            memberCouponId: self.selectedMemberCouponId || null,

                            packageItems: self.packageItems.map(function (item) {
                                return {
                                    packageItemId: item.packageItemId,
                                    selectedProductId: self.selectedPackageItems[item.packageItemId]
                                };
                            }),

                            // 실제 선택된 추가 옵션만 전송
                            packageExtras: self.selectedExtraList.map(function (e) {
                                return {
                                    packageExtraId: e.packageExtraId,
                                    packageExtraOptionId: e.packageExtraOptionId
                                };
                            })
                        }),
                        dataType: "json",
                        success: function (data) {

                            if (data.result === "success") {
                                location.href = "${pageContext.request.contextPath}/order/checkout.do";
                            } else {
                                alert(data.message || "바로 구매 요청에 실패했습니다.");
                            }

                        },
                        error: function (xhr) {
                            alert(JSON.parse(xhr.responseText).message);
                        }
                    });

                },

                // 기존 찜 여부 조회
                fnWishCheck: function () {
                    let self = this;

                    let param = {
                        packageId: self.packageId
                    };

                    $.ajax({
                        url: "/wishlist/check.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,
                        success: function (data) {

                            if (data.result == "success") {
                                self.isWished = data.wished;
                            }

                        },
                        error: function (xhr) {
                            alert(JSON.parse(xhr.responseText).message);
                        }
                    });
                },

                // 현재 로그인 회원의 멤버십 정보 조회
                fnGetMyMembership: function () {
                    let self = this;

                    $.ajax({
                        url: window.contextPath + "/member/myinfo.dox",
                        type: "POST",
                        dataType: "json",
                        success: function (data) {

                            if (data.result === "success" && data.gradeInfo) {
                                self.memberMembership = data.gradeInfo;
                            }

                        },
                        error: function (xhr) {
                            console.log(xhr.responseText);
                        }
                    });
                },

                // 전체 멤버십 등급 목록 조회
                fnMembershipGradeList: function () {
                    let self = this;

                    $.ajax({
                        url: window.contextPath + "/member/membershipGradeList.dox",
                        type: "POST",
                        dataType: "json",
                        success: function (data) {

                            if (data.result === "success") {
                                self.membershipGradeList = data.list || [];
                            }

                        },
                        error: function (xhr) {
                            console.log(xhr.responseText);
                        }
                    });
                },

                // 멤버십 안내 모달 열기
                fnMembershipModalOpen: function () {
                    this.isMembershipGradeOpen = true;
                },

                // 멤버십 안내 모달 닫기
                fnMembershipModalClose: function () {
                    this.isMembershipGradeOpen = false;
                },

                // 쿠폰 최초 조회 및 자동 적용
                fnCouponLoad: function () {

                    let self = this;

                    $.ajax({

                        url: window.contextPath + "/coupon/product/available.dox",
                        type: "POST",
                        dataType: "json",

                        success: function (data) {

                            if (data.result !== "success") {

                                console.log(data.message || "쿠폰 조회 실패");

                                return;

                            }

                            self.couponList = data.list || [];

                            self.fnAutoSelectCoupon();

                        },

                        error: function (xhr) {

                            console.log(xhr.responseText);

                        }

                    });

                },

                // 할인 금액이 가장 큰 쿠폰 자동 선택
                fnAutoSelectCoupon: function () {

                    let self = this;

                    if (self.couponList.length === 0) {

                        self.selectedMemberCouponId = null;

                        return;

                    }

                    // 현재 금액에 적용 가능한 쿠폰
                    let availableCoupons = self.couponList.filter(function (coupon) {

                        return self.couponDiscount(coupon) > 0;

                    });

                    // 할인 금액이 큰 순서대로 정렬
                    availableCoupons.sort(function (a, b) {

                        return self.couponDiscount(b)
                            - self.couponDiscount(a);

                    });

                    self.selectedMemberCouponId =
                        availableCoupons.length > 0
                            ? availableCoupons[0].memberCouponId
                            : null;

                },

                // 쿠폰 할인 금액 계산
                couponDiscount: function (coupon) {

                    let amount = this.packageAmount;

                    // 최소 주문 금액 확인
                    if (amount < Number(coupon.minimumOrderAmount || 0)) {
                        return 0;
                    }

                    let discount = 0;

                    // 정액 할인
                    if (coupon.discountType === "FIXED") {

                        discount = Number(coupon.discountValue || 0);

                    }

                    // 정률 할인
                    else if (coupon.discountType === "RATE") {

                        discount = Math.floor(
                            amount * Number(coupon.discountValue || 0) / 100
                        );

                        let maxDiscount =
                            Number(coupon.maximumDiscountAmount || 0);

                        if (maxDiscount > 0) {

                            discount = Math.min(discount, maxDiscount);

                        }

                    }

                    // 상품 금액보다 큰 할인은 적용하지 않도록 제한
                    return Math.min(discount, amount);

                },

                // 쿠폰 모달 열기
                fnCouponModalOpen: function () {

                    if (this.isLogin !== "true") {

                        alert("로그인이 필요합니다.");

                        return;

                    }

                    if (this.couponList.length === 0) {

                        alert("보유한 쿠폰이 없습니다.");

                        return;

                    }

                    this.isCouponModalOpen = true;

                },

                // 쿠폰 모달 닫기
                fnCouponModalClose: function () {

                    this.isCouponModalOpen = false;

                },

                // 쿠폰 적용
                fnCouponApply: function () {

                    this.isCouponModalOpen = false;

                }

            },

            mounted() {

                let self = this;

                self.fnPackageView();

                self.isLogin === "true" ? self.fnWishCheck() : null;

                // 전체 등급 적립률 조회
                self.fnMembershipGradeList();

                // 로그인 회원의 현재 적립률 조회
                if (self.isLogin === "true") {
                    self.fnGetMyMembership();
                }

            }

        });

        app.mount("#app");
    </script>