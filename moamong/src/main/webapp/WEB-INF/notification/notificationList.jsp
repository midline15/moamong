<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="ko">
<head> 
    <meta charset="UTF-8">
    <title>모아몽 - 알림 센터</title>
    <script src="https://code.jquery.com/jquery-3.7.1.js"></script>
	<script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/sidebar.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/notification/notification.css">
</head>
<body>
    <%@ include file="/WEB-INF/common/header.jsp"%>

    <div id="app" class="noti-wrap">

    <!-- 좌측 사이드바 -->
    <aside class="noti-sidebar">
        <div class="noti-side-title">
            <strong>알림</strong>
            <span>NOTIFICATION</span>
        </div>
        <ul class="noti-side-menu">
            <li :class="{ active: tab === 'ALL' }">
                <a @click="fnChangeTab('ALL')">
                    전체 알림
                    <span class="noti-side-count" v-if="counts.unreadCount > 0">{{ counts.unreadCount }}</span>
                </a>
            </li>
            <li :class="{ active: tab === 'IMPORTANT' }"><a @click="fnChangeTab('IMPORTANT')">중요 알림</a></li>
            <li :class="{ active: tab === 'TRASH' }"><a @click="fnChangeTab('TRASH')">휴지통</a></li>
        </ul>
        <div class="noti-side-foot">
            중요 알림은 ♥ 로 찜해둘 수 있어요.<br>
            삭제한 알림은 휴지통에서 복원할 수 있습니다.
        </div>
    </aside>

    <main class="noti-main">

        <!-- 제목 -->
        <div class="noti-head">
            <h2>{{ tabTitle }}</h2>
            <div class="noti-breadcrumb">알림 &gt; {{ tabTitle }}</div>
        </div>

        <!-- 툴바 -->
        <div class="noti-toolbar">
            <div class="noti-toolbar-left">
                <label class="noti-check-all">
                    <input type="checkbox" v-model="isAllChecked" @change="fnToggleAll" :disabled="pagedList.length === 0"> 전체 선택
                </label>
                <template v-if="tab !== 'TRASH'">
                    <button class="noti-pill-btn" :disabled="selectedIds.length === 0" @click="fnActionSelected('TRASH')">삭제</button>
                    <button v-if="tab === 'ALL'" class="noti-pill-btn" :disabled="counts.unreadCount == 0" @click="fnActionAll('READ_ALL')">모두읽음</button>
                    <button v-if="tab !== 'IMPORTANT'" class="noti-pill-btn" :disabled="!canBulkLike" @click="fnBulkImportant('Y')">전체 찜 하기</button>
                    <button class="noti-pill-btn" :disabled="!canBulkUnlike" @click="fnBulkImportant('N')">전체 찜 해제</button>
                </template>
                <template v-else>
                    <button class="noti-pill-btn" :disabled="selectedIds.length === 0" @click="fnActionSelected('RESTORE')">복원</button>
                    <button class="noti-pill-btn" :disabled="selectedIds.length === 0" @click="fnActionSelected('DELETE_PERM')">삭제</button>
                    <button class="noti-pill-btn" :disabled="list.length === 0" @click="fnActionAll('DELETE_PERM')">비우기</button>
                    <button class="noti-pill-btn" :disabled="list.length === 0" @click="fnActionAll('RESTORE')">전체복원</button>
                </template>
            </div>
            <div class="noti-count">
                <span v-if="tab === 'ALL'">읽지 않은 알림 <strong>{{ counts.unreadCount }}</strong></span>
                <span v-else>전체 알림 <strong>{{ list.length }}</strong></span>
            </div>
        </div>

        <!-- 빈 상태 -->
        <div v-if="pagedList.length === 0" class="noti-row-card noti-empty">
            <div class="noti-empty-icon">🔔</div>
            <div class="noti-empty-title">현재 남아있는 알림이 없습니다.</div>
            <div class="noti-empty-desc">주문·배송 현황이나 최신 추천 선물을 확인해 보세요.</div>
            <div class="noti-empty-btns">
                <a href="/order/list.do" class="noti-pill-btn">주문 내역 보기</a>
                <a href="/" class="noti-pill-btn">메인으로 이동</a>
            </div>
        </div>

        <!-- 알림 목록 -->
        <div v-for="item in pagedList" :key="item.notificationId" class="noti-row-card"
             :class="{ 'is-read': item.isRead === 'Y' && tab !== 'TRASH',
                       'unread': item.isRead === 'N' && tab !== 'TRASH' }">
            <input type="checkbox" :value="item.notificationId" v-model="selectedIds">
            <div class="noti-cat-pill">{{ fnTypeLabel(item.notificationType) }}</div>

            <div class="noti-body" @click="fnReadOne(item)">
                <div class="noti-title">{{ item.notificationTitle }}</div>
                <div class="noti-content">{{ item.notificationContent }}</div>
                <div class="noti-time">{{ item.createdAt }}</div>
            </div>

            <div class="noti-actions">
                <span v-if="item.isRead === 'N' && tab !== 'TRASH'" class="noti-new-tag">new</span>
                <button v-if="tab !== 'TRASH'" type="button" class="noti-heart-btn" @click="fnToggleHeart(item)">
                    {{ item.isImportant === 'Y' ? '♥' : '♡' }}
                </button>
                <button type="button" class="noti-pill-btn" @click="fnSingleDelete(item.notificationId)">삭제</button>
            </div>
        </div>

        <!-- 페이징 -->
        <div v-if="totalPages > 1" class="noti-paging">
            <button class="noti-pill-btn" :disabled="page === 1" @click="page = 1">&laquo;</button>
            <button class="noti-pill-btn" :disabled="page === 1" @click="page--">&lsaquo;</button>
            <button v-for="p in totalPages" :key="p" class="noti-pill-btn" :class="{ on: p === page }" @click="page = p">{{ p }}</button>
            <button class="noti-pill-btn" :disabled="page === totalPages" @click="page++">&rsaquo;</button>
            <button class="noti-pill-btn" :disabled="page === totalPages" @click="page = totalPages">&raquo;</button>
        </div>
    </main>
