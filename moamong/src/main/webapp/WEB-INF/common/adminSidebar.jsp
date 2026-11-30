
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <% Object admFwd=request.getAttribute("jakarta.servlet.forward.request_uri"); 
        String admUri=(admFwd !=null) ? admFwd.toString() : request.getRequestURI();
        boolean admMember=admUri.contains("/admin/member");
        boolean admProduct=admUri.contains("/admin/product");
        boolean admGiftPackage=admUri.contains("/admin/package");
        boolean admOrder=admUri.contains("/admin/order");
        boolean admShipment=admUri.contains("/admin/shipment");
        boolean admCoupon=admUri.contains("/admin/coupon") || admUri.contains("/coupon/"); 
        boolean admEvent=admUri.contains("/admin/event"); 
        boolean admPolicy=admUri.contains("/admin/policy"); 
        boolean admReview=admUri.contains("/admin/review");
        boolean admStatistics = admUri.contains("/admin/statistics"); %>
        <aside class="adm-sidebar">
            <div class="adm-side-title">관리자 페이지<span>ADMIN</span></div>
            <ul class="adm-side-menu">
                <li class="<%= admMember ? " active" : "" %>"><a href="/admin/member/list.do">회원 관리</a></li>
                <li class="<%= admProduct ? " active" : "" %>"><a href="/admin/product/list.do">상품(단품) 관리</a></li>
                <li class="<%= admGiftPackage ? " active" : "" %>"><a href="/admin/package/list.do">상품(패키지) 관리</a>
                </li>
                <li class="<%= admOrder ? " active" : "" %>"><a href="/admin/order/list.do">주문 관리</a></li>
                <!-- <li class="pending"><a href="/admin/shipment/list.do">배송 관리</a></li> -->
                <!-- <li class="pending"><a href="javascript:void(0)">재고 관리</a></li> -->
                <li class="<%= admReview ? " active" : "" %>"><a href="/admin/review/list.do">리뷰 및 문의</a></li>
                <li class="<%= admCoupon ? " active" : "" %>"><a href="/admin/coupon/list.do">쿠폰 관리</a></li>
                <li class="<%= admEvent ? " active" : "" %>"><a href="/admin/event/list.do">이벤트 관리</a></li>
                <li class="<%= admPolicy ? " active" : "" %>"><a href="/admin/policy/list.do">운영정책 관리</a></li>
                <li class="<%= admStatistics ? "active" : "" %>"><a href="/admin/statistics/list.do">매출 통계</a></li>
            </ul>
        </aside>
