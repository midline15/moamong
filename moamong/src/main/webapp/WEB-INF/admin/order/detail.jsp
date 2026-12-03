<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>주문 상세 정보</title>

        <script src="https://code.jquery.com/jquery-3.7.1.js"></script>
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
        <script src="/js/page-change.js"></script>

        <link rel="stylesheet" href="/css/admin/adminLayout.css">
        <link rel="stylesheet" href="/css/admin/order/detail.css">

    </head>

    <body>

        <%@ include file="/WEB-INF/common/adminHeader.jsp" %>

            <div id="app">
                <div class="adm-shell">

                    <%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

                        <main class="adm-main">
                            <div class="order-detail-content">

                                <div class="detail-header">
                                    <div>
                                        <h2>주문 상세 정보</h2>
                                        <p style="color:#888; font-size:13px; margin-top:8px;">
                                            주문번호 {{ order.orderNumber || "-" }}
                                        </p>
                                    </div>

                                    <div class="header-buttons">
                                        <button class="btn-basic" @click="fnGoList">
                                            목록으로
                                        </button>
                                        <button class="btn-basic btn-refresh" @click="fnGetDetail">
                                            새로고침
                                        </button>
                                    </div>
                                </div>

                                <div v-if="loading" class="detail-loading">
                                    주문 정보를 불러오는 중입니다.
                                </div>

                                <div v-else-if="errorMessage" class="detail-error">
                                    {{ errorMessage }}
                                </div>

                                <template v-else>

                                    <!-- 주문 기본 정보 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">주문 정보</h3>

                                        <div class="info-grid">
                                            <div class="info-item">
                                                <span class="info-label">주문번호</span>
                                                <span class="info-value">{{ order.orderNumber || "-" }}</span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">주문 상태</span>
                                                <span class="info-value">
                                                    <span class="detail-status"
                                                        :class="fnStatusClass(order.orderStatus)">
                                                        {{ fnStatusName(order.orderStatus) }}
                                                    </span>
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">주문 ID</span>
                                                <span class="info-value">{{ order.orderId || "-" }}</span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">회원 ID</span>
                                                <span class="info-value">{{ order.memberId || "-" }}</span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">주문 일시</span>
                                                <span class="info-value">{{ fnDate(order.orderedAt) }}</span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">최근 수정 일시</span>
                                                <span class="info-value">{{ fnDate(order.updatedAt) }}</span>
                                            </div>
                                        </div>
                                    </section>

                                    <!-- 주문 상품 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">주문 상품</h3>

                                        <div class="detail-table-wrap">
                                            <table class="detail-table">
                                                <thead>
                                                    <tr>
                                                        <th>상품명</th>
                                                        <th>상품 구분</th>
                                                        <th>상품 ID</th>
                                                        <th>단가</th>
                                                        <th>수량</th>
                                                        <th>상품 금액</th>
                                                    </tr>
                                                </thead>

                                                <tbody>
                                                    <tr v-for="item in orderItemList" :key="item.orderItemId">
                                                        <td class="left">{{ item.itemNameSnapshot || "-" }}</td>
                                                        <td>
                                                            {{ item.packageId ? "패키지" : "단품" }}
                                                        </td>
                                                        <td>
                                                            {{ item.packageId || item.productId || "-" }}
                                                        </td>
                                                        <td>{{ fnNumber(item.unitPrice) }}원</td>
                                                        <td>{{ item.quantity || 0 }}개</td>
                                                        <td>{{ fnNumber(item.lineAmount) }}원</td>
                                                    </tr>

                                                    <tr v-if="orderItemList.length === 0">
                                                        <td colspan="6" class="empty-row">
                                                            주문 상품 정보가 없습니다.
                                                        </td>
                                                    </tr>
                                                </tbody>
                                            </table>
                                        </div>
                                    </section>

                                    <!-- 결제 금액 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">결제 금액</h3>

                                        <div class="amount-area">
                                            <div class="amount-row">
                                                <span>상품 금액</span>
                                                <span>{{ fnNumber(order.totalProductAmount) }}원</span>
                                            </div>

                                            <div class="amount-row">
                                                <span>추가 옵션 금액</span>
                                                <span>{{ fnNumber(order.totalAdditionalAmount) }}원</span>
                                            </div>

                                            <div class="amount-row">
                                                <span>배송비</span>
                                                <span>{{ fnNumber(order.shippingFee) }}원</span>
                                            </div>

                                            <div class="amount-row">
                                                <span>할인 금액</span>
                                                <span>-{{ fnNumber(order.discountAmount) }}원</span>
                                            </div>

                                            <div class="amount-row">
                                                <span>사용 포인트</span>
                                                <span>-{{ fnNumber(order.usedPoint) }}P</span>
                                            </div>

                                            <div class="amount-row total">
                                                <span>최종 결제 금액</span>
                                                <strong>{{ fnNumber(order.finalAmount) }}원</strong>
                                            </div>
                                        </div>
                                    </section>

                                    <!-- 결제 정보 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">결제 정보</h3>

                                        <div v-if="payment" class="info-grid">
                                            <div class="info-item">
                                                <span class="info-label">결제사</span>
                                                <span class="info-value">
                                                    {{ payment.paymentProvider || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">결제 수단</span>
                                                <span class="info-value">
                                                    {{ payment.paymentMethod || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">결제 상태</span>
                                                <span class="info-value">
                                                    {{ payment.paymentStatus || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">결제 금액</span>
                                                <span class="info-value">
                                                    {{ fnNumber(payment.paymentAmount) }}원
                                                </span>
                                            </div>

                                            <div class="info-item full-width">
                                                <span class="info-label">결제 키</span>
                                                <span class="info-value">
                                                    {{ payment.paymentKey || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">결제 일시</span>
                                                <span class="info-value">
                                                    {{ fnDate(payment.paidAt) }}
                                                </span>
                                            </div>

                                            <template v-if="payment.paymentMethod === 'VIRTUAL_ACCOUNT'">
                                                <div class="info-item">
                                                    <span class="info-label">은행</span>
                                                    <span class="info-value">
                                                        {{ payment.virtualAccountBankName || "-" }}
                                                    </span>
                                                </div>

                                                <div class="info-item">
                                                    <span class="info-label">가상계좌 번호</span>
                                                    <span class="info-value">
                                                        {{ payment.virtualAccountNumber || "-" }}
                                                    </span>
                                                </div>

                                                <div class="info-item">
                                                    <span class="info-label">예금주</span>
                                                    <span class="info-value">
                                                        {{ payment.virtualAccountHolderName || "-" }}
                                                    </span>
                                                </div>

                                                <div class="info-item">
                                                    <span class="info-label">입금 기한</span>
                                                    <span class="info-value">
                                                        {{ fnDate(payment.depositDueAt) }}
                                                    </span>
                                                </div>
                                            </template>
                                        </div>

                                        <div v-else class="detail-error">
                                            결제 정보가 없습니다.
                                        </div>
                                    </section>

                                    <!-- 배송 정보 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">배송 정보</h3>

                                        <div v-if="shipment" class="info-grid">
                                            <div class="info-item">
                                                <span class="info-label">택배사</span>
                                                <span class="info-value">
                                                    {{ shipment.courierName || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">운송장 번호</span>
                                                <span class="info-value">
                                                    {{ shipment.trackingNumber || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">배송 상태</span>
                                                <span class="info-value">
                                                    {{ shipment.shipmentStatus || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">배송 시작 일시</span>
                                                <span class="info-value">
                                                    {{ fnDate(shipment.shippedAt) }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">배송 완료 일시</span>
                                                <span class="info-value">
                                                    {{ fnDate(shipment.deliveredAt) }}
                                                </span>
                                            </div>
                                        </div>

                                        <div v-else class="detail-error">
                                            등록된 배송 정보가 없습니다.
                                        </div>

                                        <h4 class="sub-title">배송 이력</h4>

                                        <div v-if="shipmentHistoryList.length > 0" class="history-list">
                                            <div class="history-item" v-for="history in shipmentHistoryList"
                                                :key="history.historyId">

                                                <div class="history-status">
                                                    {{ history.statusText || history.stage || "-" }}
                                                </div>

                                                <div class="history-location">
                                                    {{ history.location || "-" }}
                                                </div>

                                                <div class="history-date">
                                                    {{ fnDate(history.occurredAt) }}
                                                </div>
                                            </div>
                                        </div>

                                        <div v-else class="detail-error">
                                            배송 이력이 없습니다.
                                        </div>
                                    </section>

                                    <!-- 수령인 정보 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">배송지 정보</h3>

                                        <div class="info-grid">
                                            <div class="info-item">
                                                <span class="info-label">수령인</span>
                                                <span class="info-value">
                                                    {{ order.recipientName || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">연락처</span>
                                                <span class="info-value">
                                                    {{ order.recipientPhone || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item">
                                                <span class="info-label">우편번호</span>
                                                <span class="info-value">
                                                    {{ order.postalCode || "-" }}
                                                </span>
                                            </div>

                                            <div class="info-item full-width">
                                                <span class="info-label">배송 주소</span>
                                                <span class="info-value">
                                                    {{ order.addressDefault || "" }}
                                                    {{ order.addressDetail || "" }}
                                                </span>
                                            </div>
                                        </div>
                                    </section>

                                    <!-- 반품 정보 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">반품 정보</h3>

                                        <div class="detail-table-wrap">
                                            <table class="detail-table">
                                                <thead>
                                                    <tr>
                                                        <th>반품 ID</th>
                                                        <th>반품 사유</th>
                                                        <th>반품 수량</th>
                                                        <th>반품 금액</th>
                                                        <th>반품 상태</th>
                                                        <th>환불 상태</th>
                                                        <th>신청 일시</th>
                                                        <th>처리 일시</th>
                                                    </tr>
                                                </thead>

                                                <tbody>
                                                    <tr v-for="item in returnList" :key="item.returnId">
                                                        <td>{{ item.returnId }}</td>
                                                        <td>{{ item.returnReason || "-" }}</td>
                                                        <td>{{ item.returnQuantity || 0 }}</td>
                                                        <td>{{ fnNumber(item.refundAmount) }}원</td>
                                                        <td>{{ item.returnStatus || "-" }}</td>
                                                        <td>{{ item.refundStatus || "-" }}</td>
                                                        <td>{{ fnDate(item.requestedAt) }}</td>
                                                        <td>{{ fnDate(item.processedAt) }}</td>
                                                    </tr>

                                                    <tr v-if="returnList.length === 0">
                                                        <td colspan="8" class="empty-row">
                                                            반품 내역이 없습니다.
                                                        </td>
                                                    </tr>
                                                </tbody>
                                            </table>
                                        </div>

                                        <div v-for="item in returnList" :key="'return-' + item.returnId">
                                            <h4 class="sub-title">
                                                반품 상세 내용 \#{{ item.returnId }}
                                            </h4>
                                            <p style="font-size:14px; color:#555; line-height:1.7;">
                                                {{ item.returnContent || "내용 없음" }}
                                            </p>
                                        </div>
                                    </section>

                                    <!-- 환불 정보 -->
                                    <section class="detail-section">
                                        <h3 class="section-title">환불 정보</h3>

                                        <div class="detail-table-wrap">
                                            <table class="detail-table">
                                                <thead>
                                                    <tr>
                                                        <th>환불 ID</th>
                                                        <th>환불 금액</th>
                                                        <th>환불 방법</th>
                                                        <th>환불 상태</th>
                                                        <th>환불 사유</th>
                                                        <th>요청 일시</th>
                                                        <th>처리 일시</th>
                                                    </tr>
                                                </thead>

                                                <tbody>
                                                    <tr v-for="item in refundList" :key="item.refundId">
                                                        <td>{{ item.refundId }}</td>
                                                        <td>{{ fnNumber(item.refundAmount) }}원</td>
                                                        <td>{{ item.refundMethod || "-" }}</td>
                                                        <td>{{ item.refundStatus || "-" }}</td>
                                                        <td>{{ item.refundReason || "-" }}</td>
                                                        <td>{{ fnDate(item.requestedAt) }}</td>
                                                        <td>{{ fnDate(item.processedAt) }}</td>
                                                    </tr>

                                                    <tr v-if="refundList.length === 0">
                                                        <td colspan="7" class="empty-row">
                                                            환불 내역이 없습니다.
                                                        </td>
                                                    </tr>
                                                </tbody>
                                            </table>
                                        </div>

                                        <div v-for="item in refundList" :key="'refund-' + item.refundId">
                                            <h4 class="sub-title">
                                                환불 상세 내용 \#{{ item.refundId }}
                                            </h4>
                                            <p style="font-size:14px; color:#555; line-height:1.7;">
                                                {{ item.refundContent || "내용 없음" }}
                                            </p>
                                        </div>
                                    </section>

                                </template>
                            </div>
                        </main>
                </div>
            </div>

            <script>
                const contextPath = "${pageContext.request.contextPath}";
                const orderId = new URLSearchParams(location.search).get("orderId");

                const app = Vue.createApp({

                    data() {
                        return {
                            loading: true,
                            errorMessage: "",

                            order: {},
                            orderItemList: [],
                            payment: null,
                            shipment: null,
                            shipmentHistoryList: [],
                            returnList: [],
                            refundList: []
                        };
                    },

                    methods: {

                        // 주문 상세 조회
                        fnGetDetail() {

                            let self = this;

                            if (!orderId) {
                                self.loading = false;
                                self.errorMessage = "주문 번호가 전달되지 않았습니다.";
                                return;
                            }

                            self.loading = true;
                            self.errorMessage = "";

                            $.ajax({
                                url: contextPath + "/admin/order/detail.dox",
                                type: "POST",
                                dataType: "json",
                                data: {
                                    orderId: orderId
                                },

                                success: function (data) {

                                    if (data.result === "success") {

                                        self.order = data.order || {};
                                        self.orderItemList = data.orderItemList || [];
                                        self.payment = data.payment || null;
                                        self.shipment = data.shipment || null;
                                        self.shipmentHistoryList = data.shipmentHistoryList || [];
                                        self.returnList = data.returnList || [];
                                        self.refundList = data.refundList || [];

                                    } else {

                                        self.errorMessage =
                                            data.message || "주문 정보를 불러오지 못했습니다.";

                                    }

                                },

                                error: function () {
                                    self.errorMessage = "서버 통신 오류가 발생했습니다.";
                                },

                                complete: function () {
                                    self.loading = false;
                                }
                            });
                        },

                        // 주문 상태 한글 변환
                        fnStatusName(status) {

                            const statusMap = {
                                PAYMENT_PENDING: "결제 대기",
                                PAID: "결제 완료",
                                PREPARING: "상품 준비 중",
                                CANCEL_REQUESTED: "취소 승인 대기",
                                SHIPPING: "배송 중",
                                DELIVERED: "배송 완료",
                                CANCELED: "취소",
                                RETURNED: "반품 완료"
                            };

                            return statusMap[status] || status || "-";
                        },

                        // 주문 상태 CSS
                        fnStatusClass(status) {

                            const statusMap = {
                                PAYMENT_PENDING: "payment_pending",
                                PAID: "paid",
                                PREPARING: "preparing",
                                CANCEL_REQUESTED: "cancel_requested",
                                SHIPPING: "shipping",
                                DELIVERED: "delivered",
                                CANCELED: "canceled",
                                RETURNED: "returned"
                            };

                            return statusMap[status] || "";
                        },

                        // 숫자 포맷
                        fnNumber(value) {
                            return Number(value || 0).toLocaleString();
                        },

                        // 날짜 포맷
                        fnDate(value) {

                            if (!value) {
                                return "-";
                            }

                            const date = new Date(value);

                            if (isNaN(date.getTime())) {
                                return value;
                            }

                            return date.toLocaleString("ko-KR");
                        },

                        // 주문 목록으로 이동
                        fnGoList() {
                            location.href = contextPath + "/admin/order/list.do";
                        }
                    },

                    mounted() {
                        this.fnGetDetail();
                    }

                });

                app.mount("#app");
            </script>

    </body>

    </html>