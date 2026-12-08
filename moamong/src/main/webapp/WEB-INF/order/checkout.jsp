<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>모아몽 - 주문서 작성</title>
        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
        <script src="/js/page-change.js"></script>
        <script src="https://t1.daumcdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js"></script>
        <script src="https://cdn.iamport.kr/v1/iamport.js"></script>
        <script src="https://js.tosspayments.com/v2/standard"></script>

        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/sidebar.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/order/shop.css">
    </head>

    <body>
        <%@ include file="/WEB-INF/common/header.jsp" %>

            <main id="app" class="shop-wrap">
                <div class="shop-head">
                    <h2>주문 / 결제</h2>
                    <div class="shop-steps">01 장바구니 &gt; <strong>02 주문/결제</strong> &gt; 03 주문완료</div>
                </div>

                <div class="shop-grid">

                    <!-- 좌측: 배송지 정보 + 주문 상품 목록 -->
                    <div>

                        <!-- 1. 배송지 정보 -->
                        <div class="shop-card">
                            <div
                                style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px;">
                                <h3 style="font-size:16px; font-weight:700; color:#765a36;">1. 배송지 정보</h3>
                                <div style="display:flex; gap:6px;">
                                    <button v-if="addressList.length > 0" type="button" class="shop-btn"
                                        @click="showAddrModal = true">배송지 목록 선택</button>
                                    <button type="button" class="shop-btn" @click="fnGoAddress">배송지 관리</button>
                                </div>
                            </div>

                            <div
                                style="display:grid; grid-template-columns:110px 1fr; gap:10px 12px; align-items:center; font-size:13px;">

                                <label style="font-weight:600; color:#5c5346;">수령인 이름 *</label>
                                <input type="text" class="shop-input" v-model="delivery.recipientName"
                                    placeholder="수령인 이름">

                                <label style="font-weight:600; color:#5c5346;">연락처 *</label>
                                <input type="text" class="shop-input" v-model="delivery.recipientPhone"
                                    placeholder="010-0000-0000">

                                <label style="font-weight:600; color:#5c5346;">우편번호 *</label>
                                <div style="display:flex; gap:8px;">
                                    <input type="text" class="shop-input" v-model="delivery.postalCode"
                                        style="max-width:140px; background:#f0e8da;" readonly>
                                    <button type="button" class="shop-btn" @click="fnSearchPostcode">우편번호 검색</button>
                                </div>

                                <label style="font-weight:600; color:#5c5346;">기본 주소 *</label>
                                <input type="text" class="shop-input" v-model="delivery.addressDefault"
                                    style="background:#f0e8da;" readonly>

                                <label style="font-weight:600; color:#5c5346;">상세 주소</label>
                                <input type="text" class="shop-input" v-model="delivery.addressDetail"
                                    placeholder="동/호수 등 상세 주소">

                                <label style="font-weight:600; color:#5c5346;">배송 요청사항</label>
                                <div>
                                    <select class="shop-input" v-model="memoPreset" @change="fnChangeMemoPreset">
                                        <option value="">배송 시 요청사항을 선택해주세요 (선택)</option>
                                        <option value="부재 시 문 앞에 놓아주세요.">부재 시 문 앞에 놓아주세요.</option>
                                        <option value="배송 전 미리 연락 부탁드립니다.">배송 전 미리 연락 부탁드립니다.</option>
                                        <option value="부재 시 경비실에 맡겨주세요.">부재 시 경비실에 맡겨주세요.</option>
                                        <option value="파손에 주의해서 안전하게 배송해주세요.">파손에 주의해서 안전하게 배송해주세요.</option>
                                        <option value="DIRECT">직접 입력</option>
                                    </select>

                                    <input v-if="memoPreset === 'DIRECT'" type="text" class="shop-input"
                                        style="margin-top:8px;" v-model="delivery.deliveryMemo" maxlength="100"
                                        placeholder="배송 요청사항을 직접 입력해주세요 (최대 100자)">

                                    <div v-if="lastSavedMemo && delivery.deliveryMemo !== lastSavedMemo"
                                        style="margin-top:6px;">
                                        <button type="button" class="shop-btn" style="font-size:11px; padding:4px 10px;"
                                            @click="fnApplyLastMemo">
                                            최근 요청사항 불러오기: "{{ lastSavedMemo }}"
                                        </button>
                                    </div>
                                </div>
                            </div>
                        </div>

                        <!-- 1-2. 선물 메시지 카드 문구 -->
                        <div class="shop-card">
                            <div
                                style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
                                <h3 style="font-size:16px; font-weight:700; color:#765a36;">
                                    💌 선물 메시지 카드 문구
                                    <span style="font-weight:400; font-size:12px; color:#85817b;">(선택)</span>
                                </h3>
                                <span style="font-size:11px; color:#b85c38;">
                                    * 결제 완료 후 문구 수정 불가 (취소 후 재주문 필요)
                                </span>
                            </div>

                            <textarea class="shop-input" v-model="giftCardMessage" maxlength="100" rows="2"
                                style="resize:none; line-height:1.5;"
                                placeholder="받는 분께 전할 따뜻한 메시지 카드 문구를 입력해주세요. (최대 100자, 기프트 박스에 동봉)"></textarea>

                            <div style="text-align:right; font-size:11px; color:#85817b; margin-top:4px;">
                                {{ (giftCardMessage || '').length }} / 100자
                            </div>
                        </div>

                        <!-- 2. 주문 상품 -->
                        <div class="shop-card">
                            <h3 style="font-size:16px; font-weight:700; color:#765a36; margin-bottom:14px;">
                                2. 주문 상품 ({{ items.length }}건)
                            </h3>

                            <div v-for="item in items" :key="item.cartItemId"
                                style="padding:12px 0; border-top:1px solid #e3d6c1;">

                                <div style="display:flex; align-items:center; gap:12px;">
                                    <img class="shop-thumb" style="width:64px; height:64px;"
                                        :src="(item.thumbnailUrl && item.thumbnailUrl.trim()) ? item.thumbnailUrl : defaultThumb"
                                        @error="fnImgError">

                                    <div style="flex:1;">
                                        <span class="shop-badge">
                                            {{ item.itemType === 'PRODUCT' ? '단품' : '패키지' }}
                                        </span>
                                        <strong style="font-size:14px;">{{ item.itemName }}</strong>
                                        <div style="font-size:13px; color:#85817b; margin-top:3px;">
                                            {{ Number(item.unitPrice).toLocaleString() }}원 × {{ item.quantity }}개
                                        </div>
                                    </div>

                                    <strong style="font-size:15px;">
                                        {{ Number(item.lineAmount).toLocaleString() }}원
                                    </strong>

                                    <button type="button" style="color:#9a8f80;"
                                        @click="fnRemoveCheckoutItem(item.cartItemId)" title="제외">✕</button>
                                </div>

                                <!-- 단품 추가 옵션 -->
                                <div v-if="item.itemType === 'PRODUCT' && item.productExtras && item.productExtras.length > 0"
                                    class="shop-option-box">

                                    <div v-for="pe in item.productExtras" :key="pe.cartProductExtraId">
                                        • [{{ pe.extraName }}] {{ pe.optionName }}

                                        <span v-if="Number(pe.additionalPrice) > 0">
                                            (+{{ Number(pe.additionalPrice).toLocaleString() }}원)
                                        </span>
                                    </div>
                                </div>

                                <!-- 패키지 구성 및 추가 옵션 -->
                                <div v-if="item.itemType === 'PACKAGE'" class="shop-option-box">
                                    <div v-for="pi in item.packageItems" :key="pi.cartPackageItemId">
                                        • [{{ pi.itemRole }}] {{ pi.selectedProductName }} (x{{ pi.itemQuantity }})

                                        <span v-if="pi.additionalPrice > 0">
                                            (+{{ Number(pi.additionalPrice).toLocaleString() }}원)
                                        </span>
                                    </div>

                                    <div v-for="pe in item.packageExtras" :key="pe.cartPackageExtraId">
                                        • [추가옵션] {{ pe.extraName }}: {{ pe.optionName }}

                                        <span v-if="pe.additionalPrice > 0">
                                            (+{{ Number(pe.additionalPrice).toLocaleString() }}원)
                                        </span>

                                        <div v-if="pe.extraType === 'CARD'" style="margin-top:6px;">
                                            <div style="font-weight:600; color:#765a36; margin-bottom:4px;">
                                                ✉️ 카드 메시지 입력 (선택)
                                            </div>
                                            <input type="text" class="shop-input"
                                                v-model="extraValues[pe.cartPackageExtraId]" maxlength="500"
                                                placeholder="동봉할 카드 문구를 입력해주세요">
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>

                    <!-- 우측: 최종 결제 금액 요약 -->
                    <aside class="summary-panel">
                        <h3>최종 결제 금액</h3>

                        <div class="summary-row">
                            <span>기본 상품 금액</span>
                            <span>{{ totalProductAmount.toLocaleString() }}원</span>
                        </div>

                        <div class="summary-row">
                            <span>옵션 추가 금액</span>
                            <span>+ {{ totalAdditionalAmount.toLocaleString() }}원</span>
                        </div>

                        <div class="summary-row">
                            <span>배송비 (3만원 이상 무료)</span>
                            <span>
                                {{ shippingFee === 0 ? '무료 (0원)' : ('+ ' + shippingFee.toLocaleString() + '원') }}
                            </span>
                        </div>

                        <!-- 쿠폰 / 포인트 할인 -->
                        <div
                            style="margin:12px 0; padding:12px; background:#faf7f2; border:1px solid #e6dccf; border-radius:8px;">
                            <div style="font-size:13px; font-weight:700; color:#765a36; margin-bottom:6px;">
                                🎟️ 쿠폰 적용 (보유 {{ availableCoupons.length }}장)
                            </div>

                            <select class="shop-input" v-model="selectedMemberCouponId" @change="fnRecalcSummary"
                                style="font-size:13px; padding:8px;">
                                <option :value="null">쿠폰을 선택하지 않음</option>
                                <option v-for="cp in availableCoupons" :key="cp.memberCouponId"
                                    :value="cp.memberCouponId"
                                    :disabled="(totalProductAmount + totalAdditionalAmount) < cp.minimumOrderAmount">
                                    {{ cp.couponName }}
                                    ({{ cp.discountType === 'RATE' ? cp.discountValue + '% 할인' :
                                    Number(cp.discountValue).toLocaleString() + '원 할인' }})
                                    {{ (totalProductAmount + totalAdditionalAmount) < cp.minimumOrderAmount ? ' - ' +
                                        Number(cp.minimumOrderAmount).toLocaleString() + '원 이상 구매 시' : '' }} </option>
                            </select>

                            <div style="font-size:13px; font-weight:700; color:#765a36; margin:12px 0 6px;">
                                💰 포인트 사용
                                <span style="font-weight:400; color:#6b6257;">
                                    (보유: {{ availablePoint.toLocaleString() }}P)
                                </span>
                            </div>

                            <div style="display:flex; gap:6px;">
                                <input type="number" class="shop-input" v-model.number="usedPointInput" min="0"
                                    :max="availablePoint" placeholder="0" @input="fnOnPointInput"
                                    style="font-size:13px; padding:8px;">

                                <button type="button" class="shop-btn"
                                    style="white-space:nowrap; padding:0 10px; font-size:12px;"
                                    @click="fnUseAllPoint">전액사용</button>
                            </div>
                        </div>

                        <div class="summary-row" v-if="discountAmount > 0" style="color:#b85c38;">
                            <span>쿠폰 할인</span>
                            <span>- {{ discountAmount.toLocaleString() }}원</span>
                        </div>

                        <div class="summary-row" v-if="usedPoint > 0" style="color:#b85c38;">
                            <span>포인트 사용</span>
                            <span>- {{ usedPoint.toLocaleString() }}원</span>
                        </div>

                        <div class="summary-total">
                            <span>최종 결제 금액</span>
                            <span class="amount">{{ finalAmount.toLocaleString() }}원</span>
                        </div>

                        <!-- 결제 수단 -->
                        <div style="margin-top:14px; padding:12px; border:1px solid #e6dccf; border-radius:8px;">
                            <div style="font-size:13px; font-weight:700; color:#765a36; margin-bottom:8px;">
                                결제 수단
                            </div>

                            <label style="display:block; margin:6px 0; font-size:13px;">
                                <input type="radio" value="PORTONE" v-model="paymentProvider"> 신용카드
                            </label>

                            <label style="display:block; margin:6px 0; font-size:13px;">
                                <input type="radio" value="TOSS" v-model="paymentProvider">
                                토스페이먼츠 가상계좌 (무통장 입금)
                            </label>

                            <div v-if="paymentProvider === 'TOSS'"
                                style="font-size:12px; color:#6b6257; margin-top:8px;">
                                가상계좌 발급 후 입금이 확인되면 주문이 결제 완료로 변경됩니다.
                            </div>
                        </div>

                        <label style="display:flex; align-items:flex-start; gap:8px; margin-top:16px;
                    font-size:12px; color:#5c5346; cursor:pointer; line-height:1.5;">
                            <input type="checkbox" v-model="agreeOrder" style="margin-top:3px;">
                            <span>주문할 상품의 상품명, 가격, 배송정보를 확인하였으며 구매에 동의합니다. (필수)</span>
                        </label>

                        <button class="shop-btn shop-btn-gold"
                            style="width:100%; padding:14px; font-size:15px; margin-top:14px;"
                            :disabled="isPaying || !agreeOrder" @click="fnSubmitOrder">
                            {{ isPaying ? '결제 처리 중...' : finalAmount.toLocaleString() + '원 결제하기' }}
                        </button>

                        <button class="shop-btn" style="width:100%; margin-top:8px;" @click="fnGoCart">
                            장바구니로 돌아가기
                        </button>
                    </aside>
                </div>

                <!-- 배송지 선택 모달 -->
                <div v-if="showAddrModal" class="shop-modal-backdrop" @click.self="showAddrModal = false">
                    <div class="shop-modal-box">
                        <div
                            style="display:flex; justify-content:space-between; align-items:center; margin-bottom:14px;">
                            <strong style="font-size:16px; color:#765a36;">배송지 선택</strong>
                            <button type="button" class="shop-btn" @click="showAddrModal = false">닫기</button>
                        </div>

                        <div v-for="addr in addressList" :key="addr.addressId" class="shop-card"
                            style="cursor:pointer; padding:14px;" @click="fnSelectAddress(addr)">
                            <div style="font-weight:700; margin-bottom:4px;">
                                {{ addr.addressName || addr.recipientName }}
                                <span v-if="addr.isDefault == 1" class="shop-badge">기본</span>
                            </div>

                            <div style="font-size:13px; color:#5c5346;">
                                {{ addr.recipientName }} | {{ addr.recipientPhone }}
                            </div>

                            <div style="font-size:13px; color:#5c5346;">
                                ({{ addr.postalCode }}) {{ addr.addressDefault }} {{ addr.addressDetail }}
                            </div>
                        </div>
                    </div>
                </div>
            </main>

            <%@ include file="/WEB-INF/common/footer.jsp" %>
    </body>

    </html>

    <script>
        // 토스 결제창 취소 시 임시 주문 삭제
        function deleteTossDraftOrder(orderNumber, callback) {
            $.ajax({
                url: "${pageContext.request.contextPath}/payment/toss/fail.do",
                type: "POST",
                data: {
                    draftOrderNumber: orderNumber
                },
                dataType: "json",
                success: function (data) {
                    if (data.result === "success") {
                        console.log("임시 주문 삭제 완료");
                    } else {
                        console.error("임시 주문 삭제 실패:", data.message);
                    }
                },
                error: function (xhr) {
                    console.error("임시 주문 삭제 AJAX 오류:", xhr.responseText);
                },
                complete: function () {
                    if (callback) callback();
                }
            });
        }

        const app = Vue.createApp({
            data() {
                return {
                    purchaseType: "${purchaseType}",
                    cartItemIdsStr: "${cartItemIds}",

                    items: [],
                    addressList: [],
                    showAddrModal: false,


                    delivery: {
                        recipientName: "",
                        recipientPhone: "",
                        postalCode: "",
                        addressDefault: "",
                        addressDetail: "",
                        deliveryMemo: "",
                        lastSavedMemo: ""
                    },

                    availableCoupons: [],
                    selectedMemberCouponId: "${selectedMemberCouponId}" || null,
                    availablePoint: 0,
                    usedPointInput: 0,
                    discountAmount: 0,
                    usedPoint: 0,

                    memoPreset: "",
                    agreeOrder: false,
                    isPaying: false,
                    paymentProvider: "PORTONE",
                    extraValues: {},

                    totalProductAmount: 0,
                    totalAdditionalAmount: 0,
                    shippingFee: 0,
                    finalAmount: 0,

                    giftCardMessage: "",

                    lastSavedMemo: localStorage.getItem(
                        "moamong_last_delivery_memo_${sessionScope.sessionId}"
                    ) || "",

                    defaultThumb: "data:image/svg+xml;utf8,<svg xmlns='http://w3.org' width='100' height='100'><rect width='100' height='100' fill='%23f1f3f5'/></svg>"
                };
            },

            methods: {
                fnGoCart() {
                    // 장바구니 구매라면 바로 장바구니로 이동
                    if (this.purchaseType !== "DIRECT") {
                        location.href = "/cart/list.do";
                        return;
                    }

                    // 바로 구매라면 세션 정보 삭제 후 장바구니로 이동
                    $.ajax({
                        url: "/order/cancel-direct.dox",
                        type: "POST",
                        dataType: "json",
                        success: function (data) {
                            if (data.result === "success") {
                                location.href = "/cart/list.do";
                            } else {
                                alert(data.message || "구매 취소에 실패했습니다.");
                            }
                        },
                        error: function () {
                            alert("구매 취소 중 오류가 발생했습니다.");
                        }
                    });
                },

                fnChangeMemoPreset() {
                    this.delivery.deliveryMemo =
                        (this.memoPreset === "DIRECT") ? "" : this.memoPreset;
                },

                fnGoAddress() {
                    location.href = "/address/list.do";
                },

                fnImgError(e) {
                    e.target.onerror = null;
                    e.target.src = this.defaultThumb;
                },

                fnLoadCheckout() {
                    let self = this;

                    $.ajax({
                        url: "/order/checkout.dox",
                        type: "POST",
                        data: {
                            cartItemIds: this.cartItemIdsStr
                        },
                        dataType: "json",
                        success: function (data) {
                            if (data.result !== "success") {
                                alert(data.message || "주문서 정보를 불러올 수 없습니다.");
                                location.href = "/cart/list.do";
                                return;
                            }

                            self.items = data.items || [];
                            self.addressList = data.addressList || [];

                            self.totalProductAmount = data.totalProductAmount || 0;
                            self.totalAdditionalAmount = data.totalAdditionalAmount || 0;
                            self.shippingFee = data.shippingFee || 0;
                            self.finalAmount = data.finalAmount || 0;

                            self.availableCoupons = data.availableCoupons || [];
                            self.availablePoint = Number(data.availablePoint || 0);

                            // 상세페이지에서 선택한 쿠폰 기본 적용
                            const preferredCouponId = Number("${selectedMemberCouponId}");

                            if (preferredCouponId > 0) {
                                const selectedCoupon = self.availableCoupons.find(
                                    cp => Number(cp.memberCouponId) === preferredCouponId
                                );

                                if (selectedCoupon) {
                                    const subtotal =
                                        Number(self.totalProductAmount) +
                                        Number(self.totalAdditionalAmount);

                                    // 최소 주문 금액 조건까지 확인
                                    if (subtotal >= Number(selectedCoupon.minimumOrderAmount || 0)) {
                                        self.selectedMemberCouponId = selectedCoupon.memberCouponId;
                                    }
                                }
                            }

                            self.fnRecalcSummary();

                            if (data.defaultAddress) {
                                self.fnSelectAddress(data.defaultAddress);
                            }
                        }
                    });
                },

                fnRemoveCheckoutItem(cartItemId) {
                    if (this.items.length <= 1) {
                        alert("최소 1개 이상의 주문 상품이 필요합니다.");
                        return;
                    }

                    if (!confirm("이 상품을 이번 주문에서 제외하시겠습니까?")) return;

                    this.items = this.items.filter(item => item.cartItemId !== cartItemId);
                    delete this.extraValues[cartItemId];

                    this.fnRecalcSummary();
                },

                fnOnPointInput() {
                    let val = Math.floor(Number(this.usedPointInput) || 0);

                    if (val < 0) val = 0;

                    this.usedPointInput = val;
                    this.fnRecalcSummary();
                },

                fnUseAllPoint() {
                    let subTotal = this.totalProductAmount + this.totalAdditionalAmount;
                    let maxUsable = Math.max(0, subTotal + this.shippingFee - this.discountAmount);

                    this.usedPointInput = Math.min(this.availablePoint, maxUsable);

                    this.fnRecalcSummary();
                },

                fnRecalcSummary: function () {

                    // 1. 상품 금액 및 추가 옵션 금액 계산
                    let prodSum = 0;
                    let optSum = 0;

                    this.items.forEach(item => {
                        let qty = Number(item.quantity || 0);
                        let base = Number(item.basePrice || 0);
                        let unit = Number(item.unitPrice || base);

                        prodSum += base * qty;
                        optSum += (unit - base) * qty;
                    });

                    this.totalProductAmount = prodSum;
                    this.totalAdditionalAmount = optSum;

                    // 2. 상품 금액 + 추가 옵션 금액
                    let subTotal = prodSum + optSum;

                    // 3. 배송비
                    this.shippingFee = subTotal >= 30000 ? 0 : 3000;

                    // 4. 쿠폰 할인 금액 계산
                    let disc = 0;

                    if (this.selectedMemberCouponId) {

                        let cp = this.availableCoupons.find(function (coupon) {
                            return Number(coupon.memberCouponId)
                                === Number(this.selectedMemberCouponId);
                        }, this);

                        if (cp) {

                            // 상세페이지 couponDiscount()와 동일한 계산 방식
                            if (subTotal < Number(cp.minimumOrderAmount || 0)) {

                                disc = 0;
                                this.selectedMemberCouponId = null;

                            } else {

                                // 정액 할인
                                if (cp.discountType === "FIXED") {

                                    disc = Number(cp.discountValue || 0);

                                }

                                // 정률 할인
                                else if (cp.discountType === "RATE") {

                                    disc = Math.floor(
                                        subTotal * Number(cp.discountValue || 0) / 100
                                    );

                                    let maxDiscount =
                                        Number(cp.maximumDiscountAmount || 0);

                                    if (maxDiscount > 0) {
                                        disc = Math.min(disc, maxDiscount);
                                    }
                                }

                                // 상품 금액 초과 할인 방지
                                disc = Math.min(disc, subTotal);
                            }

                        } else {

                            this.selectedMemberCouponId = null;
                            disc = 0;

                        }
                    }

                    this.discountAmount = disc;

                    // 5. 쿠폰 할인 적용 후 금액
                    let beforePointTotal =
                        subTotal + this.shippingFee - this.discountAmount;

                    // 6. 포인트 사용 금액
                    let pt = Math.floor(Number(this.usedPointInput || 0));
                    let available = Number(this.availablePoint || 0);

                    pt = Math.max(0, pt);
                    pt = Math.min(pt, available, beforePointTotal);

                    this.usedPoint = pt;

                    // 7. 최종 결제 금액
                    this.finalAmount = Math.max(
                        0,
                        beforePointTotal - pt
                    );
                },

                fnSelectAddress(addr) {
                    this.delivery.recipientName = addr.recipientName || "";
                    this.delivery.recipientPhone = addr.recipientPhone || "";
                    this.delivery.postalCode = addr.postalCode || "";
                    this.delivery.addressDefault = addr.addressDefault || "";
                    this.delivery.addressDetail = addr.addressDetail || "";

                    this.showAddrModal = false;
                },

                fnSearchPostcode() {
                    let self = this;

                    if (typeof daum !== "undefined" && daum.Postcode) {
                        new daum.Postcode({
                            oncomplete: function (data) {
                                self.delivery.postalCode = data.zonecode;
                                self.delivery.addressDefault =
                                    data.roadAddress || data.jibunAddress;
                            }
                        }).open();
                    } else {
                        this.delivery.postalCode = "21394";
                        this.delivery.addressDefault = "인천 부평구 경원대로 1366";

                        alert("우편번호 API를 불러올 수 없어 기본 테스트 주소가 입력되었습니다.");
                    }
                },

                fnApplyLastMemo() {
                    const presets = [
                        "부재 시 문 앞에 놓아주세요.",
                        "배송 전 미리 연락 부탁드립니다.",
                        "부재 시 경비실에 맡겨주세요.",
                        "파손에 주의해서 안전하게 배송해주세요."
                    ];

                    if (presets.includes(this.lastSavedMemo)) {
                        this.memoPreset = this.lastSavedMemo;
                    } else {
                        this.memoPreset = "DIRECT";
                    }

                    this.delivery.deliveryMemo = this.lastSavedMemo;
                },

                fnSubmitOrder() {
                    if (this.isPaying) return;

                    if (!this.delivery.recipientName.trim()) {
                        alert("수령인 이름을 입력해주세요.");
                        return;
                    }

                    if (!this.delivery.recipientPhone.trim()) {
                        alert("수령인 연락처를 입력해주세요.");
                        return;
                    }

                    const phoneRegex = /^01[0-9]-?[0-9]{3,4}-?[0-9]{4}$/;

                    if (!phoneRegex.test(this.delivery.recipientPhone.trim())) {
                        alert("올바른 휴대폰 번호 형식(예: 010-1234-5678)을 입력해주세요.");
                        return;
                    }

                    if (!this.delivery.postalCode || !this.delivery.addressDefault) {
                        alert("배송지 주소를 입력해주세요.");
                        return;
                    }

                    let self = this;

                    const orderName = this.items.length > 1
                        ? this.items[0].itemName + " 외 " + (this.items.length - 1) + "건"
                        : (this.items[0] ? this.items[0].itemName : "모아몽 주문");

                    // 바로구매는 실제 장바구니 ID가 없으므로 빈 배열 전달
                    const payload = {
                        purchaseType: self.purchaseType,

                        cartItemIds: self.purchaseType === "DIRECT"
                            ? []
                            : self.items.map(item => Number(item.cartItemId)),

                        recipientName: self.delivery.recipientName.trim(),
                        recipientPhone: self.delivery.recipientPhone.trim(),
                        postalCode: self.delivery.postalCode,
                        addressDefault: self.delivery.addressDefault,
                        addressDetail: self.delivery.addressDetail.trim(),
                        deliveryMemo: self.delivery.deliveryMemo.trim(),
                        extraValues: self.extraValues,
                        memberCouponId: self.selectedMemberCouponId,
                        usedPoint: self.usedPoint
                    };

                    this.isPaying = true;

                    // 무통장입금
                    if (this.paymentProvider === "TOSS") {
                        if (!"${tossClientKey}" || typeof TossPayments === "undefined") {
                            this.isPaying = false;
                            alert("토스페이먼츠 클라이언트 키 또는 SDK 설정을 확인해 주세요.");
                            return;
                        }

                        payload.paymentProvider = "TOSS";

                        $.ajax({
                            url: "/order/create.dox",
                            type: "POST",
                            contentType: "application/json",
                            data: JSON.stringify(payload),
                            dataType: "json",

                            success: function (data) {
                                if (data.result !== "success") {
                                    self.isPaying = false;
                                    alert(data.message || "주문 생성에 실패했습니다.");
                                    return;
                                }

                                if (self.delivery.deliveryMemo.trim()) {
                                    localStorage.setItem(
                                        "moamong_last_delivery_memo_${sessionScope.sessionId}",
                                        self.delivery.deliveryMemo.trim()
                                    );
                                }

                                const baseUrl = window.location.origin;
                                const contextPath = "${pageContext.request.contextPath}";

                                const failUrl = baseUrl + contextPath
                                    + "/payment/toss/fail.do?draftOrderNumber="
                                    + encodeURIComponent(data.orderNumber);

                                try {
                                    const tossPayments = TossPayments("${tossClientKey}");

                                    const payment = tossPayments.payment({
                                        customerKey: "${tossCustomerKey}"
                                    });

                                    const requestResult = payment.requestPayment({
                                        method: "VIRTUAL_ACCOUNT",

                                        amount: {
                                            currency: "KRW",
                                            value: Number(data.finalAmount)
                                        },

                                        orderId: data.orderNumber,
                                        orderName: String(data.orderName || orderName).slice(0, 100),
                                        customerName: self.delivery.recipientName.trim(),
                                        customerMobilePhone: self.delivery.recipientPhone.replace(/\D/g, ""),

                                        virtualAccount: {
                                            validHours: 72
                                        }
                                    });

                                    requestResult.then(function (result) {
                                        console.log("토스 결제 인증 성공:", result);

                                        const successUrl = baseUrl + contextPath
                                            + "/payment/toss/success.do"
                                            + "?paymentKey=" + encodeURIComponent(result.paymentKey)
                                            + "&orderId=" + encodeURIComponent(result.orderId)
                                            + "&amount=" + encodeURIComponent(result.amount.value);

                                        location.href = successUrl;

                                    }).catch(function (error) {
                                        console.error("토스 결제 오류:", error);
                                        console.error("토스 오류 코드:", error.code);
                                        console.error("토스 오류 메시지:", error.message);

                                        if (error.code === "PAY_PROCESS_CANCELED") {
                                            deleteTossDraftOrder(data.orderNumber, function () {
                                                self.isPaying = false;
                                            });
                                        } else {
                                            location.href = failUrl;
                                        }
                                    });

                                } catch (e) {
                                    console.error("토스 결제창 실행 오류:", e);

                                    // 결제창 실행 자체가 실패한 경우 GET 실패 메소드 호출
                                    location.href = failUrl;
                                }
                            },

                            error: function () {
                                self.isPaying = false;
                                alert("주문 생성 중 오류가 발생했습니다.");
                            }
                        });

                        return;
                    }

                    // PG 결제
                    const IMP = window.IMP;

                    IMP.init("${impCode}");

                    const merchantUid = "MOA_" + new Date().getTime();

                    IMP.request_pay({
                        pg: "html5_inicis.INIpayTest",
                        channelKey: "${channelKey}",
                        pay_method: "card",
                        merchant_uid: merchantUid,
                        name: orderName,
                        amount: 1, // 실제 금액 테스트 시: this.finalAmount
                        buyer_name: this.delivery.recipientName.trim(),
                        buyer_tel: this.delivery.recipientPhone.trim(),
                        buyer_addr: this.delivery.addressDefault + " " + this.delivery.addressDetail.trim(),
                        buyer_postcode: this.delivery.postalCode

                    }, function (rsp) {
                        if (!rsp.success) {
                            self.isPaying = false;

                            alert("결제가 취소되었거나 실패했습니다.\n(" + (rsp.error_msg || "") + ")");
                            return;
                        }

                        console.log(rsp);

                        payload.impUid = rsp.imp_uid;
                        payload.payMethod = rsp.pay_method || "CARD";

                        console.log(payload);

                        $.ajax({
                            url: "/order/create.dox",
                            type: "POST",
                            contentType: "application/json",
                            data: JSON.stringify(payload),
                            dataType: "json",

                            success: function (data) {
                                if (data.result === "success") {
                                    if (self.delivery.deliveryMemo && self.delivery.deliveryMemo.trim()) {
                                        const memoKey =
                                            "moamong_last_delivery_memo_${sessionScope.sessionId}";

                                        localStorage.setItem(
                                            memoKey,
                                            self.delivery.deliveryMemo.trim()
                                        );
                                    }

                                    alert(data.message + "\n주문번호: " + data.orderNumber);
                                    location.href = "/order/list.do";

                                } else {
                                    self.isPaying = false;
                                    alert(data.message || "주문 처리에 실패했습니다.");
                                }
                            },

                            error: function () {
                                self.isPaying = false;
                                alert("주문 처리 중 오류가 발생했습니다.");
                            }
                        });
                    });
                }
            },

            mounted() {
                const saved = localStorage.getItem(
                    "moamong_last_delivery_memo_${sessionScope.sessionId}"
                );

                if (saved) {
                    this.lastSavedMemo = saved;
                }

                this.fnLoadCheckout();
            }
        });

        app.mount('#app');

        // 뒤로가기(BFCache 및 Form Restoration) 시 체크박스 잔존 강제 초기화
        function resetCheckoutAgreements() {
            document.querySelectorAll('#app input[type="checkbox"]').forEach(function (cb) {
                cb.checked = false;
            });
        }

        window.addEventListener("pageshow", function (event) {
            var navEntries = performance.getEntriesByType("navigation");
            var isBackForward =
                (navEntries.length > 0 && navEntries[0].type === "back_forward");

            if (event.persisted || isBackForward) {
                resetCheckoutAgreements();
                location.reload();
            } else {
                // 일반 진입 시에도 브라우저 폼 자동 복원 방지
                setTimeout(resetCheckoutAgreements, 0);
            }
        });
    </script>