<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">

        <title>주문 관리</title>

        <script src="https://code.jquery.com/jquery-3.7.1.js"></script>
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
        <script src="/js/page-change.js"></script>

        <link rel="stylesheet" href="/css/admin/adminLayout.css">
        <link rel="stylesheet" href="/css/admin/order/list.css">

        <link rel="icon"
            href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'%3E%3Crect width='100' height='100' rx='20' fill='%23E76F8A'/%3E%3Ctext x='50' y='72' font-size='70' text-anchor='middle' fill='white'%3EM%3C/text%3E%3C/svg%3E">
    </head>


    <body>

        <%@ include file="/WEB-INF/common/adminHeader.jsp" %>

            <div id="app">

                <!-- 전체 관리자 레이아웃 -->
                <div class="adm-shell">

                    <%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

                        <!-- 본문 -->
                        <main class="adm-main">

                            <div class="order-content">

                                <h2>주문 관리</h2>

                                <!-- 주문 통계 -->
                                <div class="order-stats">

                                    <div class="order-stat" :class="{ active: searchStatus === '' }"
                                        @click="fnFilterStatus('')">
                                        <div class="stat-title">전체 주문</div>
                                        <div class="stat-count">{{ orderStats.totalCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'PAID' }"
                                        @click="fnFilterStatus('PAID')">
                                        <div class="stat-title">결제 완료</div>
                                        <div class="stat-count">{{ orderStats.paidCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'PREPARING' }"
                                        @click="fnFilterStatus('PREPARING')">
                                        <div class="stat-title">상품 준비 중</div>
                                        <div class="stat-count">{{ orderStats.readyCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'CANCEL_REQUESTED' }"
                                        @click="fnFilterStatus('CANCEL_REQUESTED')">
                                        <div class="stat-title">취소 승인 대기</div>
                                        <div class="stat-count">{{ orderStats.cancelRequestedCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'SHIPPING' }"
                                        @click="fnFilterStatus('SHIPPING')">
                                        <div class="stat-title">배송 중</div>
                                        <div class="stat-count">{{ orderStats.shippingCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'DELIVERED' }"
                                        @click="fnFilterStatus('DELIVERED')">
                                        <div class="stat-title">배송 완료</div>
                                        <div class="stat-count">{{ orderStats.deliveredCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'CANCELED' }"
                                        @click="fnFilterStatus('CANCELED')">
                                        <div class="stat-title">취소 완료</div>
                                        <div class="stat-count">{{ orderStats.canceledCount }}건</div>
                                    </div>

                                    <div class="order-stat" :class="{ active: searchStatus === 'RETURNED' }"
                                        @click="fnFilterStatus('RETURNED')">
                                        <div class="stat-title">반품 완료</div>
                                        <div class="stat-count">{{ orderStats.returnedCount }}건</div>
                                    </div>

                                </div>

                                <!-- 주문 검색 -->
                                <div class="order-search">

                                    <input type="text" v-model="keyword" placeholder="주문번호 또는 수령인"
                                        @keyup.enter="fnSearch">

                                    <select v-model="searchStatus">
                                        <option value="">전체 상태</option>
                                        <option value="PAID">결제 완료</option>
                                        <option value="PREPARING">상품 준비 중</option>
                                        <option value="CANCEL_REQUESTED">취소 승인 대기</option>
                                        <option value="SHIPPING">배송 중</option>
                                        <option value="DELIVERED">배송 완료</option>
                                        <option value="CANCELED">취소</option>
                                        <option value="RETURNED">반품완료</option>
                                    </select>

                                    <button class="btn-search" @click="fnSearch">
                                        검색
                                    </button>

                                    <button class="btn-reset" @click="fnReset">
                                        초기화
                                    </button>

                                </div>

                                <!-- 주문 목록 -->
                                <div class="order-list">

                                    <div class="order-list-header">
                                        <h3>주문 목록</h3>

                                        <button class="btn-bulk-shipment"
                                            @click="fnUpdateOrderStatus(selectedOrderIds, 'PREPARING')"
                                            :disabled="selectedOrderIds.length === 0">
                                            선택 주문 상품 준비 ({{ selectedOrderIds.length }})
                                        </button>
                                    </div>

                                    <div class="order-table-wrap">

                                        <table class="order-table">

                                            <thead>
                                                <tr>
                                                    <th>
                                                        <input type="checkbox" :checked="isAllPaidSelected"
                                                            @change="fnToggleAllPaid">
                                                    </th>
                                                    <th>주문번호</th>
                                                    <th>수령인</th>
                                                    <th>연락처</th>
                                                    <th>배송지</th>
                                                    <th>결제금액</th>
                                                    <th>주문상태</th>
                                                    <th>주문 관리</th>
                                                </tr>
                                            </thead>

                                            <tbody>

                                                <tr v-for="order in orderList" :key="order.orderId">

                                                    <td>
                                                        <input v-if="order.orderStatus === 'PAID'" type="checkbox"
                                                            v-model="selectedOrderIds" :value="order.orderId">
                                                    </td>

                                                    <td>
                                                        <a :href="'/admin/order/detail.do?orderId=' + order.orderId"
                                                            class="order-detail-link">
                                                            {{ order.orderNumber }}
                                                        </a>
                                                    </td>

                                                    <td>{{ order.recipientName }}</td>

                                                    <td>{{ order.recipientPhone }}</td>

                                                    <td>
                                                        {{ order.addressDefault }}
                                                        {{ order.addressDetail }}
                                                    </td>

                                                    <td>
                                                        {{ fnFormatNumber(order.finalAmount) }}원
                                                    </td>

                                                    <td>
                                                        <span class="order-status"
                                                            :class="fnStatusClass(order.orderStatus)">
                                                            {{ fnStatusName(order.orderStatus) }}
                                                        </span>
                                                    </td>

                                                    <td>
                                                        <!-- 결제 완료 상태: 상품 준비 버튼 -->
                                                        <button v-if="order.orderStatus === 'PAID'" class="btn-shipment"
                                                            @click="fnUpdateOrderStatus([order.orderId], 'PREPARING')">
                                                            상품 준비
                                                        </button>

                                                        <!-- 상품 준비 상태: 송장 등록 버튼 -->
                                                        <button v-if="order.orderStatus === 'PREPARING'"
                                                            class="btn-shipment" @click="fnCreateShipment(order)">
                                                            송장 등록
                                                        </button>

                                                        <!-- 취소 승인 요청 상태 -->
                                                        <template v-if="order.orderStatus === 'CANCEL_REQUESTED'">

                                                            <button class="btn-shipment"
                                                                @click="fnProcessCancel(order, 'APPROVE')">
                                                                취소 승인
                                                            </button>

                                                            <button class="btn-cancel"
                                                                @click="fnProcessCancel(order, 'REJECT')">
                                                                취소 거절
                                                            </button>

                                                        </template>

                                                        <!-- 배송 완료 상태: 반품 처리 버튼 -->
                                                        <button v-if="order.orderStatus === 'DELIVERED'"
                                                            class="btn-cancel" @click="fnCompleteReturn(order)">
                                                            반품 처리
                                                        </button>
                                                    </td>

                                                </tr>

                                                <tr v-if="orderList.length === 0">
                                                    <td colspan="8">
                                                        조회된 주문이 없습니다.
                                                    </td>
                                                </tr>

                                            </tbody>

                                        </table>

                                    </div>

                                    <!-- 배송 정보 확인 모달 -->
                                    <div class="shipment-modal" v-if="showShipmentModal">

                                        <div class="shipment-modal-content">

                                            <h3>배송 정보 확인</h3>

                                            <div v-if="selectedOrder">

                                                <div>
                                                    <label>주문번호</label>
                                                    <p>{{ selectedOrder.orderNumber }}</p>
                                                </div>

                                                <div>
                                                    <label>수령인</label>
                                                    <p>{{ selectedOrder.recipientName }}</p>
                                                </div>

                                                <div>
                                                    <label>연락처</label>
                                                    <p>{{ selectedOrder.recipientPhone }}</p>
                                                </div>

                                                <div>
                                                    <label>우편번호</label>
                                                    <p>{{ selectedOrder.postalCode }}</p>
                                                </div>

                                                <div>
                                                    <label>배송 주소</label>
                                                    <p>
                                                        {{ selectedOrder.addressDefault }}
                                                        {{ selectedOrder.addressDetail }}
                                                    </p>
                                                </div>

                                            </div>

                                            <div>
                                                <label>운송장 번호</label>
                                                <input type="text" v-model.trim="trackingNumber"
                                                    placeholder="운송장 번호를 입력하세요">
                                            </div>

                                            <div class="shipment-modal-buttons">

                                                <button @click="fnConfirmShipment">
                                                    배송 생성
                                                </button>

                                                <button @click="showShipmentModal = false">
                                                    취소
                                                </button>

                                            </div>

                                        </div>

                                    </div>

                                    <!-- 반품 내용 입력 모달 -->
                                    <div class="shipment-modal" v-if="showReturnModal">

                                        <div class="shipment-modal-content">

                                            <h3>반품 완료 처리</h3>

                                            <div v-if="selectedReturnOrder">

                                                <div>
                                                    <label>주문번호</label>
                                                    <p>{{ selectedReturnOrder.orderNumber }}</p>
                                                </div>

                                                <div>
                                                    <label>신청 회원</label>
                                                    <p>{{ selectedReturnOrder.recipientName }}</p>
                                                </div>

                                                <div>
                                                    <label>반품 내용</label>
                                                    <textarea v-model.trim="returnContent" rows="5"
                                                        placeholder="반품 처리 내용을 입력하세요.">
                                                    </textarea>
                                                </div>

                                                <div
                                                    v-if="selectedReturnOrder.paymentProvider === 'TOSS' && selectedReturnOrder.paymentStatus === 'DONE'">
                                                    <label>가상계좌 환불 은행</label>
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
                                                    <label>환불 계좌번호</label>
                                                    <input type="text" v-model.trim="refundAccountNumber" maxlength="20"
                                                        inputmode="numeric" placeholder="숫자만 입력">
                                                    <label>예금주</label>
                                                    <input type="text" v-model.trim="refundHolderName" maxlength="60"
                                                        placeholder="예금주">
                                                </div>

                                            </div>

                                            <div class="shipment-modal-buttons">

                                                <button @click="fnConfirmReturn">
                                                    반품 처리
                                                </button>

                                                <button @click="showReturnModal = false">
                                                    취소
                                                </button>

                                            </div>

                                        </div>

                                    </div>

                                    <!-- 페이지 이동 -->
                                    <div class="pagination">

                                        <button @click="fnPage(1)" :disabled="currentPage == 1">
                                            처음
                                        </button>

                                        <button @click="fnPage(currentPage - 1)" :disabled="currentPage == 1">
                                            이전
                                        </button>

                                        <button v-for="page in visiblePages" :key="page" @click="fnPage(page)"
                                            :class="{ active: currentPage == page }">
                                            {{ page }}
                                        </button>

                                        <button @click="fnPage(currentPage + 1)" :disabled="currentPage >= totalPages">
                                            다음
                                        </button>

                                        <button @click="fnPage(totalPages)" :disabled="currentPage >= totalPages">
                                            마지막
                                        </button>

                                    </div>

                                </div>

                            </div>

                        </main>

                </div>

            </div>
    </body>


    <script>

        const app = Vue.createApp({

            data() {

                return {

                    keyword: "",
                    searchStatus: "",

                    currentPage: 1,
                    pageSize: 10,

                    orderList: [],
                    totalCount: 0,

                    orderStats: {
                        totalCount: 0,
                        paidCount: 0,
                        readyCount: 0,
                        cancelRequestedCount: 0,
                        shippingCount: 0,
                        deliveredCount: 0,
                        canceledCount: 0,
                        returnedCount: 0
                    },

                    // 배송 생성 대상 주문
                    selectedOrder: null,
                    // 운송장 번호
                    trackingNumber: "",
                    // 배송 정보 확인창
                    showShipmentModal: false,

                    selectedOrderIds: [],

                    // 반품 처리 대상 주문
                    selectedReturnOrder: null,
                    // 반품 내용 모달
                    showReturnModal: false,
                    // 반품 내용
                    returnContent: "",
                    refundBankCode: "",
                    refundAccountNumber: "",
                    refundHolderName: "",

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

                // 페이지 번호 5개씩 표시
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

                },

                // 현재 페이지의 결제 완료 주문 ID
                paidOrderIds() {

                    return this.orderList
                        .filter(order => order.orderStatus === 'PAID')
                        .map(order => order.orderId);

                },

                // 현재 페이지의 결제 완료 주문 전체 선택 여부
                isAllPaidSelected() {

                    return this.paidOrderIds.length > 0
                        && this.paidOrderIds.every(id =>
                            this.selectedOrderIds.includes(id)
                        );

                }

            },

            methods: {

                // 주문 목록 조회
                fnList() {

                    let self = this;

                    let param = {

                        keyword: self.keyword,
                        searchStatus: self.searchStatus,

                        limit: self.pageSize,
                        offset: (self.currentPage - 1) * self.pageSize

                    };

                    $.ajax({

                        url: "/admin/order/list.dox",
                        type: "POST",
                        dataType: "json",
                        data: param,

                        success: function (data) {

                            if (data.result == "success") {

                                self.orderList = data.list || [];
                                self.totalCount = Number(data.totalCount) || 0;
                                self.selectedOrderIds = [];

                            } else {

                                alert(data.message || "주문 목록 조회에 실패했습니다.");

                            }

                        },

                        error: function () {

                            alert("서버 통신 오류");

                        }

                    });

                },
                // 통계 카드 클릭 시 상태 필터
                fnFilterStatus(status) {

                    this.searchStatus = status;
                    this.currentPage = 1;

                    this.fnList();

                },

                // 관리자 주문 통계 조회
                fnGetOrderStats() {
                    let self = this;

                    $.ajax({
                        url: "/admin/order/stats.dox",
                        type: "POST",
                        dataType: "json",
                        success: function (data) {
                            if (data.result === "success") {
                                self.orderStats = data.orderStats;
                            }
                        },
                        error: function () {
                            alert("주문 통계를 불러오지 못했습니다.");
                        }
                    });
                },

                // 검색
                fnSearch() {

                    this.currentPage = 1;
                    this.fnList();

                },

                // 검색 초기화
                fnReset() {

                    this.keyword = "";
                    this.searchStatus = "";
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

                // 금액 포맷
                fnFormatNumber(value) {

                    return Number(value || 0).toLocaleString();

                },

                // 주문 상태 변경 (단건 / 일괄 공통)
                fnUpdateOrderStatus(orderIds, status) {

                    let self = this;

                    if (orderIds.length === 0) {
                        alert("주문을 선택해 주세요.");
                        return;
                    }

                    let message = orderIds.length > 1
                        ? `${orderIds.length}건의 주문을 상품 준비 상태로 변경하시겠습니까?`
                        : "주문 상태를 변경하시겠습니까?";

                    if (!confirm(message)) {
                        return;
                    }

                    $.ajax({
                        url: "/admin/order/updateStatus.dox",
                        type: "POST",
                        dataType: "json",
                        traditional: true,
                        data: {
                            orderIds: orderIds,
                            orderStatus: status
                        },

                        success: function (res) {

                            if (res.result === "success") {

                                alert("주문 상태가 변경되었습니다.");

                                // 선택 주문 초기화
                                self.selectedOrderIds = [];

                                // 현재 페이지, 검색어, 필터 유지하면서 목록 갱신
                                self.fnList();

                                // 통계 갱신
                                self.fnGetOrderStats();

                            } else {
                                alert(res.message || "주문 상태 변경에 실패했습니다.");
                            }
                        },

                        error: function (xhr, status, error) {
                            console.log(error);
                            alert("서버 통신 오류");
                        }
                    });
                },

                // 배송 정보 확인창 열기
                fnCreateShipment(order) {
                    this.selectedOrder = order;
                    this.trackingNumber = "";
                    this.showShipmentModal = true;
                },

                // 배송 생성 요청
                fnConfirmShipment() {

                    let self = this;

                    if (!self.selectedOrder) {
                        alert("배송할 주문을 선택해 주세요.");
                        return;
                    }

                    if (!self.trackingNumber) {
                        alert("운송장 번호를 입력해 주세요.");
                        return;
                    }

                    if (!confirm("입력한 운송장 번호로 배송을 등록하시겠습니까?")) {
                        return;
                    }

                    let param = Object.assign({}, self.selectedOrder, {
                        trackingNumber: self.trackingNumber
                    });

                    $.ajax({
                        url: "/shipment/create.dox",
                        type: "POST",
                        data: param,
                        dataType: "json",

                        success: function (res) {

                            if (res.result === "success") {

                                alert("배송 정보가 등록되었습니다.");

                                console.log("운송장 번호:", res.trackingNumber);
                                console.log("배송 조회 결과:", res.trackingInfo);

                                self.selectedOrder = null;
                                self.trackingNumber = "";
                                self.showShipmentModal = false;

                                self.fnList();

                            } else {
                                alert(res.message);
                            }
                        },

                        error: function (xhr, status, error) {
                            console.log(error);
                            alert("배송 등록 중 오류가 발생했습니다.");
                        }
                    });
                },
                // 주문 취소 승인 / 거절
                fnProcessCancel(order, action) {

                    let self = this;

                    if (!order.cancelId) {
                        alert("취소 요청 정보를 찾을 수 없습니다.");
                        return;
                    }

                    let message = action === "APPROVE"
                        ? "해당 주문의 취소를 승인하시겠습니까?"
                        : "해당 주문의 취소 요청을 거절하시겠습니까?";

                    if (!confirm(message)) {
                        return;
                    }

                    let adminMemo = prompt("관리자 처리 메모를 입력하세요.");

                    if (adminMemo === null) {
                        return;
                    }

                    $.ajax({
                        url: "/admin/order/processCancel.dox",
                        type: "POST",
                        dataType: "json",
                        data: {
                            cancelId: order.cancelId,
                            action: action,
                            adminMemo: adminMemo
                        },

                        success: function (res) {

                            if (res.result === "success") {
                                alert(res.message);
                                self.fnList();
                            } else {
                                alert(res.message || "취소 요청 처리에 실패했습니다.");
                            }

                        },

                        error: function () {
                            alert("서버 통신 오류");
                        }
                    });
                },

                // 현재 페이지의 결제 완료 주문 전체 선택 / 해제
                fnToggleAllPaid(event) {

                    if (event.target.checked) {

                        this.selectedOrderIds = [
                            ...new Set([
                                ...this.selectedOrderIds,
                                ...this.paidOrderIds
                            ])
                        ];

                    } else {

                        this.selectedOrderIds = this.selectedOrderIds.filter(
                            id => !this.paidOrderIds.includes(id)
                        );

                    }

                },

                // 반품 내용 입력 모달 열기
                fnCompleteReturn(order) {

                    this.selectedReturnOrder = order;
                    this.returnContent = "";
                    this.refundBankCode = "";
                    this.refundAccountNumber = "";
                    this.refundHolderName = "";
                    this.showReturnModal = true;

                },

                // 반품 완료 처리 요청
                fnConfirmReturn() {

                    let self = this;

                    if (!self.selectedReturnOrder) {
                        alert("반품할 주문을 찾을 수 없습니다.");
                        return;
                    }

                    if (!self.returnContent) {
                        alert("반품 내용을 입력해 주세요.");
                        return;
                    }

                    if (self.selectedReturnOrder.paymentProvider === "TOSS"
                        && self.selectedReturnOrder.paymentStatus === "DONE"
                        && (!/^[0-9]{2,3}$/.test(self.refundBankCode)
                            || !/^[0-9]{1,20}$/.test(self.refundAccountNumber)
                            || !self.refundHolderName.trim()
                            || self.refundHolderName.trim().length > 60)) {
                        alert("은행 코드, 숫자 계좌번호, 예금주를 입력해 주세요.");
                        return;
                    }

                    if (!confirm("입력한 내용으로 반품 및 환불을 완료하시겠습니까?")) {
                        return;
                    }

                    let order = self.selectedReturnOrder;

                    let param = {
                        orderId: order.orderId,
                        memberId: order.memberId,
                        refundAmount: order.finalAmount,
                        returnReason: "상품 반품",
                        returnContent: self.returnContent,
                        returnQuantity: 0,
                        refundReason: "상품 반품에 따른 환불",
                        refundBankCode: self.refundBankCode,
                        refundAccountNumber: self.refundAccountNumber,
                        refundHolderName: self.refundHolderName
                    };

                    $.ajax({

                        url: "/admin/order/completeReturn.dox",
                        type: "POST",
                        dataType: "json",
                        data: param,

                        success: function (res) {

                            if (res.result === "success") {

                                alert(res.message);

                                self.showReturnModal = false;
                                self.selectedReturnOrder = null;
                                self.returnContent = "";

                                self.fnList();
                                self.fnGetOrderStats();

                            } else {
                                alert(res.message || "반품 처리에 실패했습니다.");
                            }

                        },

                        error: function (xhr, status, error) {
                            console.log(error);
                            alert("반품 처리 중 서버 오류가 발생했습니다.");
                        }

                    });

                },

            },

            mounted() {

                this.fnList();
                this.fnGetOrderStats();

            }

        });

        app.mount("#app");

    </script>

    </html>