
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<!DOCTYPE html>
<html lang="ko">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>운영정책 관리</title>

    <link rel="stylesheet" href="/css/admin/adminLayout.css">
    <link rel="stylesheet" href="/css/admin/policy/list.css">
</head>

<body>

    <%@ include file="/WEB-INF/common/adminHeader.jsp"%>

    <div class="adm-shell">

        <%@ include file="/WEB-INF/common/adminSidebar.jsp"%>

        <main class="adm-main">

            <div class="policy-container">

                <h2>운영정책 관리</h2>

                <!-- 정책 메뉴 -->
                <div class="policy-tabs">

                    <button type="button" class="policy-tab active" onclick="changePolicyTab(this, 'TERMS')">
                        이용약관 관리
                    </button>

                    <button type="button" class="policy-tab" onclick="changePolicyTab(this, 'PRIVACY')">
                        개인정보 처리방침 관리
                    </button>

                    <button type="button" class="policy-tab" onclick="changePolicyTab(this, 'MARKETING')">
                        마케팅 수신 동의 관리
                    </button>

                    <button type="button" class="policy-tab" onclick="changePolicyTab(this, 'DELIVERY')">
                        배송 및 반품 정책 관리
                    </button>

                    <button type="button" class="policy-tab" onclick="changePolicyTab(this, 'REFUND')">
                        교환 및 환불 정책 관리
                    </button>

                    <button type="button" class="policy-tab" onclick="changePolicyTab(this, 'HOURS')">
                        고객센터 운영 시간 관리
                    </button>

                </div>

                <!-- 정책 내용 -->
                <div class="policy-box">

                    <h3 id="policyTitle">이용약관 관리</h3>

                    <p class="policy-description" id="policyDescription">
                        쇼핑몰 이용약관 내용을 관리합니다.
                    </p>

                    <!-- 일반 정책 입력 영역 -->
                    <div id="normalPolicy">

                        <div class="policy-form">

                            <label for="policyName">정책 제목</label>
                            <input type="text" id="policyName" placeholder="정책 제목을 입력하세요.">

                            <label for="policyContent">정책 내용</label>
                            <textarea id="policyContent" placeholder="정책 내용을 입력하세요."></textarea>

                            <div id="policyOptions">

                                <label for="isRequired">필수 동의 여부</label>
                                <select id="isRequired">
                                    <option value="Y">필수</option>
                                    <option value="N">선택</option>
                                </select>

                                <label for="isActive">사용 여부</label>
                                <select id="isActive">
                                    <option value="Y">사용</option>
                                    <option value="N">미사용</option>
                                </select>

                            </div>

                        </div>

                        <div class="policy-actions">
                            <button type="button" class="policy-save" onclick="savePolicy()">
                                저장
                            </button>
                        </div>

                        <p id="policyMessage" class="policy-message"></p>

                    </div>

                    <!-- 고객센터 운영 시간 영역 -->
                    <div id="hoursPolicy" style="display:none;">

                        <h4 class="hours-edit-title">운영 시간 수정</h4>

                        <div class="policy-form">

                            <label for="serviceDay">운영 요일</label>
                            <select id="serviceDay" onchange="loadSelectedHours()">
                                <option value="MON">월요일</option>
                                <option value="TUE">화요일</option>
                                <option value="WED">수요일</option>
                                <option value="THU">목요일</option>
                                <option value="FRI">금요일</option>
                                <option value="SAT">토요일</option>
                                <option value="SUN">일요일</option>
                            </select>

                            <label for="startHour">시작 시간</label>
                            <div class="hours-time-row">
                                <select id="startHour"></select>
                                <span>시</span>
                                <select id="startMinute"></select>
                                <span>분</span>
                            </div>

                            <label for="endHour">종료 시간</label>
                            <div class="hours-time-row">
                                <select id="endHour"></select>
                                <span>시</span>
                                <select id="endMinute"></select>
                                <span>분</span>
                            </div>

                            <label for="isClosed">휴무 여부</label>
                            <select id="isClosed" onchange="toggleHoursInput()">
                                <option value="N">운영</option>
                                <option value="Y">휴무</option>
                            </select>

                            <button type="button" class="hours-save" onclick="saveHours()">
                                운영 시간 저장
                            </button>

                        </div>

                        <p class="hours-guide">
                            요일을 선택한 후 운영 시간과 휴무 여부를 수정할 수 있습니다.
                        </p>

                        <!-- 고객센터 운영 시간 목록 -->
                        <table id="hoursTable">
                            <thead>
                                <tr>
                                    <th>요일</th>
                                    <th>운영 상태</th>
                                    <th>시작 시간</th>
                                    <th>종료 시간</th>
                                </tr>
                            </thead>

                            <tbody id="hoursTableBody">
                            </tbody>
                        </table>

                    </div>

                </div>

            </div>

        </main>

    </div>

    <script>

        // =====================================
        // 정책 종류별 설명
        // =====================================

        const policyInfo = {
            TERMS: [
                '이용약관 관리',
                '쇼핑몰 이용약관 내용을 관리합니다.'
            ],
            PRIVACY: [
                '개인정보 처리방침 관리',
                '회원 개인정보 수집 및 이용에 관한 내용을 관리합니다.'
            ],
            MARKETING: [
                '마케팅 수신 동의 관리',
                '마케팅 정보 수신 동의 내용을 관리합니다.'
            ],
            DELIVERY: [
                '배송 및 반품 정책 관리',
                '배송 및 반품 관련 정책 내용을 관리합니다.'
            ],
            REFUND: [
                '교환 및 환불 정책 관리',
                '교환 및 환불 관련 정책 내용을 관리합니다.'
            ],
            HOURS: [
                '고객센터 운영 시간 관리',
                '고객센터 운영 요일과 시간을 관리합니다.'
            ]
        };

        let policyList = [];
        let currentPolicy = null;
        let serviceHoursList = [];

        const dayNames = {
            MON: '월요일',
            TUE: '화요일',
            WED: '수요일',
            THU: '목요일',
            FRI: '금요일',
            SAT: '토요일',
            SUN: '일요일'
        };


        // =====================================
        // 페이지 초기 실행
        // =====================================

        window.onload = function () {
            initTimeSelect();
            loadPolicyList();
        };


        // =====================================
        // 시간 선택 목록 생성
        // =====================================

        function initTimeSelect() {

            const hourSelects = [
                document.getElementById('startHour'),
                document.getElementById('endHour')
            ];

            const minuteSelects = [
                document.getElementById('startMinute'),
                document.getElementById('endMinute')
            ];

            // 00시 ~ 23시
            hourSelects.forEach(function (select) {

                for (let i = 0; i < 24; i++) {

                    const time = String(i).padStart(2, '0');

                    const option = document.createElement('option');
                    option.value = time;
                    option.textContent = time;

                    select.appendChild(option);
                }

            });

            // 00분 ~ 55분 (5분 단위)
            minuteSelects.forEach(function (select) {

                for (let i = 0; i < 60; i += 5) {

                    const minute = String(i).padStart(2, '0');

                    const option = document.createElement('option');
                    option.value = minute;
                    option.textContent = minute;

                    select.appendChild(option);
                }

            });

            // 기본 시간 설정
            setSelectedTime('start', '09:00');
            setSelectedTime('end', '18:00');
        }


        // =====================================
        // 선택된 시간 가져오기
        // =====================================

        function getSelectedTime(type) {

            const hour = document.getElementById(type + 'Hour').value;
            const minute = document.getElementById(type + 'Minute').value;

            return hour + ':' + minute;
        }


        // =====================================
        // 시간 선택값 설정
        // =====================================

        function setSelectedTime(type, time) {

            if (!time) {
                time = type === 'start' ? '09:00' : '18:00';
            }

            const timeParts = String(time).substring(0, 5).split(':');

            let hour = timeParts[0] || '09';
            let minute = timeParts[1] || '00';

            // 5분 단위에 맞춰 가장 가까운 값으로 설정
            const minuteNumber = parseInt(minute, 10) || 0;
            let adjustedMinute = Math.round(minuteNumber / 5) * 5;

            if (adjustedMinute >= 60) {
                adjustedMinute = 55;
            }

            minute = String(adjustedMinute).padStart(2, '0');

            document.getElementById(type + 'Hour').value = hour;
            document.getElementById(type + 'Minute').value = minute;
        }


        // =====================================
        // 정책 목록 조회
        // =====================================

        function loadPolicyList() {

            fetch('/policy/policyList.dox', {
                method: 'POST'
            })
                .then(response => response.json())
                .then(data => {

                    if (data.result === 'success') {

                        policyList = data.list || [];

                        selectPolicy('TERMS');

                    } else {

                        alert('정책 목록 조회 실패: ' + data.message);

                    }

                })
                .catch(error => {

                    console.error(error);
                    alert('정책 목록을 불러오는 중 오류가 발생했습니다.');

                });
        }


        // =====================================
        // 정책 메뉴 클릭
        // =====================================

        function changePolicyTab(button, type) {

            document.querySelectorAll('.policy-tab').forEach(function (tab) {
                tab.classList.remove('active');
            });

            button.classList.add('active');

            document.getElementById('policyTitle').textContent =
                policyInfo[type][0];

            document.getElementById('policyDescription').textContent =
                policyInfo[type][1];

            document.getElementById('policyMessage').textContent = '';

            if (type === 'HOURS') {

                document.getElementById('normalPolicy').style.display = 'none';
                document.getElementById('hoursPolicy').style.display = 'block';

                currentPolicy = null;

                loadCustomerServiceHours();

            } else {

                document.getElementById('normalPolicy').style.display = 'block';
                document.getElementById('hoursPolicy').style.display = 'none';

                document.getElementById('policyOptions').style.display =
                    (type === 'DELIVERY' || type === 'REFUND') ? 'none' : 'block';

                selectPolicy(type);

            }
        }


        // =====================================
        // 정책 상세 조회
        // =====================================

        function selectPolicy(type) {

            const policy = policyList.find(function (item) {
                return item.policyType === type;
            });

            if (!policy) {

                currentPolicy = null;

                document.getElementById('policyName').value = '';
                document.getElementById('policyContent').value = '';

                document.getElementById('policyMessage').textContent =
                    '해당 정책 데이터가 없습니다.';

                return;
            }

            fetch('/policy/policyDetail.dox', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded'
                },
                body: new URLSearchParams({
                    policyId: policy.policyId
                })
            })
                .then(response => response.json())
                .then(data => {

                    if (data.result === 'success') {

                        currentPolicy = data.policyInfo;

                        document.getElementById('policyName').value =
                            currentPolicy.title || '';

                        document.getElementById('policyContent').value =
                            currentPolicy.content || '';

                        document.getElementById('isRequired').value =
                            currentPolicy.isRequired || 'Y';

                        document.getElementById('isActive').value =
                            currentPolicy.isActive || 'Y';

                        document.getElementById('policyMessage').textContent = '';

                    } else {

                        alert(data.message || '정책 상세 조회에 실패했습니다.');

                    }

                })
                .catch(error => {

                    console.error(error);
                    alert('정책 상세 조회 중 오류가 발생했습니다.');

                });
        }


        // =====================================
        // 정책 수정 및 저장
        // =====================================

        function savePolicy() {

            if (!currentPolicy) {
                alert('저장할 정책이 없습니다.');
                return;
            }

            const title = document.getElementById('policyName').value.trim();
            const content = document.getElementById('policyContent').value;

            if (title === '') {
                alert('정책 제목을 입력해 주세요.');
                return;
            }

            const params = new URLSearchParams({
                policyId: currentPolicy.policyId,
                title: title,
                content: content,
                isRequired: document.getElementById('isRequired').value,
                isActive: document.getElementById('isActive').value
            });

            fetch('/policy/policyUpdate.dox', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded'
                },
                body: params
            })
                .then(response => response.json())
                .then(data => {

                    if (data.result === 'success') {

                        alert('정책이 저장되었습니다.');

                        currentPolicy.title = title;
                        currentPolicy.content = content;

                    } else {

                        alert(data.message || '정책 저장에 실패했습니다.');

                    }

                })
                .catch(error => {

                    console.error(error);
                    alert('정책 저장 중 오류가 발생했습니다.');

                });
        }


        // =====================================
        // 고객센터 운영 시간 조회
        // =====================================

        function loadCustomerServiceHours() {

            fetch('/policy/customerServiceHoursList.dox', {
                method: 'POST'
            })
                .then(response => response.json())
                .then(data => {

                    if (data.result === 'success') {

                        serviceHoursList = data.list || [];

                        console.log('운영 시간 조회 데이터:', serviceHoursList);

                        loadSelectedHours();

                        renderHoursTable();

                    } else {

                        alert('운영 시간 조회 실패: ' + data.message);

                    }

                })
                .catch(error => {

                    console.error(error);
                    alert('운영 시간을 불러오지 못했습니다.');

                });
        }


        // =====================================
        // 선택한 요일의 운영 시간 표시
        // =====================================

        function loadSelectedHours() {

            const day = document.getElementById('serviceDay').value;

            const info = serviceHoursList.find(function (item) {
                return item.dayOfWeek === day;
            });

            setSelectedTime(
                'start',
                info && info.startTime ? info.startTime : '09:00'
            );

            setSelectedTime(
                'end',
                info && info.endTime ? info.endTime : '18:00'
            );

            document.getElementById('isClosed').value =
                info ? info.isClosed : 'N';

            toggleHoursInput();
        }


        // =====================================
        // 운영 시간 테이블 출력
        // =====================================

        function renderHoursTable() {

            const tableBody = document.getElementById('hoursTableBody');

            let html = '';

            serviceHoursList.forEach(function (item) {

                const day = dayNames[item.dayOfWeek];

                const status = item.isClosed === 'Y' ? '휴무' : '운영';

                const startTime = item.isClosed === 'Y'
                    ? '-'
                    : String(item.startTime || '').substring(0, 5);

                const endTime = item.isClosed === 'Y'
                    ? '-'
                    : String(item.endTime || '').substring(0, 5);

                html += `
                    <tr>
                        <td>\${day}</td>
                        <td>
                            <span class="\${item.isClosed === 'Y' ? 'closed' : 'open'}">
                                \${status}
                            </span>
                        </td>
                        <td>\${startTime}</td>
                        <td>\${endTime}</td>
                    </tr>
                `;
            });

            tableBody.innerHTML = html;
        }


        // =====================================
        // 휴무 여부에 따른 시간 입력 제어
        // =====================================

        function toggleHoursInput() {

            const isClosed = document.getElementById('isClosed').value;

            const timeSelects = [
                document.getElementById('startHour'),
                document.getElementById('startMinute'),
                document.getElementById('endHour'),
                document.getElementById('endMinute')
            ];

            timeSelects.forEach(function (select) {
                select.disabled = isClosed === 'Y';
            });
        }


        // =====================================
        // 고객센터 운영 시간 저장
        // =====================================

        function saveHours() {

            const day = document.getElementById('serviceDay').value;

            const startTime = getSelectedTime('start');
            const endTime = getSelectedTime('end');

            const isClosed = document.getElementById('isClosed').value;

            // 종료 시간이 시작 시간보다 늦은지 검사
            if (isClosed === 'N' && startTime >= endTime) {
                alert('종료 시간은 시작 시간보다 늦어야 합니다.');
                return;
            }

            const params = new URLSearchParams({
                dayOfWeek: day,
                startTime: isClosed === 'Y' ? '' : startTime,
                endTime: isClosed === 'Y' ? '' : endTime,
                isClosed: isClosed
            });

            fetch('/policy/customerServiceHoursSave.dox', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded'
                },
                body: params
            })
                .then(response => response.json())
                .then(data => {

                    if (data.result === 'success') {

                        alert(dayNames[day] + ' 운영 시간이 저장되었습니다.');

                        loadCustomerServiceHours();

                    } else {

                        alert(data.message || '운영 시간 저장에 실패했습니다.');

                    }

                })
                .catch(error => {

                    console.error(error);
                    alert('운영 시간 저장 중 오류가 발생했습니다.');

                });
        }

    </script>

</body>

</html>