</div>

    <%@ include file="/WEB-INF/common/footer.jsp"%>
</body>
</html>
<script>
    const app = Vue.createApp({
        data() {
            return { tab: "ALL", list: [], counts: { totalCount: 0, unreadCount: 0 }, selectedIds: [], page: 1, pageSize: 5 };
        },
        computed: {
            tabTitle() { return this.tab === "IMPORTANT" ? "중요 알림" : (this.tab === "TRASH" ? "휴지통" : "전체 알림"); },
            totalPages() { return Math.max(1, Math.ceil(this.list.length / this.pageSize)); },
            pagedList() { return this.list.slice((this.page - 1) * this.pageSize, this.page * this.pageSize); },
            isAllChecked: {
                get() { return this.pagedList.length > 0 && this.pagedList.every(i => this.selectedIds.includes(i.notificationId)); },
                set() {}
            }
        },
        methods: {
            fnTypeLabel(t) { 
                return { 
                    COUPON: "쿠폰", 
                    POINT: "포인트",
                    ORDER: "주문", 
                    DELIVERY: "배송 정보", 
                    RETURN: "반품", 
                    REVIEW: "리뷰",
                    SECURITY: "보안",
                    INQUIRY: "고객센터" 
                }[t] || t; 
            },

            fnLoad() {
                let self = this;
                $.post("/notification/list.dox", { tab: this.tab }, function(res) {
                    if (res.result === "success") {
                        self.list = res.list || [];
                        self.counts = res.counts || { totalCount: 0, unreadCount: 0 };
                        self.selectedIds = [];
                        if (self.page > self.totalPages) self.page = self.totalPages;
                    }
                });
            },
            fnChangeTab(t) { 
                this.tab = t; 
                this.page = 1; 
                this.fnLoad(); 
            },
            fnToggleAll(e) {
                const pageIds = this.pagedList.map(i => i.notificationId);
                this.selectedIds = e.target.checked ? pageIds : [];
            },
            fnGetTargetUrl(item) {
                const type = item.notificationType;
                const relId = item.relatedId;
                if (type === "COUPON") return "/coupon/mylist.do";
                if (type === "POINT") return "/point/history.do";
                if (type === "ORDER" || type === "DELIVERY") {
                    return relId ? ("/order/detail.do?orderId=" + relId) : "/order/list.do";
                }
                if (type === "RETURN") return "/order/cancel-list.do";
                if (type === "INQUIRY") return relId ? ("/inquiry/view.do?inqId=" + relId) : "/inquiry/list.do";
                if (type === "REVIEW") return "/review/myReview.do";
                if (type === "SECURITY") return "/member/edit.do";
                return null;
            },
            fnReadOne(item) {
                if (this.tab === "TRASH") return;
                const destUrl = this.fnGetTargetUrl(item);
                const goNext = () => {
                    if (destUrl) location.href = destUrl;
                    else this.fnLoad();
                };
                if (item.isRead === "Y") {
                    goNext();
                    return;
                }
                $.post("/notification/action.dox", {
                    type: "READ_ONE",
                    notificationId: item.notificationId
                }, goNext);
            },
            fnToggleHeart(item) {
                const next = item.isImportant === "Y" ? "N" : "Y";
                $.post("/notification/action.dox", {
                     type: "IMPORTANT",
                     ids: String(item.notificationId), 
                     isImportant: next 
                },
                this.fnLoad);
            },
            fnBulkImportant(val) {
                const targetIds = this.selectedIds.length > 0 ? this.selectedIds : this.pagedList.map(i => i.notificationId);
                if (targetIds.length === 0) return;
                $.post("/notification/action.dox", { type: "IMPORTANT", ids: targetIds.join(","), isImportant: val }, this.fnLoad);
            },
            fnSingleDelete(id) {
                const msg = this.tab === "TRASH" ? "이 알림을 영구 삭제하시겠습니까? 복구할 수 없습니다." : "이 알림을 휴지통으로 이동하시겠습니까?";
                if (!confirm(msg)) return;
                const act = this.tab === "TRASH" ? "DELETE_PERM" : "TRASH";
                $.post("/notification/action.dox", { type: act, ids: String(id) }, this.fnLoad);
            },
            fnActionSelected(type) {
                if (this.selectedIds.length === 0) { alert("항목을 먼저 선택해주세요."); return; }
                if (type === "TRASH" && !confirm("선택한 " + this.selectedIds.length + "건의 알림을 삭제하시겠습니까?")) return;
                if (type === "DELETE_PERM" && !confirm("선택한 " + this.selectedIds.length + "건의 알림을 영구 삭제하시겠습니까?")) return;
                $.post("/notification/action.dox", { type: type, ids: this.selectedIds.join(",") }, this.fnLoad);
            },
            fnActionAll(type) {
                if (type === "DELETE_PERM" && !confirm("휴지통의 모든 알림을 영구 삭제하시겠습니까?")) return;
                $.post("/notification/action.dox", { type: type }, this.fnLoad);
            }

        },
        computed: {
            tabTitle() { return this.tab === "IMPORTANT" ? "중요 알림" : (this.tab === "TRASH" ? "휴지통" : "전체 알림"); },
            totalPages() { return Math.max(1, Math.ceil(this.list.length / this.pageSize)); },
            pagedList() { return this.list.slice((this.page - 1) * this.pageSize, this.page * this.pageSize); },
            isAllChecked: {
                get() { return this.pagedList.length > 0 && this.pagedList.every(i => this.selectedIds.includes(i.notificationId)); },
                set() {}
            },
            targetItems() {
                return this.selectedIds.length > 0
                    ? this.pagedList.filter(i => this.selectedIds.includes(i.notificationId))
                    : this.pagedList;
            },
            canBulkLike() { return this.targetItems.some(i => i.isImportant !== "Y"); },
            canBulkUnlike() { return this.targetItems.some(i => i.isImportant === "Y"); }
        },
        mounted() { this.fnLoad(); }
    });
    app.mount("#app");
</script>
