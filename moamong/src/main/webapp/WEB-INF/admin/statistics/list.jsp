<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>매출통계</title>

        <script src="https://code.jquery.com/jquery-3.7.1.js"></script>
        <script src="https://cdn.jsdelivr.net/npm/apexcharts"></script>

        <!-- Flatpickr -->
        <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/flatpickr/dist/flatpickr.min.css">

        <link rel="stylesheet" href="/css/admin/adminLayout.css">
        <link rel="stylesheet" href="/css/admin/statistics/list.css">
    </head>

    <body>

        <%@ include file="/WEB-INF/common/adminHeader.jsp" %>

            <div class="adm-shell">

                <%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

                    <main class="adm-main">

                        <div id="app">

                            <div class="page-title">
                                <h3>매출통계</h3>
                            </div>

                            <div class="content-area">

                                <!-- 탭 메뉴 -->
                                <div class="statistics-tabs">
                                    <button type="button" class="statistics-tab active" data-tab="dashboard">
                                        대시보드
                                    </button>

                                    <button type="button" class="statistics-tab" data-tab="sales">
                                        매출 내역
                                    </button>
                                </div>

                                <!-- ==================================
                         1. 대시보드
                    =================================== -->
                                <section id="dashboard" class="statistics-content active">

                                    <div class="section-heading">
                                        <h4>매출 대시보드</h4>
                                        <p>매출 현황을 한눈에 확인할 수 있습니다.</p>
                                    </div>

                                    <!-- 기간 조회 -->
                                    <div class="period-search">

                                        <div class="period-buttons">
                                            <button type="button" class="period-btn" data-period="today">오늘</button>
                                            <button type="button" class="period-btn active" data-period="7days">최근
                                                7일</button>
                                            <button type="button" class="period-btn" data-period="thisMonth">이번
                                                달</button>
                                            <button type="button" class="period-btn"
                                                data-period="lastMonth">지난달</button>
                                        </div>

                                        <div class="date-search">
                                            <input type="text" id="startDate" placeholder="시작 날짜 선택" autocomplete="off">
                                            <span>~</span>
                                            <input type="text" id="endDate" placeholder="종료 날짜 선택" autocomplete="off">
                                            <button type="button" id="searchPeriodBtn">조회</button>
                                        </div>

                                    </div>

                                    <!-- 매출 요약 -->
                                    <div class="statistics-summary">

                                        <div class="summary-card">
                                            <span class="summary-label">오늘 매출</span>
                                            <strong id="todaySales">조회 중...</strong>
                                            <div id="todaySalesCompare" class="sales-compare"></div>
                                        </div>

                                        <div class="summary-card">
                                            <span class="summary-label">이번 달 매출</span>
                                            <strong id="monthSales">조회 중...</strong>
                                            <div id="monthSalesCompare" class="sales-compare"></div>
                                        </div>

                                        <div class="summary-card">
                                            <span class="summary-label">누적 매출</span>
                                            <strong id="totalSales">조회 중...</strong>
                                        </div>

                                        <div class="summary-card">
                                            <span class="summary-label">총 주문 건수</span>
                                            <strong id="totalOrders">조회 중...</strong>
                                            <div id="monthOrdersCompare" class="sales-compare"></div>
                                        </div>

                                    </div>

                                    <!-- 매출 추이 -->
                                    <div class="chart-section">

                                        <div class="section-heading">
                                            <h4>매출 추이</h4>
                                            <p>기간별 매출 변화를 확인합니다.</p>
                                        </div>

                                        <div id="salesTrendChart"></div>

                                    </div>

                                    <!-- 상품별 / 카테고리별 -->
                                    <div class="statistics-chart-grid">

                                        <div class="chart-section">

                                            <div class="section-heading">
                                                <h4>상품별 매출 순위</h4>
                                            </div>

                                            <div id="productSalesChart"></div>

                                        </div>

                                        <div class="chart-section">

                                            <div class="section-heading">
                                                <h4>카테고리별 매출 비중</h4>
                                            </div>

                                            <div id="categorySalesChart"></div>

                                        </div>

                                    </div>

                                    <!-- 회원가입 / 패키지별 매출 -->
                                    <div class="statistics-chart-grid">

                                        <div class="chart-section">

                                            <div class="section-heading">
                                                <h4>회원가입 추이</h4>
                                                <p>기간별 신규 가입 회원 수를 확인합니다.</p>
                                            </div>

                                            <div id="memberJoinTrendChart"></div>

                                        </div>

                                        <div class="chart-section">

                                            <div class="section-heading">
                                                <h4>패키지별 매출 순위</h4>
                                                <p>패키지 상품별 매출 순위를 확인합니다.</p>
                                            </div>

                                            <div id="packageSalesChart"></div>

                                        </div>

                                    </div>

                                </section>

                                <!-- ==================================
                         2. 매출 내역
                    =================================== -->
                                <section id="sales" class="statistics-content">

                                    <div class="section-heading">
                                        <h4>매출 내역</h4>
                                        <p>주문별 결제 금액과 주문 상태를 확인합니다.</p>
                                    </div>

                                    <!-- 기간 조회 -->
                                    <div class="period-search">

                                        <div class="date-search">
                                            <input type="text" id="salesStartDate" placeholder="시작 날짜 선택"
                                                autocomplete="off">
                                            <span>~</span>
                                            <input type="text" id="salesEndDate" placeholder="종료 날짜 선택"
                                                autocomplete="off">
                                            <button type="button" id="salesSearchBtn">조회</button>
                                        </div>

                                    </div>

                                    <!-- 매출 목록 -->
                                    <div class="table-section">

                                        <table class="statistics-table">

                                            <thead>
                                                <tr>
                                                    <th>주문번호</th>
                                                    <th>주문자</th>
                                                    <th>주문일</th>
                                                    <th>상품명</th>
                                                    <th>결제금액</th>
                                                    <th>결제수단</th>
                                                    <th>주문 상태</th>
                                                </tr>
                                            </thead>

                                            <tbody id="salesTableBody">
                                                <tr>
                                                    <td colspan="6">매출 데이터를 불러오는 중입니다.</td>
                                                </tr>
                                            </tbody>

                                        </table>

                                    </div>

                                    <!-- 페이지 이동 -->
                                    <div id="salesPagination" class="sales-pagination"></div>

                                </section>

                            </div>

                        </div>

                    </main>

            </div>

            <!-- Flatpickr JS -->
            <script src="https://cdn.jsdelivr.net/npm/flatpickr"></script>
            <script src="https://cdn.jsdelivr.net/npm/flatpickr/dist/l10n/ko.js"></script>

            <!-- ==================================
         매출통계 JavaScript
    =================================== -->
            <script>

                $(document).ready(function () {

                    // 차트 객체
                    let salesTrendChart = null;
                    let productSalesChart = null;
                    let categorySalesChart = null;
                    let memberJoinTrendChart = null;
                    let packageSalesChart = null;

                    // 매출 내역 현재 페이지
                    let salesPageNo = 1;

                    // 페이지당 조회 건수
                    const salesPageSize = 10;

                    // ==================================
                    // 날짜 선택창 초기화
                    // ==================================

                    flatpickr.localize(flatpickr.l10ns.ko);

                    // 대시보드 종료일 선택창
                    const dashboardEndPicker = flatpickr("#endDate", {
                        dateFormat: "Y-m-d",
                        allowInput: false
                    });

                    // 대시보드 시작일 선택창
                    const dashboardStartPicker = flatpickr("#startDate", {
                        dateFormat: "Y-m-d",
                        allowInput: false,

                        onChange: function (selectedDates) {

                            const startDate = selectedDates[0] || null;

                            dashboardEndPicker.set("minDate", startDate);

                            if (
                                startDate &&
                                dashboardEndPicker.selectedDates[0] &&
                                dashboardEndPicker.selectedDates[0] < startDate
                            ) {
                                dashboardEndPicker.clear();
                            }
                        }
                    });

                    // 매출 내역 종료일 선택창
                    const salesEndPicker = flatpickr("#salesEndDate", {
                        dateFormat: "Y-m-d",
                        allowInput: false
                    });

                    // 매출 내역 시작일 선택창
                    const salesStartPicker = flatpickr("#salesStartDate", {
                        dateFormat: "Y-m-d",
                        allowInput: false,

                        onChange: function (selectedDates) {

                            const startDate = selectedDates[0] || null;

                            salesEndPicker.set("minDate", startDate);

                            if (
                                startDate &&
                                salesEndPicker.selectedDates[0] &&
                                salesEndPicker.selectedDates[0] < startDate
                            ) {
                                salesEndPicker.clear();
                            }
                        }
                    });

                    // 날짜를 YYYY-MM-DD 형식으로 변환
                    function formatDate(date) {

                        let year = date.getFullYear();
                        let month = String(date.getMonth() + 1).padStart(2, '0');
                        let day = String(date.getDate()).padStart(2, '0');

                        return year + '-' + month + '-' + day;
                    }

                    // 금액을 원화 형식으로 표시
                    function formatMoney(value) {

                        return Number(value || 0).toLocaleString('ko-KR') + '원';
                    }

                    // 전일 또는 전월 대비 증감률 표시
                    function formatCompare(currentValue, previousValue, label) {

                        let current = Number(currentValue || 0);
                        let previous = Number(previousValue || 0);

                        let style = 'font-size: 12px; margin-top: 8px; font-weight: 600;';

                        // 비교 기준 금액이 0인 경우
                        if (previous === 0) {

                            if (current === 0) {
                                return '<span style="' + style + ' color: #777;">0% ' + label + '</span>';
                            }

                            return '<span style="' + style + ' color: #20A68B;">신규 발생 · ' + label + '</span>';
                        }

                        // 증감률 계산
                        let rate = ((current - previous) / previous) * 100;
                        let roundedRate = Math.abs(rate).toFixed(1);

                        // 증가한 경우
                        if (rate > 0) {
                            return '<span style="' + style + ' color: #20A68B;">▲ ' + roundedRate + '% ' + label + '</span>';
                        }

                        // 감소한 경우
                        if (rate < 0) {
                            return '<span style="' + style + ' color: #E05252;">▼ ' + roundedRate + '% ' + label + '</span>';
                        }

                        // 변동이 없는 경우
                        return '<span style="' + style + ' color: #777;">0% ' + label + '</span>';
                    }

                    // 주문 상태 한글 표시
                    function getOrderStatus(status) {

                        if (status === 'PAID') {
                            return '결제 완료';
                        }

                        if (status === '배송중') {
                            return '배송중';
                        }

                        if (status === 'DELIVERED') {
                            return '배송 완료';
                        }

                        return status || '-';
                    }

                    // 결제수단 표시
                    function getPaymentMethod(method) {

                        if (!method) {
                            return '-';
                        }

                        return method;
                    }

                    // 탭 전환
                    $('.statistics-tab').on('click', function () {

                        let selectedTab = $(this).data('tab');

                        $('.statistics-tab').removeClass('active');
                        $(this).addClass('active');

                        $('.statistics-content').removeClass('active');
                        $('#' + selectedTab).addClass('active');

                        // 매출 내역 탭을 열면 데이터 조회
                        if (selectedTab === 'sales') {

                            salesPageNo = 1;
                            loadSalesList();
                        }

                    });

                    // ==================================
                    // 대시보드 기간 버튼
                    // ==================================

                    $('.period-btn').on('click', function () {

                        $('.period-btn').removeClass('active');
                        $(this).addClass('active');

                        let period = $(this).data('period');

                        let today = new Date();
                        let startDate = new Date(today);
                        let endDate = new Date(today);

                        if (period === 'today') {

                            startDate = new Date(today);
                            endDate = new Date(today);

                        } else if (period === '7days') {

                            startDate.setDate(today.getDate() - 6);

                        } else if (period === 'thisMonth') {

                            startDate = new Date(
                                today.getFullYear(),
                                today.getMonth(),
                                1
                            );

                        } else if (period === 'lastMonth') {

                            startDate = new Date(
                                today.getFullYear(),
                                today.getMonth() - 1,
                                1
                            );

                            endDate = new Date(
                                today.getFullYear(),
                                today.getMonth(),
                                0
                            );
                        }

                        // 이전 조회에서 설정된 날짜 제한 초기화
                        dashboardEndPicker.set('minDate', null);
                        dashboardEndPicker.set('maxDate', null);

                        // 계산한 날짜를 YYYY-MM-DD 형식으로 변환
                        let startDateText = formatDate(startDate);
                        let endDateText = formatDate(endDate);

                        // Flatpickr 날짜 반영
                        dashboardStartPicker.setDate(startDateText, false, 'Y-m-d');
                        dashboardEndPicker.setDate(endDateText, false, 'Y-m-d');

                        // 입력창에도 날짜를 직접 반영
                        $('#startDate').val(startDateText);
                        $('#endDate').val(endDateText);

                        // 종료일은 시작일보다 빠를 수 없도록 설정
                        dashboardEndPicker.set('minDate', startDateText);

                        // 날짜가 정상적으로 들어갔는지 확인
                        console.log('시작일:', $('#startDate').val());
                        console.log('종료일:', $('#endDate').val());

                        // 대시보드 조회
                        loadDashboard();
                    });

                    // ==================================
                    // 대시보드 데이터 조회
                    // ==================================

                    function loadDashboard() {

                        let startDate = $('#startDate').val();
                        let endDate = $('#endDate').val();

                        if (!startDate || !endDate) {

                            alert('조회할 시작일과 종료일을 선택해 주세요.');
                            return;
                        }

                        if (startDate > endDate) {

                            alert('시작일은 종료일보다 늦을 수 없습니다.');
                            return;
                        }

                        $.ajax({

                            url: '/statistics/dashboard.dox',
                            type: 'POST',

                            data: {
                                startDate: startDate,
                                endDate: endDate
                            },

                            success: function (result) {

                                // ==================================
                                // 매출 및 주문 요약 데이터
                                // ==================================

                                // 오늘, 어제 매출 데이터
                                let todaySales = result.todaySales || {};
                                let yesterdaySales = result.yesterdaySales || {};

                                // 이번 달, 지난달 매출 데이터
                                let monthSales = result.thisMonthSales || {};
                                let lastMonthSales = result.lastMonthSales || {};

                                // 누적 매출 데이터
                                let totalSales = result.totalSales || {};

                                // 이번 달, 지난달 주문 건수
                                let thisMonthOrderCount = Number(result.thisMonthOrderCount || 0);
                                let lastMonthOrderCount = Number(result.lastMonthOrderCount || 0);

                                // 오늘 매출
                                $('#todaySales').text(
                                    formatMoney(todaySales.salesAmount)
                                );

                                // 어제 대비 오늘 매출 증감률
                                $('#todaySalesCompare').html(
                                    formatCompare(
                                        todaySales.salesAmount,
                                        yesterdaySales.salesAmount,
                                        '어제 대비'
                                    )
                                );

                                // 이번 달 매출
                                $('#monthSales').text(
                                    formatMoney(monthSales.salesAmount)
                                );

                                // 지난달 대비 이번 달 매출 증감률
                                $('#monthSalesCompare').html(
                                    formatCompare(
                                        monthSales.salesAmount,
                                        lastMonthSales.salesAmount,
                                        '지난달 대비'
                                    )
                                );

                                // 누적 매출
                                $('#totalSales').text(
                                    formatMoney(totalSales.salesAmount)
                                );

                                // 전체 누적 주문 건수
                                $('#totalOrders').text(
                                    Number(result.totalOrderCount || 0).toLocaleString('ko-KR') + '건'
                                );

                                // 이번 달 주문 건수 및 지난달 대비 증감률
                                $('#monthOrdersCompare').html(
                                    '<div style="font-size: 12px; margin-top: 8px; color: #555D6D;">' +
                                    '이번 달 주문 ' + thisMonthOrderCount.toLocaleString('ko-KR') + '건' +
                                    '</div>' +
                                    formatCompare(
                                        thisMonthOrderCount,
                                        lastMonthOrderCount,
                                        '지난달 대비'
                                    )
                                );

                                // 기존 차트 객체 정리
                                if (salesTrendChart) {
                                    salesTrendChart.destroy();
                                }

                                if (productSalesChart) {
                                    productSalesChart.destroy();
                                }

                                if (categorySalesChart) {
                                    categorySalesChart.destroy();
                                }

                                if (memberJoinTrendChart) {
                                    memberJoinTrendChart.destroy();
                                }

                                if (packageSalesChart) {
                                    packageSalesChart.destroy();
                                }

                                // ==================================
                                // 매출 추이 차트
                                // ==================================

                                let trendList = result.salesTrend || [];

                                salesTrendChart = new ApexCharts(
                                    document.querySelector('#salesTrendChart'),
                                    {
                                        chart: {
                                            type: 'area',
                                            height: 350,
                                            toolbar: { show: false },
                                            zoom: { enabled: false },
                                            fontFamily: 'Pretendard, sans-serif'
                                        },

                                        colors: ['#526FE5'],

                                        series: [{
                                            name: '매출',
                                            data: trendList.map(function (item) {
                                                return Number(item.salesAmount || 0);
                                            })
                                        }],

                                        xaxis: {
                                            categories: trendList.map(function (item) {
                                                return item.salesDate;
                                            }),
                                            axisBorder: { show: false },
                                            axisTicks: { show: false },
                                            labels: {
                                                style: {
                                                    colors: '#555D6D',
                                                    fontSize: '12px'
                                                }
                                            }
                                        },

                                        yaxis: {
                                            labels: {
                                                formatter: function (value) {
                                                    return value.toLocaleString('ko-KR') + '원';
                                                },
                                                style: { colors: '#555D6D' }
                                            }
                                        },

                                        stroke: {
                                            curve: 'smooth',
                                            width: 4
                                        },

                                        fill: {
                                            type: 'gradient',
                                            gradient: {
                                                shadeIntensity: 0.5,
                                                opacityFrom: 0.38,
                                                opacityTo: 0.03,
                                                stops: [0, 90, 100]
                                            }
                                        },

                                        markers: {
                                            size: 5,
                                            colors: ['#FFFFFF'],
                                            strokeColors: '#526FE5',
                                            strokeWidth: 3,
                                            hover: { size: 8 }
                                        },

                                        grid: {
                                            borderColor: '#E5EAF2',
                                            strokeDashArray: 4,
                                            padding: {
                                                left: 12,
                                                right: 20
                                            }
                                        },

                                        tooltip: {
                                            theme: 'light',
                                            y: {
                                                formatter: function (value) {
                                                    return value.toLocaleString('ko-KR') + '원';
                                                }
                                            }
                                        },

                                        dataLabels: {
                                            enabled: false
                                        },

                                        noData: {
                                            text: '매출 데이터가 없습니다.'
                                        }
                                    }
                                );

                                salesTrendChart.render();

                                // ==================================
                                // 상품별 매출 순위 차트
                                // ==================================

                                let productList = result.productSalesRank || [];

                                productSalesChart = new ApexCharts(
                                    document.querySelector('#productSalesChart'),
                                    {
                                        chart: {
                                            type: 'bar',
                                            height: 350,
                                            toolbar: { show: false },
                                            fontFamily: 'Pretendard, sans-serif'
                                        },

                                        colors: [
                                            '#526FE5',
                                            '#20A68B',
                                            '#F0A43A',
                                            '#9270D6',
                                            '#E66F83',
                                            '#36A6C8',
                                            '#77B85A',
                                            '#E78345'
                                        ],

                                        series: [{
                                            name: '매출',
                                            data: productList.map(function (item) {
                                                return Number(item.salesAmount || 0);
                                            })
                                        }],

                                        plotOptions: {
                                            bar: {
                                                horizontal: true,
                                                distributed: true,
                                                borderRadius: 6,
                                                borderRadiusApplication: 'end',
                                                barHeight: '65%'
                                            }
                                        },

                                        dataLabels: {
                                            enabled: true,
                                            textAnchor: 'start',
                                            offsetX: 8,
                                            formatter: function (value) {
                                                return value.toLocaleString('ko-KR') + '원';
                                            },
                                            style: {
                                                fontSize: '11px',
                                                colors: ['#292F3B']
                                            }
                                        },

                                        xaxis: {
                                            categories: productList.map(function (item) {
                                                return item.productName;
                                            }),
                                            labels: {
                                                formatter: function (value) {
                                                    return Number(value).toLocaleString('ko-KR');
                                                },
                                                style: { colors: '#555D6D' }
                                            },
                                            axisBorder: { show: false },
                                            axisTicks: { show: false }
                                        },

                                        yaxis: {
                                            labels: {
                                                style: {
                                                    colors: '#343B49',
                                                    fontSize: '12px'
                                                },
                                                maxWidth: 120
                                            }
                                        },

                                        grid: {
                                            borderColor: '#E5EAF2',
                                            strokeDashArray: 4
                                        },

                                        legend: {
                                            show: false
                                        },

                                        tooltip: {
                                            y: {
                                                formatter: function (value) {
                                                    return value.toLocaleString('ko-KR') + '원';
                                                }
                                            }
                                        },

                                        noData: {
                                            text: '매출 데이터가 없습니다.'
                                        }
                                    }
                                );

                                productSalesChart.render();

                                // ==================================
                                // 카테고리별 매출 비중 차트
                                // ==================================

                                let categoryList = result.categorySales || [];

                                categorySalesChart = new ApexCharts(
                                    document.querySelector('#categorySalesChart'),
                                    {
                                        chart: {
                                            type: 'donut',
                                            height: 350,
                                            fontFamily: 'Pretendard, sans-serif'
                                        },

                                        colors: [
                                            '#526FE5',
                                            '#20A68B',
                                            '#F0A43A',
                                            '#9270D6',
                                            '#E66F83',
                                            '#36A6C8',
                                            '#77B85A',
                                            '#E78345',
                                            '#D65C9A',
                                            '#637A99'
                                        ],

                                        series: categoryList.map(function (item) {
                                            return Number(item.salesAmount || 0);
                                        }),

                                        labels: categoryList.map(function (item) {
                                            return item.categoryName;
                                        }),

                                        stroke: {
                                            width: 3,
                                            colors: ['#FFFFFF']
                                        },

                                        plotOptions: {
                                            pie: {
                                                expandOnClick: true,
                                                donut: {
                                                    size: '68%',
                                                    labels: {
                                                        show: true,
                                                        name: {
                                                            show: true,
                                                            fontSize: '13px',
                                                            color: '#555D6D',
                                                            offsetY: -8
                                                        },
                                                        value: {
                                                            show: true,
                                                            fontSize: '20px',
                                                            fontWeight: 700,
                                                            color: '#292F3B',
                                                            formatter: function (value) {
                                                                return Number(value).toLocaleString('ko-KR') + '원';
                                                            }
                                                        },
                                                        total: {
                                                            show: true,
                                                            label: '전체 매출',
                                                            fontSize: '13px',
                                                            color: '#555D6D',
                                                            formatter: function (w) {
                                                                let total = w.globals.seriesTotals.reduce(
                                                                    function (sum, value) {
                                                                        return sum + value;
                                                                    }, 0
                                                                );

                                                                return total.toLocaleString('ko-KR') + '원';
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },

                                        dataLabels: {
                                            enabled: true,
                                            formatter: function (value) {
                                                return value.toFixed(1) + '%';
                                            },
                                            style: {
                                                fontSize: '12px',
                                                fontWeight: 600
                                            },
                                            dropShadow: { enabled: false }
                                        },

                                        legend: {
                                            position: 'bottom',
                                            horizontalAlign: 'center',
                                            fontSize: '12px',
                                            labels: { colors: '#343B49' },
                                            itemMargin: {
                                                horizontal: 8,
                                                vertical: 5
                                            }
                                        },

                                        tooltip: {
                                            y: {
                                                formatter: function (value) {
                                                    return value.toLocaleString('ko-KR') + '원';
                                                }
                                            }
                                        },

                                        noData: {
                                            text: '매출 데이터가 없습니다.'
                                        }
                                    }
                                );

                                categorySalesChart.render();

                                // ==================================
                                // 회원가입 추이 차트
                                // ==================================

                                let memberJoinList = result.memberJoinTrend || [];

                                memberJoinTrendChart = new ApexCharts(
                                    document.querySelector('#memberJoinTrendChart'),
                                    {
                                        chart: {
                                            type: 'bar',
                                            height: 300,
                                            toolbar: { show: false },
                                            fontFamily: 'Pretendard, sans-serif'
                                        },

                                        colors: ['#20A68B'],

                                        series: [{
                                            name: '신규 가입 회원',
                                            data: memberJoinList.map(function (item) {
                                                return Number(item.joinCount || 0);
                                            })
                                        }],

                                        xaxis: {
                                            categories: memberJoinList.map(function (item) {
                                                return String(item.joinDate || '').substring(0, 10);
                                            }),
                                            labels: {
                                                style: { colors: '#555D6D' }
                                            }
                                        },

                                        yaxis: {
                                            min: 0,
                                            forceNiceScale: true,
                                            labels: {
                                                formatter: function (value) {
                                                    return Math.round(value) + '명';
                                                },
                                                style: { colors: '#555D6D' }
                                            }
                                        },

                                        plotOptions: {
                                            bar: {
                                                borderRadius: 5,
                                                columnWidth: '45%'
                                            }
                                        },

                                        dataLabels: {
                                            enabled: true,
                                            formatter: function (value) {
                                                return value + '명';
                                            },
                                            style: {
                                                colors: ['#292F3B']
                                            }
                                        },

                                        grid: {
                                            borderColor: '#E5EAF2',
                                            strokeDashArray: 4
                                        },

                                        tooltip: {
                                            y: {
                                                formatter: function (value) {
                                                    return value + '명';
                                                }
                                            }
                                        },

                                        noData: {
                                            text: '회원가입 데이터가 없습니다.'
                                        }
                                    }
                                );

                                memberJoinTrendChart.render();

                                // ==================================
                                // 패키지별 매출 순위 차트
                                // ==================================

                                let packageList = result.packageSalesRank || [];

                                packageSalesChart = new ApexCharts(
                                    document.querySelector('#packageSalesChart'),
                                    {
                                        chart: {
                                            type: 'bar',
                                            height: 300,
                                            toolbar: { show: false },
                                            fontFamily: 'Pretendard, sans-serif'
                                        },

                                        colors: [
                                            '#E69A45',
                                            '#526FE5',
                                            '#20A68B',
                                            '#9B72CF',
                                            '#E56B83'
                                        ],

                                        series: [{
                                            name: '매출액',
                                            data: packageList.map(function (item) {
                                                return Number(item.salesAmount || 0);
                                            })
                                        }],

                                        plotOptions: {
                                            bar: {
                                                horizontal: true,
                                                distributed: true,
                                                borderRadius: 5,
                                                barHeight: '55%'
                                            }
                                        },

                                        xaxis: {
                                            categories: packageList.map(function (item) {
                                                return item.packageName;
                                            }),
                                            labels: {
                                                style: { colors: '#555D6D' }
                                            }
                                        },

                                        yaxis: {
                                            labels: {
                                                style: { colors: '#343B49' },
                                                maxWidth: 120
                                            }
                                        },

                                        dataLabels: {
                                            enabled: true,
                                            formatter: function (value) {
                                                return Math.round(value).toLocaleString('ko-KR') + '원';
                                            },
                                            style: {
                                                colors: ['#292F3B']
                                            }
                                        },

                                        grid: {
                                            borderColor: '#E5EAF2',
                                            strokeDashArray: 4
                                        },

                                        legend: {
                                            show: false
                                        },

                                        tooltip: {
                                            y: {
                                                formatter: function (value) {
                                                    return Math.round(value).toLocaleString('ko-KR') + '원';
                                                }
                                            }
                                        },

                                        noData: {
                                            text: '패키지 매출 데이터가 없습니다.'
                                        }
                                    }
                                );

                                packageSalesChart.render();

                            },

                            error: function (xhr, status, error) {

                                console.error('대시보드 조회 실패:', error);
                                console.error('응답 내용:', xhr.responseText);

                                alert('매출 통계 데이터를 불러오지 못했습니다.');
                            }

                        });

                    }

                    // 대시보드 직접 날짜 조회
                    $('#searchPeriodBtn').on('click', function () {

                        $('.period-btn').removeClass('active');

                        loadDashboard();
                    });

                    // ==================================
                    // 매출 내역 조회
                    // ==================================

                    function loadSalesList() {

                        let startDate = $('#salesStartDate').val();
                        let endDate = $('#salesEndDate').val();

                        if (startDate && endDate && startDate > endDate) {

                            alert('시작일은 종료일보다 늦을 수 없습니다.');
                            return;
                        }

                        // 조회 중 표시
                        $('#salesTableBody').html(
                            '<tr><td colspan="6">매출 데이터를 불러오는 중입니다.</td></tr>'
                        );

                        $.ajax({

                            url: '/statistics/salesList.dox',
                            type: 'POST',

                            data: {
                                startDate: startDate,
                                endDate: endDate,
                                pageNo: salesPageNo
                            },

                            success: function (result) {

                                let list = result.list || [];
                                let totalCount = Number(result.totalCount || 0);
                                let pageNo = Number(result.pageNo || 1);
                                let pageSize = Number(result.pageSize || salesPageSize);

                                $('#salesTableBody').empty();

                                // 조회 결과가 없는 경우
                                if (list.length === 0) {

                                    $('#salesTableBody').append(
                                        $('<tr>').append(
                                            $('<td>')
                                                .attr('colspan', 6)
                                                .text('조회된 매출 내역이 없습니다.')
                                        )
                                    );

                                    $('#salesPagination').empty();

                                    return;
                                }

                                // 매출 목록 출력
                                list.forEach(function (item) {

                                    let row = $('<tr>');

                                    row.append(
                                        $('<td>').text(item.orderNumber || '-')
                                    );

                                    // 주문자 이름
                                    row.append(
                                        $('<td>').text(item.memberName || '-')
                                    );

                                    row.append(
                                        $('<td>').text(item.orderedAt || '-')
                                    );

                                    row.append(
                                        $('<td>').text(item.productNames || '-')
                                    );

                                    row.append(
                                        $('<td>').text(formatMoney(item.finalAmount))
                                    );

                                    row.append(
                                        $('<td>').text(getPaymentMethod(item.paymentMethod))
                                    );

                                    row.append(
                                        $('<td>').text(getOrderStatus(item.orderStatus))
                                    );

                                    $('#salesTableBody').append(row);

                                });

                                // 페이지 버튼 생성
                                renderSalesPagination(totalCount, pageNo, pageSize);

                            },

                            error: function (xhr, status, error) {

                                console.error('매출 내역 조회 실패:', error);
                                console.error('응답 내용:', xhr.responseText);

                                $('#salesTableBody').html(
                                    '<tr><td colspan="6">매출 내역을 불러오지 못했습니다.</td></tr>'
                                );

                                $('#salesPagination').empty();
                            }

                        });

                    }

                    // ==================================
                    // 매출 내역 페이지 버튼
                    // ==================================

                    function renderSalesPagination(totalCount, pageNo, pageSize) {

                        let totalPages = Math.ceil(totalCount / pageSize);

                        $('#salesPagination').empty();

                        if (totalPages <= 1) {
                            return;
                        }

                        let pagination = $('<div>').addClass('sales-pagination-inner');

                        // 이전 버튼
                        let prevButton = $('<button>')
                            .attr('type', 'button')
                            .addClass('sales-page-btn')
                            .text('이전');

                        if (pageNo <= 1) {
                            prevButton.prop('disabled', true);
                        }

                        prevButton.on('click', function () {

                            if (salesPageNo > 1) {

                                salesPageNo--;
                                loadSalesList();
                            }

                        });

                        pagination.append(prevButton);

                        // 페이지 번호
                        for (let i = 1; i <= totalPages; i++) {

                            let pageButton = $('<button>')
                                .attr('type', 'button')
                                .addClass('sales-page-btn')
                                .text(i);

                            if (i === pageNo) {
                                pageButton.addClass('active');
                            }

                            pageButton.on('click', function () {

                                salesPageNo = i;
                                loadSalesList();
                            });

                            pagination.append(pageButton);
                        }

                        // 다음 버튼
                        let nextButton = $('<button>')
                            .attr('type', 'button')
                            .addClass('sales-page-btn')
                            .text('다음');

                        if (pageNo >= totalPages) {
                            nextButton.prop('disabled', true);
                        }

                        nextButton.on('click', function () {

                            if (salesPageNo < totalPages) {

                                salesPageNo++;
                                loadSalesList();
                            }

                        });

                        pagination.append(nextButton);

                        $('#salesPagination').append(pagination);
                    }

                    // 매출 내역 기간 검색
                    $('#salesSearchBtn').on('click', function () {

                        salesPageNo = 1;
                        loadSalesList();
                    });

                    // ==================================
                    // 최초 페이지 진입
                    // ==================================

                    let today = new Date();

                    let start = new Date(today);
                    start.setDate(today.getDate() - 6);

                    // Flatpickr에 기본 날짜 설정
                    dashboardStartPicker.setDate(start, false);
                    dashboardEndPicker.setDate(today, false);

                    // 종료일 최소 날짜 설정
                    dashboardEndPicker.set('minDate', start);

                    // 대시보드 자동 조회
                    loadDashboard();

                });

            </script>

    </body>

    </html>