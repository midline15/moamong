
package com.mori.moamong.member.controller;

import java.util.HashMap;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.google.gson.Gson;
import com.mori.moamong.dto.Member;
import com.mori.moamong.dto.MembershipGrade;
import com.mori.moamong.member.service.MemberService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Controller
public class MemberController {
    @Value("${portone.imp.code}")
    private String impCode;

    private final MemberService memberService;

    // 로그인 페이지 이동
    @RequestMapping("/member/login.do")
    public String login(Model model, @RequestParam HashMap<String, Object> map) throws Exception {

        model.addAttribute("memberId", map.get("memberId"));

        return "member/login";
    }

    // 로그인 처리
    @RequestMapping(value = "/member/login.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String login(@RequestParam HashMap<String, Object> map) throws Exception {

        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        resultMap = memberService.login(map);

        return new Gson().toJson(resultMap);
    }

    @RequestMapping("/")
    public String requestMethodName() {
        return "/default";
    }

    @RequestMapping(value = "/id-duplicate-check.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String idDuplicateCheck(Model model, @RequestParam HashMap<String, Object> map) throws Exception {
        HashMap<String, Object> resultMap = new HashMap<String, Object>();

        // resultMap = memberService.idDuplicateCheck(map);

        return new Gson().toJson(resultMap);
    }

    // 회원가입 페이지 이동
    @RequestMapping("/member/join.do")
    public String joinForm(Model model) {
        model.addAttribute("impCode", impCode);
        return "/member/join";
    }

    // 아이디 중복 확인
    @RequestMapping(value = "/member/id-duplicate-check.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String idDuplicateCheck(@RequestParam HashMap<String, Object> map) throws Exception {
        HashMap<String, Object> resultMap = memberService.idDuplicateCheck(map);
        return new Gson().toJson(resultMap);
    }

    // 포트원 본인인증 결과(실제 전화번호) 조회
    @RequestMapping(value = "/member/cert-info.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String getCertInfo(@RequestParam("impUid") String impUid) {
        HashMap<String, Object> resultMap = memberService.getCertificationPhone(impUid);
        return new Gson().toJson(resultMap);
    }

    // 회원가입 처리
    @RequestMapping(value = "/member/join.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String join(@RequestParam HashMap<String, Object> map) throws Exception {
        HashMap<String, Object> resultMap = memberService.join(map);
        return new Gson().toJson(resultMap);
    }

    // 로그아웃 처리 (페이지 이동 방식)
    @RequestMapping("/member/logout.do")
    public String logout(jakarta.servlet.http.HttpSession session) {
        session.invalidate();
        return "redirect:/member/login.do";
    }

    // 로그아웃 처리 (AJAX 방식)
    @RequestMapping(value = "/member/logout.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String logoutAjax(jakarta.servlet.http.HttpSession session) {
        HashMap<String, Object> resultMap = new HashMap<>();
        session.invalidate();
        resultMap.put("result", "success");
        resultMap.put("message", "로그아웃 되었습니다.");
        return new Gson().toJson(resultMap);
    }

    // 마이페이지 대시보드 이동
    @RequestMapping("/member/mypage.do")
    public String mypage(jakarta.servlet.http.HttpSession session) {
        if (session.getAttribute("sessionId") == null) {
            return "redirect:/member/login.do";
        }
        return "member/mypage";
    }

    // 회원정보 수정/탈퇴 페이지 이동
    @RequestMapping("/member/edit.do")
    public String editMemberPage(Model model, HttpSession session) {
        if (session.getAttribute("sessionId") == null) {
            return "redirect:/member/login.do";
        }
        model.addAttribute("impCode", impCode != null ? impCode.trim() : "");
        return "member/edit";
    }

    // 내 정보 조회 (+ 세션 권한/상태 최신화)
    @RequestMapping(value = "/member/myinfo.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public HashMap<String, Object> getMyInfo(HttpSession session) {

        Long memberId = Long.valueOf(
                String.valueOf(session.getAttribute("sessionId")));

        HashMap<String, Object> resultMap = memberService.getMyInfo(memberId);

        if (resultMap != null && "success".equals(resultMap.get("result"))) {

            Member member = (Member) resultMap.get("member");

            if (member != null) {

                if (member.getRole() != null) {
                    session.setAttribute(
                            "sessionRole",
                            member.getRole());
                }

                if (member.getStatus() != null) {
                    session.setAttribute(
                            "sessionStatus",
                            member.getStatus());
                }
            }
        }

        return resultMap;
    }

