<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>모아몽 마이페이지</title>
        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
        <script src="/js/page-change.js"></script>
        <!-- 공통 레이아웃 CSS (헤더 · 사이드바 · 푸터 · 마이페이지) -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/sidebar.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/mypage/mypage.css">
    </head>

    <body>
        <%@ include file="/WEB-INF/common/header.jsp" %>

            <div id="app" class="mp-wrap">
                <% request.setAttribute("activeMenu", "home" ); %>
                    <%@ include file="/WEB-INF/common/mypageSidebar.jsp" %>

                        <main class="mp-content">
                            <div class="mp-head">
                                <h2>마이페이지</h2>
                                <span class="mp-breadcrumb">홈 &gt; 마이페이지</span>
                            </div>

                            <!-- 회원 프로필 요약 -->
                            <div class="mp-card">
                                <div style="display:flex; justify-content:space-between; align-items:center;">
                                    <div>
                                        <div
                                            style="font-size:18px; font-weight:700; display:flex; align-items:center; gap:8px;">
                                            <span>{{ member.memberName }}님</span>
                                            <span style="font-size:13px; font-weight:500; color:#94764b;">
                                                ({{ member.socialType ? member.socialType : member.loginId }})
                                            </span>
                                            <span
                                                style="font-size:11px; font-weight:700; padding:3px 10px; border-radius:999px; background:#f3eadc; color:#765a36; border:1px solid #dfd1bd;">
                                                {{ gradeInfo.gradeName }}
                                            </span>
                                        </div>
                                        <div style="font-size:13px; color:#85817b; margin-top:6px;">
                                            이메일: {{ member.email }}
                                            · 누적 실결제금액:
                                            <strong style="color:#5c5346;">
                                                {{ Number(gradeInfo.totalSpent || 0).toLocaleString() }}원
                                            </strong>
                                            · 포인트 적립률:
                                            <strong style="color:#E76F8A;">
                                                {{ Number(gradeInfo.pointRate || 0) }}%
                                            </strong>
                                        </div>
                                    </div>
                                    <button class="mp-btn mp-btn-gold" @click="fnGoEdit">내 정보 관리</button>
                                </div>

                                <!-- 다음 등급 달성 진행 바 -->
                                <div style="margin-top:14px; padding-top:12px; border-top:1px solid #efe7da;">
                                    <div
                                        style="display:flex; justify-content:space-between; font-size:12px; color:#5c5346; margin-bottom:6px;">
                                        <span v-if="gradeInfo.nextGradeName">
                                            다음 등급 <strong>{{ gradeInfo.nextGradeName }}</strong>까지 <strong>{{
                                                Number(gradeInfo.remainAmount).toLocaleString() }}원</strong> 남았습니다.
                                        </span>
                                        <span v-else>
                                            최고 등급 <strong>VIP</strong> 혜택을 이용 중입니다.
                                        </span>
                                        <span style="color:#94764b; font-weight:700;">{{ gradeInfo.progressPercent
                                            }}%</span>
                                    </div>
                                    <div
                                        style="width:100%; height:7px; background:#efe7da; border-radius:999px; overflow:hidden;">
                                        <div
                                            :style="{ width: gradeInfo.progressPercent + '%', height: '100%', background: '#94764b', transition: 'width 0.3s' }">
                                        </div>
                                    </div>
                                </div>
                            </div>


                            <!-- 핵심 메뉴 요약 카드 -->
                            <div style="display:grid; grid-template-columns:repeat(3, 1fr); gap:14px; margin-top:20px;">
                                <div class="mp-card" style="cursor:pointer; text-align:center;" @click="fnGoOrderList">
                                    <div style="font-size:12px; color:#85817b;">주문/배송</div>
                                    <div style="font-size:17px; font-weight:700; margin-top:6px;">주문 목록 &rarr;</div>
                                </div>
                                <div class="mp-card" style="cursor:pointer; text-align:center;" @click="fnGoCancelList">
                                    <div style="font-size:12px; color:#85817b;">취소/반품/환불</div>
                                    <div style="font-size:17px; font-weight:700; margin-top:6px;">반품 목록 &rarr;</div>
                                </div>
                                <div class="mp-card" style="cursor:pointer; text-align:center;" @click="fnGoAddress">
                                    <div style="font-size:12px; color:#85817b;">배송지 설정</div>
                                    <div style="font-size:17px; font-weight:700; margin-top:6px;">배송지 관리 &rarr;</div>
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
                    member: {
                        loginId: "",
                        memberName: "",
                        email: "",
                        role: "",
                        socialType: null,
                        memberId: ""
                    },
                    gradeInfo: {
                        gradeCode: "1",
                        gradeName: "BRONZE",
                        pointRate: 1,
                        totalSpent: 0,
                        nextGradeName: "SILVER",
                        remainAmount: 50000,
                        progressPercent: 0
                    },
                    cartCount: 0
                };
            },

            methods: {
                fnGetMyInfo() {
                    let self = this;

                    $.ajax({
                        url: "/member/myinfo.dox",
                        type: "POST",
                        dataType: "json",

                        success: function (data) {
                            if (data.result === "success") {

                                self.member = data.member || {};

                                if (data.gradeInfo) {
                                    self.gradeInfo = {
                                        ...self.gradeInfo,
                                        ...data.gradeInfo
                                    };
                                }

                            } else {
                                alert(data.message || "회원 정보를 불러오지 못했습니다.");
                            }
                        },

                        error: function (xhr) {
                            console.log(xhr.responseText);
                            alert("회원 정보 조회 중 오류가 발생했습니다.");
                        }
                    });
                },

                fnGoCart: function () {
                    location.href = "/cart/list.do";
                },
                fnGoMain: function () {
                    location.href = "/";
                },
                fnGoWishlist() {
                    location.href = "/wishlist/list.do";
                },
                fnGoPoint(memberId) {
                    pageChange("/point/history.do", { memberId: memberId })
                },
                fnGoCoupon(memberId) {
                    pageChange("/coupon/mylist.do", { memberId: memberId })
                },
                fnGoReview(memberId) {
                    pageChange("/review/myReview.do", { memberId: memberId })
                },
                fnGoEdit() { location.href = "/member/edit.do"; },
                fnGoOrderList() { location.href = "/order/list.do"; },
                fnGoCancelList() { location.href = "/order/cancel-list.do"; },
                fnGoAddress() { location.href = "/address/list.do"; }
            },
            mounted() {
                this.fnGetMyInfo();
                // 				    this.fnGetCartCount();
            }
        });
        app.mount('#app');
    </script>