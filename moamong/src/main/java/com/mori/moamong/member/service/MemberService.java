package com.mori.moamong.member.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mori.moamong.dto.Member;
import com.mori.moamong.dto.MembershipGrade;
import com.mori.moamong.member.mapper.MemberMapper;
import com.mori.moamong.notification.service.NotificationService;
import com.mori.moamong.coupon.service.CouponService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberMapper memberMapper;
    private final HttpSession session;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    // 회원가입 완료 후 웰컴쿠폰 자동 발급 서비스
    private final CouponService couponService;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.host}")
    private String mailHost;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.port}")
    private int mailPort;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.username}")
    private String mailUsername;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.password}")
    private String mailPassword;

    @org.springframework.beans.factory.annotation.Value("${portone.api.key}")
    private String portoneApiKey;

    @org.springframework.beans.factory.annotation.Value("${portone.api.secret}")
    private String portoneApiSecret;

    public List<Map<String, Object>> findAll() {
        return memberMapper.findAll();
    }

    // 멤버 조회 (로그인 5회 연속 실패 시 1분 잠금 방어 포함)
    public HashMap<String, Object> login(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();

        // 1. 로그인 잠금 상태 확인 (5회 연속 실패 시 1분간 차단)
        Long lockUntil = (Long) session.getAttribute("loginLockUntil");
        if (lockUntil != null) {
            long now = System.currentTimeMillis();
            if (now < lockUntil) {
                long remainSec = (lockUntil - now + 999) / 1000;
                resultMap.put("loginFlg", false);
                resultMap.put("message", "로그인 5회 실패로 1분간 로그인이 제한됩니다. (" + remainSec + "초 후 다시 시도해주세요.)");
                resultMap.put("result", "fail");
                return resultMap;
            } else {
                session.removeAttribute("loginLockUntil");
                session.removeAttribute("loginFailCount");
            }
        }

        // 2. 빈 값 검증
        String memberId = (String) map.get("memberId");
        String pwd = (String) map.get("pwd");

        if (memberId == null || memberId.trim().isEmpty()) {
            resultMap.put("loginFlg", false);
            resultMap.put("message", "아이디를 입력해주세요.");
            resultMap.put("result", "fail");
            return resultMap;
        }
        if (pwd == null || pwd.trim().isEmpty()) {
            resultMap.put("loginFlg", false);
            resultMap.put("message", "비밀번호를 입력해주세요.");
            resultMap.put("result", "fail");
            return resultMap;
        }

        try {
            Member member = memberMapper.selectMember(map);
            if (member != null) {
                // 계정 상태 체크 (ACTIVE만 로그인 허용)
                if ("SUSPENDED".equals(member.getStatus())) {
                    resultMap.put("loginFlg", false);
                    resultMap.put("message", "관리자에 의해 정지된 계정입니다.");
                    resultMap.put("result", "fail");
                    return resultMap;
                }
                if ("WITHDRAWN".equals(member.getStatus())) {
                    resultMap.put("loginFlg", false);
                    resultMap.put("message", "탈퇴 처리된 계정입니다.");
                    resultMap.put("result", "fail");
                    return resultMap;
                }

                boolean login = passwordEncoder.matches((String) map.get("pwd"), member.getPassword());
                if (login) {
                    // 정상 로그인 시 실패 카운트 및 잠금 초기화
                    session.removeAttribute("loginFailCount");
                    session.removeAttribute("loginLockUntil");

                    // 휴면 계정(INACTIVE)인 경우 세션 보류 후 휴면 해제 안내 플래그 반환
                    if ("INACTIVE".equals(member.getStatus())) {
                        resultMap.put("loginFlg", false);
                        resultMap.put("isInactive", true);
                        resultMap.put("loginId", member.getLoginId());
                        resultMap.put("message", "30일 이상 미접속으로 휴면 전환된 계정입니다. 비밀번호 인증 후 해제해주세요.");
                        resultMap.put("result", "success");
                        return resultMap;
                    }

                    // 정상 로그인 시 최종 로그인 일시 갱신
                    memberMapper.updateLastLoginAt(member.getMemberId());

                    session.setAttribute("sessionId", member.getMemberId());
                    session.setAttribute("sessionName", member.getMemberName());
                    session.setAttribute("sessionRole", member.getRole());
                    session.setAttribute("sessionStatus", member.getStatus());
                    session.setAttribute("sessionCreatedAt", member.getCreatedAt());

                    resultMap.put("loginFlg", true);
                    resultMap.put("message", member.getMemberName() + "님 환영합니다.");
                } else {
                    int failCount = session.getAttribute("loginFailCount") != null
                            ? (Integer) session.getAttribute("loginFailCount") + 1
                            : 1;
                    session.setAttribute("loginFailCount", failCount);

                    if (failCount >= 5) {
                        session.setAttribute("loginLockUntil", System.currentTimeMillis() + 60_000L);
                        resultMap.put("loginFlg", false);
                        resultMap.put("message", "로그인 5회 연속 실패로 1분간 로그인이 제한됩니다.");
                    } else {
                        resultMap.put("loginFlg", false);
                        resultMap.put("message", "비밀번호가 일치하지 않습니다. (실패 " + failCount + "/5회)");
                    }
                }
            } else {
                int failCount = session.getAttribute("loginFailCount") != null
                        ? (Integer) session.getAttribute("loginFailCount") + 1
                        : 1;
                session.setAttribute("loginFailCount", failCount);

                if (failCount >= 5) {
                    session.setAttribute("loginLockUntil", System.currentTimeMillis() + 60_000L);
                    resultMap.put("loginFlg", false);
                    resultMap.put("message", "로그인 5회 연속 실패로 1분간 로그인이 제한됩니다.");
                } else {
                    resultMap.put("loginFlg", false);
                    resultMap.put("message", "아이디가 존재하지 않습니다. (실패 " + failCount + "/5회)");
                }
            }
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "오류발생!");
            System.out.println(e.getMessage());
        }

        return resultMap;
    }

    // 회원가입용 활성 약관 목록 조회 (POLICY 테이블 연동)
    public HashMap<String, Object> getJoinPolicies() {
        HashMap<String, Object> resultMap = new HashMap<>();
        resultMap.put("result", "success");
        resultMap.put("list", memberMapper.selectJoinPolicies());
        return resultMap;
    }

    // 아이디 중복 확인
    public HashMap<String, Object> idDuplicateCheck(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            String loginId = (String) map.get("loginId");
            if (loginId == null || loginId.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "아이디를 입력해주세요.");
                return resultMap;
            }

            int count = memberMapper.idDuplicateCheck(map);
            if (count > 0) {
                resultMap.put("isDuplicate", true);
                resultMap.put("message", "이미 사용 중인 아이디입니다.");
            } else {
                resultMap.put("isDuplicate", false);
                resultMap.put("message", "사용 가능한 아이디입니다.");
            }
            resultMap.put("result", "success");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "중복 확인 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 포트원 REST API로 imp_uid의 실제 인증된 휴대폰 번호 조회
    public HashMap<String, Object> getCertificationPhone(String impUid) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();

            // 1. 액세스 토큰 발급
            org.springframework.http.HttpHeaders tokenHeaders = new org.springframework.http.HttpHeaders();
            tokenHeaders.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

            HashMap<String, String> tokenReq = new HashMap<>();
            tokenReq.put("imp_key", portoneApiKey != null ? portoneApiKey.trim() : "");
            tokenReq.put("imp_secret", portoneApiSecret != null ? portoneApiSecret.trim() : "");

            org.springframework.http.HttpEntity<HashMap<String, String>> tokenEntity = new org.springframework.http.HttpEntity<>(
                    tokenReq, tokenHeaders);

            String tokenUrl = "https://" + "api.iamport.kr/users/getToken";
            org.springframework.http.ResponseEntity<String> tokenRes = restTemplate.postForEntity(tokenUrl, tokenEntity,
                    String.class);

            com.google.gson.JsonObject tokenJson = com.google.gson.JsonParser.parseString(tokenRes.getBody())
                    .getAsJsonObject();
            String accessToken = tokenJson.getAsJsonObject("response").get("access_token").getAsString();

            // 2. 본인인증 단건 조회 (/certifications/{imp_uid})
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + accessToken);
            org.springframework.http.HttpEntity<Void> entity = new org.springframework.http.HttpEntity<>(headers);

            String certUrl = "https://" + "api.iamport.kr/certifications/" + impUid.trim();
            org.springframework.http.ResponseEntity<String> certRes = restTemplate.exchange(certUrl,
                    org.springframework.http.HttpMethod.GET, entity, String.class);

            com.google.gson.JsonObject certJson = com.google.gson.JsonParser.parseString(certRes.getBody())
                    .getAsJsonObject();
            com.google.gson.JsonObject responseObj = certJson.getAsJsonObject("response");

            String rawPhone = (responseObj != null && responseObj.has("phone")
                    && !responseObj.get("phone").isJsonNull()) ? responseObj.get("phone").getAsString() : "";

            // 숫자만 추출 후 010-0000-0000 포맷 변환
            String digits = rawPhone.replaceAll("[^0-9]", "");
            if (digits.length() == 11) {
                rawPhone = digits.substring(0, 3) + "-" + digits.substring(3, 7) + "-" + digits.substring(7);
            } else if (digits.length() == 10) {
                rawPhone = digits.substring(0, 3) + "-" + digits.substring(3, 6) + "-" + digits.substring(6);
            }

            if (!rawPhone.isEmpty()) {
                resultMap.put("result", "success");
                resultMap.put("phone", rawPhone);
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "테스트 인증 환경에서 휴대폰 번호가 반환되지 않았습니다. 직접 번호를 입력해주세요.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            resultMap.put("result", "fail");
            resultMap.put("message", "본인인증 검증 중 오류가 발생했습니다.");
        }
        return resultMap;
    }

    // 회원가입 처리
    @Transactional
    public HashMap<String, Object> join(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            String loginId = (String) map.get("loginId");
            String password = (String) map.get("password");
            String memberName = (String) map.get("memberName");
            String email = (String) map.get("email");
            String phone = String.valueOf(map.getOrDefault("phone", "")).trim();

            if (phone.isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "휴대폰 본인인증을 완료해주세요.");
                return resultMap;
            }

            // 1. 필수 값 검증 (NOT NULL 컬럼)
            if (loginId == null || loginId.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "아이디는 필수 입력 항목입니다.");
                return resultMap;
            }
            if (password == null || password.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "비밀번호는 필수 입력 항목입니다.");
                return resultMap;
            }
            if (memberName == null || memberName.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이름은 필수 입력 항목입니다.");
                return resultMap;
            }
            if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                resultMap.put("result", "fail");
                resultMap.put("message", "올바른 이메일 형식을 입력해주세요.");
                return resultMap;
            }

            // 2. 선택 값(휴대폰 번호) 입력 시 형식 및 중복 검증
            if (phone != null && !phone.trim().isEmpty()) {
                if (!phone.matches("^01[0-9]-?[0-9]{3,4}-?[0-9]{4}$")) {
                    resultMap.put("result", "fail");
                    resultMap.put("message", "올바른 휴대폰 번호 형식(010-0000-0000)을 입력해주세요.");
                    return resultMap;
                }
                if (memberMapper.phoneDuplicateCheck(map) > 0) {
                    resultMap.put("result", "fail");
                    resultMap.put("message", "이미 등록된 휴대폰 번호입니다.");
                    return resultMap;
                }
            }

            // 3. 필수 UNIQUE 컬럼 중복 재검증
            if (memberMapper.idDuplicateCheck(map) > 0) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이미 사용 중인 아이디입니다.");
                return resultMap;
            }
            if (memberMapper.emailDuplicateCheck(map) > 0) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이미 가입된 이메일입니다.");
                return resultMap;
            }

            // 4. 비밀번호 해싱 후 저장
            map.put("password", passwordEncoder.encode(password));
            int res = memberMapper.insertMember(map);

            if (res > 0) {

                // 신규 회원의 MEMBER_ID를 이용해 웰컴쿠폰 자동 발급
                try {
                    Long newMemberId = Long.valueOf(String.valueOf(map.get("memberId")));

                    // 신규 회원 기본 멤버십 등록
                    insertDefaultMembership(newMemberId);

                    int issuedCount = couponService.issueSignupCoupons(newMemberId);

                    // 웰컴쿠폰이 실제 발급된 경우에만 알림 발송
                    if (issuedCount > 0) {
                        try {
                            notificationService.sendNotification(
                                    newMemberId,
                                    "COUPON",
                                    "웰컴쿠폰이 발급되었습니다.",
                                    "회원가입을 축하합니다! 웰컴쿠폰 " + issuedCount
                                            + "장이 발급되었습니다. 내 쿠폰함에서 확인해 보세요!",
                                    null);
                        } catch (Exception notificationException) {
                            System.out.println("웰컴쿠폰 알림 발송 오류: "
                                    + notificationException.getMessage());
                        }
                    }

                } catch (Exception couponException) {
                    // 쿠폰 발급에 실패해도 회원가입은 정상 완료 처리
                    System.out.println("웰컴쿠폰 발급 오류: "
                            + couponException.getMessage());
                }

                resultMap.put("result", "success");
                resultMap.put("message", "회원가입이 완료되었습니다.");
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "회원가입에 실패했습니다.");
            }

        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "회원가입 처리 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }

        return resultMap;
    }

    // 마이페이지 내 정보 진입 전 비밀번호 재확인
    public HashMap<String, Object> verifyPassword(Long memberId, String password) {
        HashMap<String, Object> resultMap = new HashMap<>();
        if (password == null || password.trim().isEmpty()) {
            resultMap.put("result", "fail");
            resultMap.put("message", "비밀번호를 입력해주세요.");
            return resultMap;
        }
        Member member = memberMapper.selectMemberById(memberId);
        if (member == null || !passwordEncoder.matches(password, member.getPassword())) {
            resultMap.put("result", "fail");
            resultMap.put("message", "비밀번호가 일치하지 않습니다.");
            return resultMap;
        }
        resultMap.put("result", "success");
        return resultMap;
    }

    // 마이페이지 내 정보 조회
    public HashMap<String, Object> getMyInfo(Long memberId) {

        HashMap<String, Object> resultMap = new HashMap<>();

        try {
            Member member = memberMapper.selectMemberById(memberId);

            if (member != null) {

                // 비밀번호 제거
                member.setPassword(null);

                // 현재 회원 멤버십 조회
                MembershipGrade membership = memberMapper.selectMemberMembershipInfo(memberId);

                // 누적 구매금액
                long totalSpent = 0L;

                String gradeCode = "BRONZE";
                String gradeName = "BRONZE";
                Double pointRate = 1.0;

                if (membership != null) {
                    gradeCode = String.valueOf(membership.getGradeCode());
                    gradeName = String.valueOf(membership.getGradeName());

                    totalSpent = membership.getPurchaseAmount() != null
                            ? ((Number) membership.getPurchaseAmount()).longValue()
                            : 0L;

                    pointRate = membership.getPointRate() != null
                            ? ((Number) membership.getPointRate()).doubleValue()
                            : 1.0;
                }

                // 다음 등급 정보
                String nextGradeName = null;
                long nextTargetAmount = 0L;

                List<MembershipGrade> gradeList = memberMapper.selectMembershipGradeList();

                for (MembershipGrade grade : gradeList) {

                    long minAmount = grade.getMinPurchaseAmount() != null
                            ? grade.getMinPurchaseAmount().longValue()
                            : 0L;

                    if (minAmount > totalSpent) {
                        nextGradeName = grade.getGradeName();
                        nextTargetAmount = minAmount;
                        break;
                    }
                }

                // 승급까지 남은 금액
                long remainAmount = nextGradeName != null
                        ? Math.max(0L, nextTargetAmount - totalSpent)
                        : 0L;

                // 다음 등급 달성률
                int progressPercent = nextGradeName != null
                        ? (int) Math.min(
                                100,
                                Math.round(totalSpent * 100.0 / nextTargetAmount))
                        : 100;

                // 회원 객체에 등급 및 누적 구매금액 설정
                member.setMemberGrade(gradeName);
                member.setTotalPayment(totalSpent);

                // 등급 정보
                HashMap<String, Object> gradeInfo = new HashMap<>();

                gradeInfo.put("gradeCode", gradeCode);
                gradeInfo.put("gradeName", gradeName);
                gradeInfo.put("pointRate", pointRate);
                gradeInfo.put("totalSpent", totalSpent);
                gradeInfo.put("nextGradeName", nextGradeName);
                gradeInfo.put("remainAmount", remainAmount);
                gradeInfo.put("progressPercent", progressPercent);

                resultMap.put("member", member);
                resultMap.put("gradeInfo", gradeInfo);
                resultMap.put("result", "success");

            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "회원 정보를 찾을 수 없습니다.");
            }

        } catch (Exception e) {

            resultMap.put("result", "fail");
            resultMap.put("message", "조회 중 오류가 발생했습니다.");

            e.printStackTrace();
        }

        return resultMap;
    }

    // 내 정보 수정 (이름, 이메일, 휴대폰 번호)
    public HashMap<String, Object> updateMemberInfo(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            Long memberId = Long.valueOf(String.valueOf(map.get("memberId")));
            Member current = memberMapper.selectMemberById(memberId);

            String memberName = (String) map.get("memberName");
            String email = (String) map.get("email");
            String phone = (String) map.get("phone");

            if (memberName == null || memberName.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이름을 입력해주세요.");
                return resultMap;
            }
            if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                resultMap.put("result", "fail");
                resultMap.put("message", "올바른 이메일 형식을 입력해주세요.");
                return resultMap;
            }
            // 이메일이 변경된 경우에만 중복 검사
            if (!email.trim().equals(current.getEmail()) && memberMapper.emailDuplicateCheck(map) > 0) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이미 사용 중인 이메일입니다.");
                return resultMap;
            }
            // 휴대폰 번호 입력 시 형식 및 변경된 경우 중복 검사
            if (phone != null && !phone.trim().isEmpty()) {
                if (!phone.matches("^01[0-9]-?[0-9]{3,4}-?[0-9]{4}$")) {
                    resultMap.put("result", "fail");
                    resultMap.put("message", "올바른 휴대폰 번호 형식(010-0000-0000)을 입력해주세요.");
                    return resultMap;
                }
                if (!phone.trim().equals(current.getPhone()) && memberMapper.phoneDuplicateCheck(map) > 0) {
                    resultMap.put("result", "fail");
                    resultMap.put("message", "이미 등록된 휴대폰 번호입니다.");
                    return resultMap;
                }
            }

            int res = memberMapper.updateMemberInfo(map);
            if (res > 0) {
                session.setAttribute("sessionName", memberName.trim()); // 세션 이름도 최신화
                resultMap.put("result", "success");
                resultMap.put("message", "회원정보가 수정되었습니다.");
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "수정에 실패했습니다.");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "수정 처리 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 비밀번호 변경
    public HashMap<String, Object> changePassword(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        String currentPwd = String.valueOf(map.getOrDefault("currentPwd", ""));
        String newPwd = String.valueOf(map.getOrDefault("newPwd", ""));

        if (newPwd.trim().isEmpty()) {
            resultMap.put("result", "fail");
            resultMap.put("message", "새 비밀번호를 입력해주세요.");
            return resultMap;
        }
        if (currentPwd.equals(newPwd)) {
            resultMap.put("result", "fail");
            resultMap.put("message", "현재 비밀번호와 다른 새 비밀번호를 입력해주세요.");
            return resultMap;
        }

        try {
            Long memberId = Long.valueOf(String.valueOf(map.get("memberId")));

            Member current = memberMapper.selectMemberById(memberId);
            if (current.getSocialType() != null || current.getPassword() == null) {
                resultMap.put("result", "fail");
                resultMap.put("message", "소셜 로그인 계정은 비밀번호를 변경할 수 없습니다.");
                return resultMap;
            }
            if (!passwordEncoder.matches(currentPwd, current.getPassword())) {
                resultMap.put("result", "fail");
                resultMap.put("message", "현재 비밀번호가 일치하지 않습니다.");
                return resultMap;
            }

            map.put("newPassword", passwordEncoder.encode(newPwd));
            int res = memberMapper.updatePassword(map);
            if (res > 0) {
                resultMap.put("result", "success");
                resultMap.put("message", "비밀번호가 변경되었습니다.");

                notificationService.sendNotification(memberId, "SECURITY", "비밀번호가 변경되었습니다.",
                        "회원님의 계정 비밀번호가 안전하게 변경되었습니다. 본인이 아닌 경우 즉시 확인해주세요.", memberId);

            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "비밀번호 변경에 실패했습니다.");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "비밀번호 변경 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 회원 탈퇴 (일반 회원: 비밀번호 검증 / 소셜 회원: 비밀번호 없이 즉시 탈퇴 허용)
    public HashMap<String, Object> withdraw(Long memberId, String password) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            Member current = memberMapper.selectMemberById(memberId);
            if (current == null) {
                resultMap.put("result", "fail");
                resultMap.put("message", "회원 정보를 찾을 수 없습니다.");
                return resultMap;
            }

            // 일반 회원만 비밀번호 검증 (소셜 회원은 password가 null이므로 패스)
            if (current.getSocialType() == null && current.getPassword() != null) {
                if (password == null || !passwordEncoder.matches(password, current.getPassword())) {
                    resultMap.put("result", "fail");
                    resultMap.put("message", "비밀번호가 일치하지 않습니다.");
                    return resultMap;
                }
            }

            int res = memberMapper.withdrawMember(memberId);
            if (res > 0) {
                session.invalidate(); // 탈퇴 즉시 로그아웃 처리
                resultMap.put("result", "success");
                resultMap.put("message", "회원 탈퇴가 완료되었습니다.");
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "회원 탈퇴에 실패했습니다.");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "탈퇴 처리 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 이메일 인증번호 발송 (아이디 찾기 / 비밀번호 재설정 공용)
    public HashMap<String, Object> sendAccountAuthCode(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        String type = String.valueOf(map.getOrDefault("type", "ID"));
        String email = String.valueOf(map.getOrDefault("email", "")).trim();

        HashMap<String, Object> check = "PW".equals(type) ? verifyMemberForReset(map) : findLoginId(map);
        if (!"success".equals(check.get("result"))) {
            return check;
        }

        try {
            String code = String.format("%06d", new java.security.SecureRandom().nextInt(1000000));

            java.util.Properties props = new java.util.Properties();
            props.put("mail.smtp.host", mailHost);
            props.put("mail.smtp.port", String.valueOf(mailPort));
            props.put("mail.smtp.auth", "true");
            if (mailPort == 465) {
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.ssl.trust", mailHost);
            } else {
                props.put("mail.smtp.starttls.enable", "true");
            }

            jakarta.mail.Session mailSession = jakarta.mail.Session.getInstance(props,
                    new jakarta.mail.Authenticator() {
                        @Override
                        protected jakarta.mail.PasswordAuthentication getPasswordAuthentication() {
                            return new jakarta.mail.PasswordAuthentication(mailUsername, mailPassword);
                        }
                    });

            jakarta.mail.internet.MimeMessage message = new jakarta.mail.internet.MimeMessage(mailSession);
            message.setFrom(new jakarta.mail.internet.InternetAddress(mailUsername, "모아몽 (MOAMONG)", "UTF-8"));
            message.setRecipients(jakarta.mail.Message.RecipientType.TO,
                    jakarta.mail.internet.InternetAddress.parse(email));
            message.setSubject("[모아몽] 계정 찾기 이메일 인증번호 안내", "UTF-8");
            message.setContent(
                    "<div style='font-family:sans-serif; padding:24px; border:1px solid #e3d6c1; border-radius:8px; max-width:480px;'>"
                            + "<h2 style='color:#765a36; margin:0 0 12px;'>모아몽 이메일 본인인증</h2>"
                            + "<p style='color:#5c5346; font-size:14px;'>아래 6자리 인증번호를 화면에 입력해주세요. (유효시간 3분)</p>"
                            + "<div style='font-size:28px; font-weight:700; letter-spacing:6px; color:#765a36; background:#faf7f1; padding:14px; text-align:center; border-radius:6px; margin:16px 0;'>"
                            + code + "</div>"
                            + "<p style='color:#85817b; font-size:12px;'>본인이 요청하지 않은 경우 이 메일을 무시하셔도 됩니다.</p>"
                            + "</div>",
                    "text/html; charset=UTF-8");

            jakarta.mail.Transport.send(message);

            session.setAttribute("emailAuthCode", code);
            session.setAttribute("emailAuthTarget", email);
            session.setAttribute("emailAuthExpire", System.currentTimeMillis() + 180_000L);
            session.removeAttribute("emailAuthVerified");

            resultMap.put("result", "success");
            resultMap.put("message", "입력하신 이메일로 6자리 인증번호가 발송되었습니다.");
        } catch (Exception e) {
            e.printStackTrace();
            resultMap.put("result", "fail");
            resultMap.put("message", "이메일 발송 중 오류가 발생했습니다. 메일 설정을 확인해주세요.");
        }
        return resultMap;
    }

    // 이메일 6자리 인증번호 검증
    public HashMap<String, Object> verifyAccountAuthCode(String email, String code) {
        HashMap<String, Object> resultMap = new HashMap<>();
        String savedCode = (String) session.getAttribute("emailAuthCode");
        String savedEmail = (String) session.getAttribute("emailAuthTarget");
        Long expireAt = (Long) session.getAttribute("emailAuthExpire");

        if (savedCode == null || savedEmail == null || expireAt == null) {
            resultMap.put("result", "fail");
            resultMap.put("message", "먼저 인증번호 발송을 진행해주세요.");
            return resultMap;
        }
        if (System.currentTimeMillis() > expireAt) {
            session.removeAttribute("emailAuthCode");
            resultMap.put("result", "fail");
            resultMap.put("message", "인증번호 유효시간(3분)이 만료되었습니다. 다시 발송해주세요.");
            return resultMap;
        }
        if (!savedEmail.equals(email.trim()) || !savedCode.equals(code.trim())) {
            resultMap.put("result", "fail");
            resultMap.put("message", "인증번호가 일치하지 않습니다.");
            return resultMap;
        }

        session.setAttribute("emailAuthVerified", savedEmail);
        session.removeAttribute("emailAuthCode");
        resultMap.put("result", "success");
        resultMap.put("message", "이메일 인증이 완료되었습니다.");
        return resultMap;
    }

    // 아이디 찾기 (이름 + 이메일)
    public HashMap<String, Object> findLoginId(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            String memberName = (String) map.get("memberName");
            String email = (String) map.get("email");

            if (memberName == null || memberName.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이름을 입력해주세요.");
                return resultMap;
            }
            if (email == null || email.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "이메일을 입력해주세요.");
                return resultMap;
            }

            Member member = memberMapper.selectMemberByNameAndEmail(map);
            if (member == null) {
                resultMap.put("result", "fail");
                resultMap.put("message", "일치하는 회원 정보를 찾을 수 없습니다.");
                return resultMap;
            }

            if ("SUSPENDED".equals(member.getStatus())) {
                resultMap.put("result", "fail");
                resultMap.put("message", "정지된 계정입니다. 관리자에게 문의해주세요.");
                return resultMap;
            }

            // 소셜 가입 회원인 경우 안내
            if (member.getSocialType() != null && !member.getSocialType().isEmpty()) {
                resultMap.put("result", "success");
                resultMap.put("isSocial", true);
                resultMap.put("socialType", member.getSocialType());
                resultMap.put("message", member.getSocialType() + " 소셜 로그인으로 가입된 계정입니다.");
                return resultMap;
            }

            resultMap.put("result", "success");
            resultMap.put("isSocial", false);
            resultMap.put("loginId", member.getLoginId());
            resultMap.put("createdAt", String.valueOf(member.getCreatedAt()));
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "아이디 찾기 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 비밀번호 재설정 전 본인 확인 (아이디 + 이름 + 이메일)
    public HashMap<String, Object> verifyMemberForReset(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            String loginId = (String) map.get("loginId");
            String memberName = (String) map.get("memberName");
            String email = (String) map.get("email");

            if (loginId == null || loginId.trim().isEmpty() || memberName == null || memberName.trim().isEmpty()
                    || email == null || email.trim().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", "아이디, 이름, 이메일을 모두 입력해주세요.");
                return resultMap;
            }

            Member member = memberMapper.selectMemberForPasswordReset(map);
            if (member == null) {
                resultMap.put("result", "fail");
                resultMap.put("message", "입력하신 정보와 일치하는 회원이 없습니다.");
                return resultMap;
            }
            if (member.getSocialType() != null && !member.getSocialType().isEmpty()) {
                resultMap.put("result", "fail");
                resultMap.put("message", member.getSocialType() + " 소셜 로그인 계정은 비밀번호를 재설정할 수 없습니다.");
                return resultMap;
            }
            if ("SUSPENDED".equals(member.getStatus())) {
                resultMap.put("result", "fail");
                resultMap.put("message", "정지된 계정입니다. 관리자에게 문의해주세요.");
                return resultMap;
            }

            resultMap.put("result", "success");
            resultMap.put("memberId", member.getMemberId());
            resultMap.put("message", "본인 확인이 완료되었습니다. 새 비밀번호를 입력해주세요.");
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "본인 확인 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // 새 비밀번호 재설정 반영
    public HashMap<String, Object> resetPassword(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            String newPwd = (String) map.get("newPwd");
            if (newPwd == null || newPwd.trim().length() < 4) {
                resultMap.put("result", "fail");
                resultMap.put("message", "새 비밀번호는 4자 이상 입력해주세요.");
                return resultMap;
            }

            if (newPwd == null || !newPwd
                    .matches("^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]).{8,}$")) {
                resultMap.put("result", "fail");
                resultMap.put("message", "새 비밀번호는 영문, 숫자, 특수문자를 포함해 8자 이상이어야 합니다.");
                return resultMap;
            }

            // 재검증 (직접 API 호출 악용 방지)
            Member member = memberMapper.selectMemberForPasswordReset(map);
            if (member == null || member.getSocialType() != null) {
                resultMap.put("result", "fail");
                resultMap.put("message", "유효하지 않은 요청입니다.");
                return resultMap;
            }

            map.put("memberId", member.getMemberId());
            map.put("newPassword", passwordEncoder.encode(newPwd.trim()));
            int res = memberMapper.updatePassword(map);

            if (res > 0) {
                resultMap.put("result", "success");
                resultMap.put("message", "비밀번호가 성공적으로 재설정되었습니다. 새 비밀번호로 로그인해주세요.");
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "비밀번호 재설정에 실패했습니다.");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "비밀번호 재설정 중 오류가 발생했습니다.");
            System.out.println(e.getMessage());
        }
        return resultMap;
    }

    // [추가] 휴면 계정 해제 (비밀번호 재인증 후 ACTIVE 전환 + 자동 로그인)
    public HashMap<String, Object> activateDormant(HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            String loginId = (String) map.get("memberId");
            String pwd = (String) map.get("pwd");

            Member member = memberMapper.selectMember(map);
            if (member == null || !"INACTIVE".equals(member.getStatus())) {
                resultMap.put("result", "fail");
                resultMap.put("message", "휴면 상태의 계정이 아닙니다.");
                return resultMap;
            }
            if (pwd == null || !passwordEncoder.matches(pwd, member.getPassword())) {
                resultMap.put("result", "fail");
                resultMap.put("message", "비밀번호가 일치하지 않습니다.");
                return resultMap;
            }

            if (memberMapper.activateDormantMember(member.getMemberId()) > 0) {
                session.setAttribute("sessionId", member.getMemberId());
                session.setAttribute("sessionName", member.getMemberName());
                session.setAttribute("sessionRole", member.getRole());
                session.setAttribute("sessionStatus", "ACTIVE");
                session.setAttribute("sessionCreatedAt", member.getCreatedAt());

                resultMap.put("result", "success");
                resultMap.put("message", "휴면 계정이 해제되었습니다. " + member.getMemberName() + "님 환영합니다!");
            } else {
                resultMap.put("result", "fail");
                resultMap.put("message", "휴면 해제 처리에 실패했습니다.");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "휴면 해제 중 오류가 발생했습니다.");
        }
        return resultMap;
    }

    // [수정] 소셜 휴면 계정 해제 (OAuth 인증 완료 상태이므로 버튼 클릭 시 즉시 해제)
    public HashMap<String, Object> activateSocialDormant() {
        HashMap<String, Object> resultMap = new HashMap<>();
        try {
            Object dormantIdObj = session.getAttribute("dormantSocialMemberId");
            if (dormantIdObj == null) {
                resultMap.put("result", "fail");
                resultMap.put("message", "휴면 인증 세션이 만료되었습니다. 소셜 로그인을 다시 시도해주세요.");
                return resultMap;
            }
            Long memberId = Long.valueOf(String.valueOf(dormantIdObj));
            Member member = memberMapper.selectMemberById(memberId);

            if (member == null || !"INACTIVE".equals(member.getStatus())) {
                resultMap.put("result", "fail");
                resultMap.put("message", "휴면 상태의 계정이 아닙니다.");
                return resultMap;
            }

            if (memberMapper.activateDormantMember(memberId) > 0) {
                session.removeAttribute("dormantSocialMemberId");
                session.setAttribute("sessionId", member.getMemberId());
                session.setAttribute("sessionName", member.getMemberName());
                session.setAttribute("sessionRole", member.getRole());
                session.setAttribute("sessionStatus", "ACTIVE");
                session.setAttribute("sessionCreatedAt", member.getCreatedAt());

                resultMap.put("result", "success");
                resultMap.put("message", "휴면 계정이 해제되었습니다. " + member.getMemberName() + "님 환영합니다!");
            }
        } catch (Exception e) {
            resultMap.put("result", "fail");
            resultMap.put("message", "휴면 해제 처리 중 오류가 발생했습니다.");
        }
        return resultMap;
    }

    // 소셜 회원 본인인증 전화번호 저장
    public HashMap<String, Object> updateSocialPhone(Long memberId, String phone) {
        HashMap<String, Object> res = new HashMap<>();
        if (phone == null || phone.trim().isEmpty()) {
            res.put("result", "fail");
            res.put("message", "휴대폰 본인인증을 완료해주세요.");
            return res;
        }
        memberMapper.updateMemberPhone(memberId, phone.trim());
        res.put("result", "success");
        res.put("message", "휴대폰 번호 인증이 완료되었습니다.");
        return res;
    }

    // 마이페이지 - 내 작성글 목록 조회
    public HashMap<String, Object> getMyPosts(Long memberId) {
        HashMap<String, Object> res = new HashMap<>();
        res.put("result", "success");
        res.put("list", memberMapper.selectMyCommunityPosts(memberId));
        return res;
    }

    // 마이페이지 - 내 작성글 삭제
    @Transactional
    public HashMap<String, Object> removeMyPost(Long memberId, Long postId) {
        HashMap<String, Object> res = new HashMap<>();
        int cnt = memberMapper.deleteMyCommunityPost(memberId, postId);
        res.put("result", cnt > 0 ? "success" : "fail");
        res.put("message", cnt > 0 ? "작성글이 삭제되었습니다." : "삭제할 수 없는 게시글입니다.");
        return res;
    }

    // 마이페이지 - 내 댓글 목록 조회
    public HashMap<String, Object> getMyComments(Long memberId) {
        HashMap<String, Object> res = new HashMap<>();
        res.put("result", "success");
        res.put("list", memberMapper.selectMyCommunityComments(memberId));
        return res;
    }

    // 마이페이지 - 내 댓글 삭제
    @Transactional
    public HashMap<String, Object> removeMyComment(Long memberId, Long commentId) {
        HashMap<String, Object> res = new HashMap<>();
        int cnt = memberMapper.deleteMyCommunityComment(memberId, commentId);
        res.put("result", cnt > 0 ? "success" : "fail");
        res.put("message", cnt > 0 ? "댓글이 삭제되었습니다." : "삭제할 수 없는 댓글입니다.");
        return res;
    }

    // 멤버십 등급별 적립률 조회
    public List<MembershipGrade> getMembershipGradeList() {
        return memberMapper.selectMembershipGradeList();
    }

    // 회원 멤버십 정보 조회
    public MembershipGrade getMemberMembershipInfo(Long memberId) {
        return memberMapper.selectMemberMembershipInfo(memberId);
    }

    // 회원 누적 실결제금액 변경
    // 양수: 증가 / 음수: 차감
    @Transactional
    public void updateMembershipPurchaseAmount(Long memberId, BigDecimal amount) {

        if (memberId == null || amount == null) {
            throw new IllegalArgumentException("회원번호와 금액은 필수입니다.");
        }

        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        int result = memberMapper.updateMembershipPurchaseAmount(memberId, amount);

        if (result == 0) {
            throw new IllegalStateException("회원 멤버십 정보를 찾을 수 없습니다.");
        }

        // 누적 금액 변경 후 등급 재계산
        updateMembershipGrade(memberId);
    }

    // 누적 실결제금액에 따른 회원 등급 변경
    @Transactional
    public void updateMembershipGrade(Long memberId) {

        // 1. 회원의 현재 멤버십 정보 조회
        MembershipGrade membership = memberMapper.selectMemberMembershipInfo(memberId);

        if (membership == null) {
            throw new IllegalStateException("회원 멤버십 정보를 찾을 수 없습니다.");
        }

        // 2. 현재 등급 ID
        Long previousGradeId = Long.valueOf(
                String.valueOf(membership.getGradeId()));

        // 3. 누적 실결제금액
        BigDecimal purchaseAmount = membership.getPurchaseAmount() != null
                ? new BigDecimal(String.valueOf(membership.getPurchaseAmount()))
                : BigDecimal.ZERO;

        // 4. 누적 금액에 해당하는 등급 조회
        MembershipGrade targetGrade = memberMapper.selectMembershipGradeByAmount(purchaseAmount);

        if (targetGrade == null) {
            throw new IllegalStateException("적용 가능한 멤버십 등급이 없습니다.");
        }

        Long targetGradeId = targetGrade.getGradeId();

        // 5. 현재 등급과 동일하면 종료
        if (previousGradeId.equals(targetGradeId)) {
            return;
        }

        // 6. 회원 등급 변경
        int result = memberMapper.updateMemberMembershipGrade(
                memberId,
                targetGradeId);

        if (result == 0) {
            throw new IllegalStateException("멤버십 등급 변경에 실패했습니다.");
        }

        // 7. 기존 등급 이력 종료
        int closeResult = memberMapper.closeMembershipGradeHistory(memberId);

        if (closeResult == 0) {
            throw new IllegalStateException("기존 멤버십 등급 이력 종료에 실패했습니다.");
        }

        // 8. 새로운 등급 이력 등록
        HashMap<String, Object> historyMap = new HashMap<>();

        historyMap.put("memberId", memberId);
        historyMap.put("previousGradeId", previousGradeId);
        historyMap.put("gradeId", targetGradeId);
        historyMap.put("purchaseAmount", purchaseAmount);

        int historyResult = memberMapper.insertMembershipGradeHistory(historyMap);

        if (historyResult == 0) {
            throw new IllegalStateException("새로운 멤버십 등급 이력 등록에 실패했습니다.");
        }
    }

    // 회원 기본 멤버십 등록
    @Transactional
    public void insertDefaultMembership(Long memberId) {
        // 1. 기본 BRONZE 멤버십 등록
        int result = memberMapper.insertDefaultMembership(memberId);

        if (result == 0) {
            throw new IllegalStateException("기본 멤버십 등록에 실패했습니다.");
        }

        // 2. 등록된 멤버십 정보 조회
        MembershipGrade membershipInfo = memberMapper.selectMemberMembershipInfo(memberId);

        if (membershipInfo == null) {
            throw new IllegalStateException("회원 멤버십 정보 조회에 실패했습니다.");
        }

        // 3. 최초 멤버십 등급 이력 등록
        HashMap<String, Object> historyMap = new HashMap<>();
        historyMap.put("memberId", memberId);
        historyMap.put("previousGradeId", null);
        historyMap.put("gradeId", membershipInfo.getGradeId());
        historyMap.put("purchaseAmount", membershipInfo.getPurchaseAmount());

        memberMapper.insertMembershipGradeHistory(historyMap);
    }
}