    // 내 정보 진입 전 비밀번호 확인
    @RequestMapping(value = "/member/verify-password.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String verifyPassword(@RequestParam("password") String password,
            jakarta.servlet.http.HttpSession session) {
        Long memberId = Long.valueOf(String.valueOf(session.getAttribute("sessionId")));
        HashMap<String, Object> resultMap = memberService.verifyPassword(memberId, password);
        return new Gson().toJson(resultMap);
    }

    // 내 정보 수정
    @RequestMapping(value = "/member/update-info.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String updateMemberInfo(@RequestParam HashMap<String, Object> map,
            jakarta.servlet.http.HttpSession session) {
        map.put("memberId", session.getAttribute("sessionId"));
        HashMap<String, Object> resultMap = memberService.updateMemberInfo(map);
        return new Gson().toJson(resultMap);
    }

    // 비밀번호 변경
    @RequestMapping(value = "/member/change-password.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String changePassword(@RequestParam HashMap<String, Object> map, jakarta.servlet.http.HttpSession session) {
        map.put("memberId", session.getAttribute("sessionId"));
        HashMap<String, Object> resultMap = memberService.changePassword(map);
        return new Gson().toJson(resultMap);
    }

    // 회원 탈퇴 (일반 회원: password 필수 / 소셜 회원: 빈 값 허용)
    @RequestMapping(value = "/member/withdraw.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String withdraw(@RequestParam(value = "password", required = false, defaultValue = "") String password,
            jakarta.servlet.http.HttpSession session) {
        Long memberId = Long.valueOf(String.valueOf(session.getAttribute("sessionId")));
        HashMap<String, Object> resultMap = memberService.withdraw(memberId, password);
        return new Gson().toJson(resultMap);
    }

    // 아이디/비밀번호 찾기 페이지 이동
    @RequestMapping("/member/find-account.do")
    public String findAccountPage() {
        return "member/findAccount";
    }

    // 아이디 찾기 처리
    @RequestMapping(value = "/member/find-id.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String findId(@RequestParam HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = memberService.findLoginId(map);
        return new Gson().toJson(resultMap);
    }

    // 비밀번호 재설정 전 본인 확인
    @RequestMapping(value = "/member/verify-reset.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String verifyReset(@RequestParam HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = memberService.verifyMemberForReset(map);
        return new Gson().toJson(resultMap);
    }

    // 비밀번호 재설정 처리
    @RequestMapping(value = "/member/reset-password.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String resetPassword(@RequestParam HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = memberService.resetPassword(map);
        return new Gson().toJson(resultMap);
    }

    // [추가] 휴면 계정 해제 처리 (비밀번호 인증)
    @RequestMapping(value = "/member/activate-dormant.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String activateDormant(@RequestParam HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = memberService.activateDormant(map);
        return new Gson().toJson(resultMap);
    }

    // [수정] 소셜 휴면 계정 해제 처리 (즉시 해제)
    @RequestMapping(value = "/member/activate-social-dormant.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String activateSocialDormant() {
        HashMap<String, Object> resultMap = memberService.activateSocialDormant();
        return new Gson().toJson(resultMap);
    }

    // 회원가입용 활성 약관 목록 조회 (.dox)
    @RequestMapping(value = "/member/policies.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> getJoinPolicies() {
        return memberService.getJoinPolicies();
    }

    // 소셜 로그인 회원 전화번호 필수 인증 페이지
    @RequestMapping("/member/social-phone.do")
    public String socialPhoneForm(HttpSession session, Model model) {
        if (session.getAttribute("sessionId") == null) {
            return "redirect:/member/login.do";
        }
        model.addAttribute("impCode", impCode);
        return "/member/socialPhone";
    }

