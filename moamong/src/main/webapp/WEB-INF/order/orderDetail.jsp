<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>모아몽 - 주문 상세 내역</title>
        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
        <script src="/js/page-change.js"></script>
        <script src="//t1.daumcdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js"></script>
        <!-- 공통 레이아웃 CSS (헤더 · 사이드바 · 푸터 · 마이페이지) -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/sidebar.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/mypage/mypage.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/mypage/mypageSub.css">
    </head>

    <body>
        <%@ include file="/WEB-INF/common/header.jsp" %>

            <div id="app" class="mp-wrap">
                <% request.setAttribute("activeMenu", "order" ); %>
                    <%@ include file="/WEB-INF/common/mypageSidebar.jsp" %>

                        <main class="mp-content">
                            <div class="mp-head">
                                <h2>주문 상세</h2>
                                <span class="mp-breadcrumb">마이페이지 &gt; 주문 목록 &gt; 주문 상세</span>
                            </div>

                            <div v-if="order">
                                <!-- 1. 주문 상태 및 상품 목록 -->
                                <div class="mp-card">
                                    <div class="od-card-top">
                                        <strong class="od-status-title">{{ statusText(order.orderStatus) }} ({{
                                            order.orderNumber }})</strong>
                                        <span class="od-order-date">주문일시: {{ order.orderedAt }}</span>
                                    </div>

                                    <div v-for="item in items" :key="item.orderItemId" class="od-item-row">
                                        <img :src="(item.thumbnailUrl && item.thumbnailUrl.trim()) ? item.thumbnailUrl : defaultThumb"
                                            @error="fnImgError" class="od-item-thumb">
                                        <div class="od-item-body">
                                            <strong>{{ item.itemNameSnapshot }}</strong>
                                            <div class="od-item-price">
                                                {{ Number(item.unitPrice).toLocaleString() }}원 × {{ item.quantity }}개 =
                                                <strong>{{ Number(item.lineAmount).toLocaleString() }}원</strong>
                                            </div>
                                            <!-- 단품 추가 옵션 -->
                                            <div v-if="item.itemType === 'PRODUCT' && item.productExtras && item.productExtras.length > 0"
                                                class="od-pkg-box">
                                                <div v-for="pe in item.productExtras" :key="pe.orderProductExtraId">
                                                    • [{{ pe.optionNameSnapshot }}] {{ pe.optionValue }}
                                                    <span v-if="Number(pe.additionalPrice) > 0">
                                                        (+{{ Number(pe.additionalPrice).toLocaleString() }}원)
                                                    </span>
                                                </div>
                                            </div>

                                            <!-- 패키지 구성 및 추가 옵션 -->
                                            <div v-if="item.itemType === 'PACKAGE'" class="od-pkg-box">
                                                <div v-for="pi in item.packageItems" :key="pi.orderPackageItemId">
                                                    • [{{ pi.itemRole }}] {{ pi.productNameSnapshot }} (x{{ pi.quantity }})
                                                </div>
                                                <div v-for="pe in item.packageExtras" :key="pe.orderPackageExtraId">
                                                    • [추가옵션] {{ pe.optionNameSnapshot }}
                                                    <span v-if="pe.optionValue">| "{{ pe.optionValue }}"</span>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <!-- 2. 배송정보 상세 -->
                                <div class="mp-card">
                                    <h3 class="od-section-title">배송정보</h3>
                                    <table class="od-info-table">
                                        <tr>
                                            <th>수령인</th>
                                            <td>{{ order.recipientName }}</td>
                                        </tr>
                                        <tr>
                                            <th>연락처</th>
                                            <td>{{ order.recipientPhone }}</td>
                                        </tr>
                                        <tr>
                                            <th>배송 주소</th>
                                            <td>({{ order.postalCode }}) {{ order.addressDefault }} {{
                                                order.addressDetail }}</td>
                                        </tr>
                                    </table>
                                    <div v-if="payment && payment.paymentProvider === 'TOSS' && payment.paymentStatus === 'WAITING_FOR_DEPOSIT'"
                                        style="margin-top:14px; padding:14px; border:1px solid #e6dccf; border-radius:8px; background:#faf7f2;">
                                        <strong>가상계좌 입금 대기</strong>
                                        <div style="margin-top:8px;">은행: {{ payment.virtualAccountBankName }} ({{
                                            payment.virtualAccountBankCode }})</div>
                                        <div>계좌번호: {{ payment.virtualAccountNumber }}</div>
                                        <div>예금주: {{ payment.virtualAccountHolderName }}</div>
                                        <div>입금 금액: {{ Number(payment.paidAmount).toLocaleString() }}원</div>
                                        <div>입금 기한: {{ payment.depositDueAt || '토스페이먼츠 안내 기한' }}</div>
                                        <div style="margin-top:6px; color:#9a5b26;">입금이 확인되면 주문 상태가 자동으로 결제 완료로 바뀝니다.
                                        </div>
                                    </div>
                                </div>

                                <!-- 2-1. 카톡/문자용 선물 도착 안내 메시지 자동 생성 & 복사 카드 -->
                                <div v-if="order.orderStatus !== 'CANCELED'" class="mp-card od-gift-card">
                                    <div class="od-gift-head">
                                        <h3> 선물 받는 분께 보낼 도착 안내 메시지</h3>
                                        <button type="button" class="mp-btn mp-btn-gold" @click="fnCopyGiftMessage">
                                            {{ copiedGiftMsg ? '복사 완료!' : '카톡/문자 메시지 복사' }}
                                        </button>
                                    </div>
                                    <pre class="od-gift-pre">{{ giftNoticeText }}</pre>
                                </div>

                                <!-- 3. 결제정보 상세 -->
                                <div class="mp-card">
                                    <h3 class="od-section-title">결제정보</h3>
                                    <table class="od-info-table">
                                        <tr>
                                            <th>상품/옵션 금액</th>
                                            <td>{{ Number(order.totalProductAmount +
                                                order.totalAdditionalAmount).toLocaleString() }}원</td>
                                        </tr>
                                        <tr>
                                            <th>배송비</th>
                                            <td>{{ Number(order.shippingFee).toLocaleString() }}원</td>
                                        </tr>
                                        <tr v-if="Number(order.discountAmount) > 0" class="od-discount-row">
                                            <th>쿠폰 할인</th>
                                            <td>- {{ Number(order.discountAmount).toLocaleString() }}원</td>
                                        </tr>
                                        <tr v-if="Number(order.usedPoint) > 0" class="od-discount-row">
                                            <th>포인트 사용</th>
                                            <td>- {{ Number(order.usedPoint).toLocaleString() }}원</td>
                                        </tr>
                                        <tr>
                                            <th>최종 결제금액</th>
                                            <td><strong class="od-final-amount">{{
                                                    Number(order.finalAmount).toLocaleString() }}원</strong> ({{ payment
                                                ? payment.payMethod : 'CARD' }})</td>
                                        </tr>
                                        <tr v-if="order.orderStatus === 'CANCELED' && cancelInfo" class="od-cancel-row">
                                            <th>취소/환불 내역</th>
                                            <td>{{ cancelInfo.cancelReason }} ({{ cancelInfo.createdAt }})</td>
                                        </tr>
                                    </table>
                                </div>

                                <div class="od-bottom-actions">
                                    <button class="mp-btn mp-btn-gold" @click="fnGoList">목록으로</button>
                                    <button
                                        v-if="order.orderStatus === 'PAID' || order.orderStatus === 'PAYMENT_PENDING'"
                                        class="mp-btn mp-btn-danger" @click="fnOpenCancelModal">주문 취소</button>
                                </div>

                            </div>

                            <!-- 주문 취소 사유 모달 -->
                            <div v-if="showCancelModal" class="mp-modal-backdrop" @click.self="showCancelModal = false">
                                <div class="mp-modal-box">
                                    <h3 class="od-modal-title">주문 취소 사유 선택</h3>
                                    <label v-for="r in cancelReasons" :key="r" class="od-reason-item">
                                        <input type="radio" :value="r" v-model="selectedReason"><span>{{ r }}</span>
                                    </label>
                                    <div v-if="selectedReason === '기타 (직접 입력)'" class="od-custom-reason-wrap">
                                        <textarea v-model="customReason" rows="3" maxlength="200"
                                            class="od-custom-reason-textarea" placeholder="취소 사유를 입력해주세요"></textarea>
                                    </div>
                                    <div v-if="payment && payment.paymentProvider === 'TOSS' && payment.paymentStatus === 'DONE'"
                                        class="od-custom-reason-wrap">
                                        <p>가상계좌 입금이 완료된 주문은 환불 계좌가 필요합니다.</p>
                                        <select v-model="refundBankCode">
                                            <option value="">환불받을 은행 선택</option>
                                            <option value="39">경남은행</option>
                                            <option value="34">광주은행</option>
                                            <option value="06">KB국민은행</option>
                                            <option value="03">IBK기업은행</option>
                                            <option value="11">NH농협은행</option>
                                            <option value="31">iM뱅크(대구)</option>
                                            <option value="32">부산은행</option>
                                            <option value="07">Sh수협은행</option>
                                            <option value="88">신한은행</option>
                                            <option value="20">우리은행</option>
                                            <option value="71">우체국예금보험</option>
                                            <option value="37">전북은행</option>
                                            <option value="81">하나은행</option>
                                        </select>
                                        <input v-model.trim="refundAccountNumber" maxlength="20" inputmode="numeric"
                                            placeholder="환불 계좌번호 (숫자만)">
                                        <input v-model.trim="refundHolderName" maxlength="60" placeholder="예금주">
                                    </div>
                                    <div class="od-modal-actions">
                                        <button class="mp-btn" @click="showCancelModal = false">닫기</button>
                                        <button class="mp-btn mp-btn-danger" :disabled="isCanceling"
                                            @click="fnConfirmCancel">
                                            {{ isCanceling ? '처리 중...' : '취소 확정' }}
                                        </button>
                                    </div>
                                </div>
                            </div>

                        </main>
            </div>

            <%@ include file="/WEB-INF/common/footer.jsp" %>
    </body>

    </html>
    <script>
        const app = Vue.createApp({
            data() {
                return {
                    orderId: "${orderId}",
                    order: null,
                    items: [],
                    payment: null,
                    cancelInfo: null,
                    defaultThumb: "",
                    showCancelModal: false,
                    cancelReasons: ["단순 변심", "옵션 / 수량 선택 실수", "배송지 입력 오류", "다른 상품으로 재주문 예정", "기타 (직접 입력)"],
                    selectedReason: "단순 변심",
                    isCanceling: false,
                    copiedGiftMsg: false,
                    customReason: "",
                    refundBankCode: "",
                    refundAccountNumber: "",
                    refundHolderName: "",
                };
            },

            computed: {
                giftNoticeText() {
                    if (!this.order) return "";
                    const receiver = this.order.recipientName || "소중한 분";
                    const firstItem = this.items.length > 0 ? this.items[0].itemNameSnapshot : "모아몽 선물 세트";
                    const extraCount = this.items.length > 1 ? (" 외 " + (this.items.length - 1) + "건") : "";
                    return "[모아몽 선물 안내]\n"
                        + receiver + "님께 마음을 담은 선물(" + firstItem + extraCount + ")을 보내드렸어요 🎁\n\n"
                        + "배송 상태: " + this.statusText(this.order.orderStatus) + " (주문번호: " + this.order.orderNumber + ")\n"
                        + "예쁘게 받아보시고 행복한 하루 보내세요!";
                }
            },

            methods: {
                fnGoMain() { location.href = "/"; },
                fnGoMypage() { location.href = "/member/mypage.do"; },
                fnGoList() { location.href = "/order/list.do"; },
                fnImgError(e) { e.target.style.display = "none"; },
                statusText(s) {
                    const m = {
                        PAYMENT_PENDING: "결제대기", PAID: "결제완료", PREPARING: "상품준비중",
                        SHIPPING: "배송중", DELIVERED: "배송완료", CANCELED: "주문취소", RETURNED: "반품완료"
                    };
                    return m[s] || s;
                },
                statusClass(s) {
                    if (s === "CANCELED") return "status-canceled";
                    if (s === "PAYMENT_PENDING") return "status-pending";
                    return "status-paid";
                },
                fnDetail() {
                    let self = this;
                    $.ajax({
                        url: "/order/detail.dox",
                        type: "POST",
                        data: { orderId: self.orderId },
                        dataType: "json",
                        success: function (data) {
                            if (data.result === "success") {
                                self.order = data.order;
                                self.items = data.items || [];
                                self.payment = data.payment || null;
                                self.cancelInfo = data.cancelInfo || null;
                            } else {
                                alert(data.message || "주문 상세 조회에 실패했습니다.");
                                location.href = "/order/list.do";
                            }
                        }
                    });
                },
                fnOpenCancelModal() {
                    this.selectedReason = "단순 변심";
                    this.customReason = "";
                    this.refundBankCode = "";
                    this.refundAccountNumber = "";
                    this.refundHolderName = "";
                    this.showCancelModal = true;
                },
                fnConfirmCancel() {
                    if (this.isCanceling) return;
                    let self = this;
                    let reason = this.selectedReason === "기타 (직접 입력)" ? ("기타: " + this.customReason.trim()) : this.selectedReason;
                    if (this.selectedReason === "기타 (직접 입력)" && !this.customReason.trim()) { alert("취소 사유를 입력해주세요."); return; }
                    if (this.payment && this.payment.paymentProvider === "TOSS" && this.payment.paymentStatus === "DONE"
                        && (!/^[0-9]{2,3}$/.test(this.refundBankCode)
                            || !/^[0-9]{1,20}$/.test(this.refundAccountNumber)
                            || !this.refundHolderName.trim()
                            || this.refundHolderName.trim().length > 60)) {
                        alert("은행 코드, 숫자 계좌번호, 예금주를 입력해주세요.");
                        return;
                    }
                    this.isCanceling = true;
                    $.ajax({
                        url: "/order/cancel.dox",
                        type: "POST",
                        data: {
                            orderId: self.orderId,
                            cancelReason: reason,
                            refundBankCode: self.refundBankCode,
                            refundAccountNumber: self.refundAccountNumber,
                            refundHolderName: self.refundHolderName
                        },
                        dataType: "json",
                        success: function (data) {
                            alert(data.message);
                            if (data.result === "success") { self.showCancelModal = false; self.fnDetail(); }
                        },
                        complete: function () {
                            self.isCanceling = false;
                        }
                    });
                },

                fnCopyGiftMessage() {
                    let self = this;
                    if (!this.giftNoticeText) return;
                    navigator.clipboard.writeText(this.giftNoticeText).then(function () {
                        self.copiedGiftMsg = true;
                        setTimeout(function () { self.copiedGiftMsg = false; }, 2000);
                    }).catch(function () {
                        alert("메시지 복사에 실패했습니다. 직접 드래그하여 복사해주세요.");
                    });
                },

            },
            mounted() { this.fnDetail(); }
        });
        app.mount('#app');
    </script>