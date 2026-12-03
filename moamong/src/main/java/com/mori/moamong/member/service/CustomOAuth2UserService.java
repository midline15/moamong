package com.mori.moamong.member.service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import com.mori.moamong.coupon.service.CouponService;
import com.mori.moamong.dto.Member;
import com.mori.moamong.member.mapper.MemberMapper;
import com.mori.moamong.notification.service.NotificationService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final MemberMapper memberMapper;
    private final MemberService memberService;
    private final CouponService couponService;
    private final NotificationService notificationService;
    private final HttpSession session;

    @Override
    @SuppressWarnings("unchecked")
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);

        // 1. 소셜 플랫폼 구분 (KAKAO, NAVER, GOOGLE)
        String registrationId = userRequest.getClientRegistration().getRegistrationId().toUpperCase();
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String socialUserId = "";
        String memberName = "";
        String email = "";

        if ("KAKAO".equals(registrationId)) {
            socialUserId = String.valueOf(attributes.get("id"));
            Map<String, Object> kakaoAccount = (Map<String, Object>) attributes.get("kakao_account");
            if (kakaoAccount != null) {
                email = (String) kakaoAccount.get("email");
                Map<String, Object> profile = (Map<String, Object>) kakaoAccount.get("profile");
                if (profile != null) {
                    memberName = (String) profile.get("nickname");
                }
            }
        } else if ("NAVER".equals(registrationId)) {
            Map<String, Object> response = (Map<String, Object>) attributes.get("response");
            if (response != null) {
                socialUserId = String.valueOf(response.get("id"));
                memberName = (String) response.get("name");
                email = (String) response.get("email");
            }
        } else if ("GOOGLE".equals(registrationId)) {
            socialUserId = String.valueOf(attributes.get("sub"));
            memberName = (String) attributes.get("name");
            email = (String) attributes.get("email");
        }

        // 이메일 미제공 시 UNIQUE 제약조건 회피용 대체 이메일 생성 (@ 앞뒤 오타 수정)
        if (email == null || email.isEmpty()) {
            email = registrationId.toLowerCase() + "_" + socialUserId + "@moamong.com";
        }
        if (memberName == null || memberName.isEmpty()) {
            memberName = registrationId + "회원";
        }

        // 2. DB에서 소셜 회원 조회 -> 없으면 자동 회원가입
        HashMap<String, Object> param = new HashMap<>();
        param.put("socialType", registrationId);
        param.put("socialUserId", socialUserId);

        Member member = memberMapper.selectMemberBySocial(param);
        if (member == null) {
            param.put("memberName", memberName);
            param.put("email", email);

            // 1. 소셜 회원가입
            memberMapper.insertSocialMember(param);

            // 2. 신규 회원 조회
            member = memberMapper.selectMemberBySocial(param);

            if (member != null) {
                Long newMemberId = member.getMemberId();

                // 3. 기본 멤버십 등록
                memberService.insertDefaultMembership(newMemberId);

                // 4. 웰컴쿠폰 자동 발급
                try {
                    int issuedCount = couponService.issueSignupCoupons(newMemberId);

                    // 5. 웰컴쿠폰이 발급된 경우 알림 발송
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
                    // 쿠폰 발급 실패해도 소셜 회원가입은 유지
                    System.out.println("웰컴쿠폰 발급 오류: "
                            + couponException.getMessage());
                }

            } else {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("social_join_failed"),
                        "소셜 회원가입에 실패했습니다.");
            }
        } else {
            // 2-1. 기존 소셜 계정이 탈퇴(WITHDRAWN) 또는 정지(SUSPENDED) 상태면 로그인 차단
            if ("WITHDRAWN".equals(member.getStatus())) {
                throw new OAuth2AuthenticationException(new OAuth2Error("withdrawn_member"), "탈퇴 처리된 계정입니다.");
            }
            if ("SUSPENDED".equals(member.getStatus())) {
                throw new OAuth2AuthenticationException(new OAuth2Error("suspended_member"), "이용이 정지된 계정입니다.");
            }
            // [추가] 휴면(INACTIVE) 소셜 계정 분기: 정식 세션 대신 임시 ID만 저장 후 예외 발생
            if ("INACTIVE".equals(member.getStatus())) {
                session.setAttribute("dormantSocialMemberId", member.getMemberId());
                throw new OAuth2AuthenticationException(new OAuth2Error("inactive_member"), "휴면 계정입니다.");
            }

        }

        // [추가] 정상 로그인 시 최종 로그인 일시 갱신
        memberMapper.updateLastLoginAt(member.getMemberId());

        // 3. 기존 일반 로그인과 100% 동일한 세션 저장
        session.setAttribute("sessionId", member.getMemberId());
        session.setAttribute("sessionName", member.getMemberName());
        session.setAttribute("sessionRole", member.getRole());
        session.setAttribute("sessionStatus", member.getStatus());
        session.setAttribute("sessionCreatedAt", member.getCreatedAt());

        String userNameAttributeName = userRequest.getClientRegistration().getProviderDetails().getUserInfoEndpoint()
                .getUserNameAttributeName();

        return new DefaultOAuth2User(Collections.singleton(new SimpleGrantedAuthority("ROLE_" + member.getRole())),
                attributes, userNameAttributeName);
    }
}