    // 소셜 로그인 회원 인증된 전화번호 저장 (.dox)
    @RequestMapping(value = "/member/save-social-phone.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> saveSocialPhone(@RequestParam String phone, HttpSession session) {
        HashMap<String, Object> res = new HashMap<>();
        Object sid = session.getAttribute("sessionId");
        if (sid == null) {
            res.put("result", "fail");
            res.put("message", "로그인이 필요합니다.");
            return res;
        }
        return memberService.updateSocialPhone(Long.parseLong(String.valueOf(sid)), phone);
    }

    // 마이페이지 - 작성글 관리 페이지
    @RequestMapping("/member/mypost.do")
    public String myPostPage(HttpSession session, Model model) {
        if (session.getAttribute("sessionId") == null)
            return "redirect:/member/login.do";
        model.addAttribute("activeMenu", "post");
        return "/member/myPostList";
    }

    @RequestMapping(value = "/member/mypost-list.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> myPostList(HttpSession session) {
        Long memberId = Long.parseLong(String.valueOf(session.getAttribute("sessionId")));
        return memberService.getMyPosts(memberId);
    }

    @RequestMapping(value = "/member/mypost-remove.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> myPostRemove(@RequestParam Long postId, HttpSession session) {
        Long memberId = Long.parseLong(String.valueOf(session.getAttribute("sessionId")));
        return memberService.removeMyPost(memberId, postId);
    }

    // 마이페이지 - 댓글 관리 페이지
    @RequestMapping("/member/mycomment.do")
    public String myCommentPage(HttpSession session, Model model) {
        if (session.getAttribute("sessionId") == null)
            return "redirect:/member/login.do";
        model.addAttribute("activeMenu", "comment");
        return "/member/myCommentList";
    }

    @RequestMapping(value = "/member/mycomment-list.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> myCommentList(HttpSession session) {
        Long memberId = Long.parseLong(String.valueOf(session.getAttribute("sessionId")));
        return memberService.getMyComments(memberId);
    }

    @RequestMapping(value = "/member/mycomment-remove.dox", method = RequestMethod.POST)
    @ResponseBody
    public HashMap<String, Object> myCommentRemove(@RequestParam Long commentId, HttpSession session) {
        Long memberId = Long.parseLong(String.valueOf(session.getAttribute("sessionId")));
        return memberService.removeMyComment(memberId, commentId);
    }

    // 계정 찾기 이메일 인증번호 발송
    @RequestMapping(value = "/member/send-auth-code.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String sendAuthCode(@RequestParam HashMap<String, Object> map) {
        HashMap<String, Object> resultMap = memberService.sendAccountAuthCode(map);
        return new Gson().toJson(resultMap);
    }

    // 계정 찾기 이메일 6자리 인증번호 확인
    @RequestMapping(value = "/member/verify-auth-code.dox", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String verifyAuthCode(@RequestParam("email") String email, @RequestParam("code") String code) {
        HashMap<String, Object> resultMap = memberService.verifyAccountAuthCode(email, code);
        return new Gson().toJson(resultMap);
    }

    // 멤버십 등급별 적립률 조회
    @RequestMapping("/member/membershipGradeList.dox")
    @ResponseBody
    public HashMap<String, Object> membershipGradeList() {
        HashMap<String, Object> result = new HashMap<>();

        List<MembershipGrade> list = memberService.getMembershipGradeList();

        result.put("list", list);
        result.put("result", "success");

        return result;
    }

    // 로그인 회원의 멤버십 등급 조회
    @RequestMapping("/member/myMembershipGrade.dox")
    @ResponseBody
    public HashMap<String, Object> myMembershipGrade(HttpSession session) {

        HashMap<String, Object> result = new HashMap<>();

        Object sessionId = session.getAttribute("sessionId");

        if (sessionId == null) {
            result.put("result", "login");
            return result;
        }

        Long memberId = Long.parseLong(String.valueOf(sessionId));

        MembershipGrade membershipGrade = memberService.getMemberMembershipGrade(memberId);

        if (membershipGrade == null) {
            result.put("result", "fail");
            result.put("message", "멤버십 등급 정보가 없습니다.");
            return result;
        }

        result.put("result", "success");
        result.put("membershipGrade", membershipGrade);

        return result;
    }

}
