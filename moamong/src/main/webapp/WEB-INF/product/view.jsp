<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>모아몽</title>

        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>

        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
        <script src="/js/page-change.js"></script>

        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/product/view.css?v=2">
    </head>

    <body>

        <%@ include file="/WEB-INF/common/header.jsp" %>

            <div id="app">

                <main class="product-container" v-if="info.productName">

                    <section class="product-heading">
                        <h2>{{ info.productName }}</h2>

                        <div class="category-menu">
                            <button type="button" class="active">액세서리</button>
                            <button type="button">생활용품</button>
                            <button type="button">패션</button>
                            <button type="button">소품</button>
                            <button type="button">푸드</button>
                        </div>
                    </section>

                    <section class="product-main">

                        <div class="product-gallery">
                            <div class="main-image">
                                <img v-if="selectedImageUrl" :src="selectedImageUrl" :alt="info.productName"
                                    :class="{ 'sold-out-product': info.productStatus === 'SOLD_OUT' }">

                                <div v-else class="empty-image">
                                    등록된 상품 이미지가 없습니다.
                                </div>

                                <img v-if="info.productStatus === 'SOLD_OUT'" class="sold-out-image"
                                    src="${pageContext.request.contextPath}/resources/upload/common/soldout.png"
                                    alt="품절">
                            </div>
                        </div>

                        <div class="product-info">

                            <div class="product-title-area">
                                <div>
                                    <h2>{{ info.productName }}</h2>
                                    <p class="product-category">모아몽 상품 · 특별한 순간을 위한 선물</p>
                                </div>

                                <button type="button" class="wish-btn" :class="{ active: isWished }"
                                    @click="fnWishToggle" :title="isWished ? '찜 해제' : '찜하기'">
                                    {{ isWished ? '♥' : '♡' }}
                                </button>
                            </div>

                            <p class="product-price">
                                {{ Number(info.price || 0).toLocaleString() }}원
                            </p>

                            <div class="product-benefit">

                                <div class="info-line">
                                    <strong>쿠폰</strong>

                                    <span>
                                        {{ selectedCoupon ? selectedCoupon.couponName : '적용된 쿠폰 없음' }}
                                    </span>

                                    <span class="info-guide coupon-guide" @click="fnCouponModalOpen">
                                        쿠폰 보기
                                    </span>
                                </div>

                                <div class="info-line">
                                    <strong>적립</strong>

                                    <span v-if="isLogin === 'true' && memberMembership">
                                        {{memberMembership.gradeName}}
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
                            <div class="product-option-area" v-if="productExtras.length > 0">

                                <div class="option-row" v-for="extra in productExtras" :key="extra.productExtraId">

                                    <label>{{ extra.extraName }}</label>

                                    <select v-model="selectedProductExtras[extra.productExtraId]">
                                        <option value="">선택 안 함</option>

                                        <option v-for="option in fnExtraOptions(extra.productExtraId)"
                                            :key="option.productExtraOptionId" :value="option.productExtraOptionId">
                                            {{ fnExtraOptionText(option) }}
                                        </option>
                                    </select>

                                </div>

                            </div>

                        </div>

                    </section>

                    <section class="purchase-section">

                        <!-- 구매 상품 -->
                        <div class="purchase-product">
                            <span>
                                <strong>구매 상품 :</strong> {{ info.productName }}
                            </span>

                            <div class="quantity-control">
                                <button type="button" @click="fnQuantityChange(-1)">-</button>

                                <input type="number" v-model.number="quantity" min="1" :max="maxQuantity"
                                    @input="fnQuantityMax" @change="fnQuantityCheck">

                                <button type="button" @click="fnQuantityChange(1)">+</button>
                            </div>
                        </div>

                        <!-- 선택한 옵션 (별도 박스) -->
                        <div class="selected-option-box" v-if="productExtras.length > 0">
                            <strong>선택한 옵션 :</strong>

                            <ul class="selected-option-list" v-if="selectedExtraList.length > 0">
                                <li v-for="e in selectedExtraList" :key="e.productExtraOptionId">
                                    {{ fnSelectedOptionText(e) }}
                                </li>
                            </ul>

                            <span class="selected-option-empty" v-else>선택한 옵션 없음</span>
                        </div>

                        <div class="purchase-buttons">

                            <button type="button" class="cart-btn" @click="fnAddCart"
                                :disabled="info.productStatus !== 'SELLING' || Number(info.stockQuantity) <= 0">
                                장바구니
                            </button>

                            <button type="button" class="buy-btn"
                                :disabled="info.productStatus !== 'SELLING' || Number(info.stockQuantity) <= 0"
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

                        <div class="detail-content" v-show="activeTab === 'description'">

                            <div v-if="info.productDescription" class="description-content"
                                v-html="info.productDescription">
                            </div>

                            <div v-else class="empty-message">
                                등록된 상품 상세 설명이 없습니다.
                            </div>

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

                        <%@ include file="/WEB-INF/review/review.jsp" %>
                            <%@ include file="/WEB-INF/productInq/productInq.jsp" %>

                    </section>

                </main>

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

                                    <input type="radio" name="productCoupon" :value="coupon.memberCouponId"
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

                <!-- 멤버십 포인트 안내 모달 -->
                <div class="membership-modal" v-if="isMembershipGradeOpen" @click.self="fnMembershipModalClose">

                    <div class="membership-modal-content">

                        <div class="membership-modal-header">
                            <h3>멤버십 등급별 포인트 적립률</h3>

                            <button type="button" @click="fnMembershipModalClose">
                                ✕
                            </button>
                        </div>

                        <div class="membership-modal-body">

                            <div v-if="membershipGradeList.length > 0" class="membership-point-list">

                                <div v-for="grade in membershipGradeList" :key="grade.gradeId"
                                    class="membership-point-item">

                                    <strong>{{ grade.gradeName }}</strong>

                                    <span>
                                        {{ Number(grade.pointRate).toFixed(2) }}% 적립
                                    </span>

                                </div>

                            </div>

                            <div v-else class="membership-point-empty">
                                적립률 정보를 불러올 수 없습니다.
                            </div>

                            <p class="membership-modal-notice">
                                멤버십 등급에 따라 상품 구매 금액의 일정 비율이 포인트로 적립됩니다.
                            </p>

                        </div>

                    </div>

                </div>

                <div class="empty-message" v-if="isLoading">
                    상품 정보를 불러오는 중입니다.
                </div>

                <div class="empty-message" v-else-if="!info.productName">
                    상품 정보를 불러올 수 없습니다.
                </div>

            </div>

            <%@ include file="/WEB-INF/common/footer.jsp" %>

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

                                productId: "${productId}",

                                info: {},
                                thumbnailUrl: "",
                                detailImageList: [],
                                selectedImageUrl: "",

                                // 추가 옵션 그룹 / 선택 항목 (관리자 등록 옵션)
                                productExtras: [],
                                productExtraOptions: [],

                                // 옵션 그룹별 선택한 항목 ID ("" = 선택 안 함)
                                selectedProductExtras: {},

                                quantity: 1,

                                isWished: false,
                                activeTab: "description",
                                isLoading: true,

                                // 쿠폰
                                isCouponModalOpen: false,
                                couponList: [],
                                selectedMemberCouponId: null,

                                // 멤버십
                                membershipGradeList: [],
                                isMembershipGradeOpen: false,
                                memberMembership: null,
                            };
                        },

                        computed: {

                            // 최대 구매 가능 수량 (재고와 99 중 작은 값)
                            maxQuantity() {
                                let stock = Number(this.info.stockQuantity) || 0;

                                return Math.min(99, stock);
                            },

                            // 현재 선택된 추가 옵션 목록 (선택 안 함 제외)
                            selectedExtraList() {
                                let list = [];

                                this.productExtras.forEach(function (extra) {
                                    let optionId = this.selectedProductExtras[extra.productExtraId];

                                    if (optionId === undefined || optionId === null || optionId === "") {
                                        return;
                                    }

                                    let option = this.productExtraOptions.find(function (o) {
                                        return String(o.productExtraOptionId) === String(optionId);
                                    });

                                    if (!option) {
                                        return;
                                    }

                                    list.push({
                                        productExtraId: extra.productExtraId,
                                        productExtraOptionId: option.productExtraOptionId,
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
                            productAmount() {
                                let unit = Number(this.info.price || 0) + this.extraUnitPrice;

                                return unit * this.quantity;
                            },

                            // 배송비
                            deliveryFee() {
                                return this.productAmount >= 30000 ? 0 : 3000;
                            },

                            // 선택한 쿠폰 할인 금액
                            selectedCouponDiscount() {
                                let coupon = this.couponList.find(function (item) {
                                    return Number(item.memberCouponId) === Number(this.selectedMemberCouponId);
                                }, this);

                                return coupon ? this.couponDiscount(coupon) : 0;
                            },

                            // 최종 금액
                            totalPrice() {
                                return Math.max(
                                    0,
                                    this.productAmount + this.deliveryFee - this.selectedCouponDiscount
                                );
                            },

                            // 현재 적용된 쿠폰
                            selectedCoupon() {
                                return this.couponList.find(function (item) {
                                    return Number(item.memberCouponId) === Number(this.selectedMemberCouponId);
                                }, this) || null;
                            }

                        },

                        watch: {
                            // 금액이 바뀌어 선택한 쿠폰이 적용 불가가 되면 다시 고름
                            productAmount() {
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
                                return this.productExtraOptions.filter(function (o) {
                                    return String(o.productExtraId) === String(extraId);
                                });
                            },

                            // 선택창 표시 문구 (JSP EL 충돌 방지를 위해 + 연결 사용)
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
                                for (let i = 0; i < this.productExtras.length; i++) {
                                    let extra = this.productExtras[i];

                                    if (Number(extra.isRequired) === 1
                                        && !this.selectedProductExtras[extra.productExtraId]) {
                                        alert(extra.extraName + " 옵션을 선택해 주세요.");
                                        return false;
                                    }
                                }

                                return true;
                            },

                            // 서버로 보낼 선택 옵션 ID 목록 (JSON 문자열)
                            fnSelectedOptionIdJson: function () {
                                return JSON.stringify(
                                    this.selectedExtraList.map(function (e) {
                                        return e.productExtraOptionId;
                                    })
                                );
                            },

                            // 상품 정보 조회
                            fnProductView: function () {
                                let self = this;

                                $.ajax({
                                    url: "view.dox",
                                    dataType: "json",
                                    type: "POST",
                                    data: {
                                        productId: self.productId
                                    },

                                    success: function (data) {
                                        self.info = data.info || {};

                                        // 추가 옵션 그룹 / 선택 항목
                                        self.productExtras =
                                            data.productExtraList
                                            || (data.info && data.info.productExtraList)
                                            || [];

                                        self.productExtraOptions =
                                            data.productExtraOptionList
                                            || (data.info && data.info.productExtraOptionList)
                                            || [];

                                        // 모든 옵션 그룹의 기본값은 "선택 안 함"
                                        let selectedExtras = {};

                                        self.productExtras.forEach(function (extra) {
                                            selectedExtras[extra.productExtraId] = "";
                                        });

                                        self.selectedProductExtras = selectedExtras;

                                        if (self.info.productStatus === "SOLD_OUT") {
                                            setTimeout(function () {
                                                alert("현재 품절된 상품입니다.");
                                            }, 100);
                                        }

                                        let imageList = self.info.productImageList || [];

                                        let thumbnail = imageList.find(function (image) {
                                            return image.imageType === "THUMBNAIL";
                                        });

                                        self.detailImageList = imageList.filter(function (image) {
                                            return image.imageType === "DETAIL";
                                        });

                                        self.thumbnailUrl = thumbnail ? thumbnail.imageUrl : "";
                                        self.selectedImageUrl = self.thumbnailUrl;

                                        self.isLoading = false;

                                        if (self.isLogin === "true") {
                                            self.fnCouponLoad();
                                        }
                                    },

                                    error: function (xhr) {
                                        console.log(xhr.responseText);
                                        self.isLoading = false;
                                        alert("상품 정보를 불러오지 못했습니다.");
                                    }
                                });
                            },

                            // 이미지 선택
                            fnSelectImage: function (imageUrl) {
                                this.selectedImageUrl = imageUrl;
                            },

                            // 수량 변경 (+, - 버튼)
                            fnQuantityChange: function (amount) {
                                let nextQuantity = (Number(this.quantity) || 1) + amount;

                                if (nextQuantity < 1) {
                                    return;
                                }

                                if (nextQuantity > this.maxQuantity) {
                                    alert(this.maxQuantity < 99
                                        ? "재고 수량을 초과할 수 없습니다."
                                        : "최대 99개까지 구매할 수 있습니다.");
                                    return;
                                }

                                this.quantity = nextQuantity;
                            },

                            // 입력 중에는 상한 초과만 조용히 보정 (alert 없이)
                            fnQuantityMax: function () {
                                if (this.quantity > this.maxQuantity) {
                                    this.quantity = this.maxQuantity;
                                }
                            },

                            // 수량 직접 입력 확인 (입력 완료 시)
                            fnQuantityCheck: function () {
                                let q = parseInt(this.quantity, 10);

                                if (isNaN(q) || q < 1) {
                                    this.quantity = 1;
                                    return;
                                }

                                if (q > this.maxQuantity) {
                                    alert(this.maxQuantity < 99
                                        ? "재고 수량을 초과할 수 없습니다."
                                        : "최대 99개까지 구매할 수 있습니다.");
                                    q = this.maxQuantity;
                                }

                                this.quantity = q;
                            },

                            // 찜하기 및 찜 해제
                            fnWishToggle: function () {
                                let self = this;

                                $.ajax({
                                    url: "/wishlist/toggle.dox",
                                    dataType: "json",
                                    type: "POST",
                                    data: {
                                        productId: self.productId
                                    },

                                    success: function (data) {
                                        if (data.result === "success") {
                                            self.isWished = data.wished;
                                            alert(data.message);
                                        } else {
                                            alert(data.message);
                                        }
                                    },

                                    error: function (xhr) {
                                        alert(xhr.responseText);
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

                                $.ajax({
                                    url: "${pageContext.request.contextPath}/cart/add.dox",
                                    dataType: "json",
                                    type: "POST",
                                    data: {
                                        productId: self.productId,
                                        quantity: self.quantity,

                                        // 선택한 추가 옵션 항목 ID 목록 (JSON 문자열)
                                        productExtraOptionIdList: self.fnSelectedOptionIdJson()
                                    },

                                    success: function (data) {
                                        if (data.result === "success") {
                                            if (confirm((data.message || "장바구니에 상품이 담겼습니다.") + "\n장바구니로 이동하시겠습니까?")) {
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

                                if (!confirm("상품을 구매하시겠습니까?")) {
                                    return;
                                }

                                $.ajax({
                                    url: "${pageContext.request.contextPath}/order/direct-buy.dox",
                                    type: "POST",
                                    data: {
                                        productId: self.productId,
                                        quantity: self.quantity,

                                        // 선택한 추가 옵션 항목 ID 목록 (JSON 문자열)
                                        productExtraOptionIdList: self.fnSelectedOptionIdJson(),

                                        memberCouponId: self.selectedMemberCouponId || ""
                                    },
                                    dataType: "json",

                                    success: function (data) {
                                        if (data.result === "success") {
                                            location.href = "${pageContext.request.contextPath}/order/checkout.do";
                                        } else {
                                            alert(data.message || "바로 구매 요청에 실패했습니다.");
                                        }
                                    },

                                    error: function (xhr) {
                                        alert(xhr.responseText);
                                    }
                                });
                            },

                            // 기존 찜 여부 조회
                            fnWishCheck: function () {
                                let self = this;

                                $.ajax({
                                    url: "/wishlist/check.dox",
                                    dataType: "json",
                                    type: "POST",
                                    data: {
                                        productId: self.productId
                                    },

                                    success: function (data) {
                                        if (data.result === "success") {
                                            self.isWished = data.wished;
                                        }
                                    },

                                    error: function (xhr) {
                                        alert(xhr.responseText);
                                    }
                                });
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

                                let availableCoupons = self.couponList.filter(function (coupon) {
                                    return self.couponDiscount(coupon) > 0;
                                });

                                availableCoupons.sort(function (a, b) {
                                    return self.couponDiscount(b) - self.couponDiscount(a);
                                });

                                self.selectedMemberCouponId = availableCoupons.length > 0
                                    ? availableCoupons[0].memberCouponId
                                    : null;
                            },

                            // 쿠폰 할인 금액 계산
                            couponDiscount: function (coupon) {
                                let amount = this.productAmount;

                                if (amount < Number(coupon.minimumOrderAmount || 0)) {
                                    return 0;
                                }

                                let discount = 0;

                                if (coupon.discountType === "FIXED") {
                                    discount = Number(coupon.discountValue || 0);

                                } else if (coupon.discountType === "RATE") {
                                    discount = Math.floor(
                                        amount * Number(coupon.discountValue || 0) / 100
                                    );

                                    let maxDiscount = Number(coupon.maximumDiscountAmount || 0);

                                    if (maxDiscount > 0) {
                                        discount = Math.min(discount, maxDiscount);
                                    }
                                }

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
                            },

                            // 멤버십 등급 목록 조회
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

                            // 멤버십 모달 열기
                            fnMembershipModalOpen: function () {
                                this.isMembershipGradeOpen = true;
                            },

                            // 멤버십 모달 닫기
                            fnMembershipModalClose: function () {
                                this.isMembershipGradeOpen = false;
                            },

                            // 로그인 회원의 멤버십 등급 조회
                            fnMyMembershipGrade: function () {
                                let self = this;

                                $.ajax({
                                    url: window.contextPath + "/member/myMembershipGrade.dox",
                                    type: "POST",
                                    dataType: "json",

                                    success: function (data) {
                                        if (data.result === "success") {
                                            self.memberMembership = data.membershipGrade;
                                        } else {
                                            self.memberMembership = null;
                                            console.log(data.message || "멤버십 등급 조회 실패");
                                        }
                                    },

                                    error: function (xhr) {
                                        console.log(xhr.responseText);
                                    }
                                });
                            },

                        },

                        mounted() {
                            this.fnProductView();
                            this.fnMembershipGradeList();

                            if (this.isLogin === "true") {
                                this.fnWishCheck();
                                this.fnMyMembershipGrade();
                            }
                        }

                    });

                    app.mount("#app");
                </script>

    </body>

    </html>