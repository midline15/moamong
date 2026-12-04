package com.mori.moamong.payment.controller;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HashMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mori.moamong.dto.Payment;
import com.mori.moamong.order.service.OrderService;
import com.mori.moamong.payment.service.PaymentService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Controller
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderService orderService;

    @Value("${toss.payments.client-key:}")
    private String tossClientKey;

    @Value("${toss.payments.webhook-secret:}")
    private String tossWebhookSecret;

    @Value("${portone.imp.code}")
    private String impCode;

    @RequestMapping("/payment/index.do")
    public String paymentIndex(Model model) {
        model.addAttribute("impCode", impCode);
        return "payment/index";
    }

    @GetMapping("/payment/toss/success.do")
    public String tossSuccess(
            @RequestParam String paymentKey,
            @RequestParam String orderId,
            @RequestParam Long amount,
            HttpSession session) {

        Long memberId = getMemberId(session);

        if (memberId == null) {
            return "redirect:/member/login.do";
        }

        try {
            System.out.println("========== 토스 가상계좌 승인 요청 ==========");
            System.out.println("paymentKey: " + paymentKey);
            System.out.println("orderId: " + orderId);
            System.out.println("amount: " + amount);

            Payment payment = paymentService.confirmTossVirtualAccount(
                    paymentKey, orderId, amount, memberId);

            // 결제 확인 성공 후 바로 구매 세션 정보 삭제
            session.removeAttribute("directPurchase");

            return "redirect:/order/detail.do?orderId=" + payment.getOrderId();

        } catch (Exception e) {
            System.err.println("========== 토스 가상계좌 승인 실패 ==========");
            e.printStackTrace();

            return "payment/tossFailure";
        }
    }

    // 실제 결제 실패: 실패 페이지 표시
    @GetMapping("/payment/toss/fail.do")
    public String tossFail(
            @RequestParam(value = "draftOrderNumber", required = false) String draftOrderNumber,
            HttpSession session) {

        Long memberId = getMemberId(session);
        if (memberId == null)
            return "redirect:/member/login.do";

        if (draftOrderNumber != null && !draftOrderNumber.isBlank()) {
            try {
                orderService.deletePendingTossOrder(memberId, draftOrderNumber);
            } catch (RuntimeException e) {
                return "payment/tossFailure";
            }
        }

        return "payment/tossFailure";
    }

    // 결제창 닫기: AJAX로 임시 주문 삭제
    @PostMapping(value = "/payment/toss/fail.do", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public String tossFailAjax(
            @RequestParam("draftOrderNumber") String draftOrderNumber,
            HttpSession session) {

        HashMap<String, Object> result = new HashMap<>();

        Long memberId = getMemberId(session);

        if (memberId == null) {
            result.put("result", "fail");
            result.put("message", "로그인이 필요합니다.");
            return new Gson().toJson(result);
        }

        try {
            orderService.deletePendingTossOrder(memberId, draftOrderNumber);
            result.put("result", "success");
        } catch (RuntimeException e) {
            result.put("result", "fail");
            result.put("message", "임시 주문 삭제에 실패했습니다.");
        }

        return new Gson().toJson(result);
    }

    @PostMapping(value = "/payment/toss/webhook.dox", consumes = "application/json")
    @ResponseBody
    public ResponseEntity<String> tossDepositWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "tosspayments-webhook-signature", required = false) String signature,
            @RequestHeader(value = "tosspayments-webhook-transmission-time", required = false) String transmissionTime) {
        if (tossWebhookSecret == null || tossWebhookSecret.isBlank()
                || !isFresh(transmissionTime) || !verifySignature(rawBody, transmissionTime, signature)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid webhook signature");
        }
        try {
            JsonObject body = JsonParser.parseString(rawBody).getAsJsonObject();
            String eventType = stringField(body, "eventType");
            if (eventType != null && !"DEPOSIT_CALLBACK".equals(eventType)) {
                return ResponseEntity.badRequest().body("Unsupported event");
            }
            // DEPOSIT_CALLBACK documents its fields at the top level. Also accept a wrapped
            // payload.
            JsonObject data = body.has("data") && body.get("data").isJsonObject()
                    ? body.getAsJsonObject("data")
                    : body;
            String orderNumber = stringField(data, "orderId");
            String status = stringField(data, "status");
            String secret = stringField(data, "secret");
            if (orderNumber == null || status == null || secret == null) {
                return ResponseEntity.badRequest().body("Invalid webhook body");
            }
            orderService.handleTossDepositWebhook(orderNumber, status, secret);
            return ResponseEntity.ok("OK");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid webhook body");
        } catch (RuntimeException e) {
            log.error("Toss deposit webhook processing failed", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Webhook processing failed");
        }
    }

    private Long getMemberId(HttpSession session) {
        Object value = session.getAttribute("sessionId");
        return value == null ? null : Long.parseLong(String.valueOf(value));
    }

    private String stringField(JsonObject object, String name) {
        return object.has(name) && !object.get(name).isJsonNull() ? object.get(name).getAsString() : null;
    }

    private boolean isFresh(String transmissionTime) {
        if (transmissionTime == null || transmissionTime.isBlank())
            return false;
        try {
            Instant sentAt;
            try {
                long timestamp = Long.parseLong(transmissionTime);
                if (timestamp < 100000000000L)
                    timestamp = Math.multiplyExact(timestamp, 1000L);
                sentAt = Instant.ofEpochMilli(timestamp);
            } catch (NumberFormatException e) {
                sentAt = OffsetDateTime.parse(transmissionTime).toInstant();
            }
            return Duration.between(sentAt, Instant.now()).abs().compareTo(Duration.ofMinutes(5)) <= 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private boolean verifySignature(String rawBody, String transmissionTime, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank() || transmissionTime == null)
            return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(tossWebhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((rawBody + ":" + transmissionTime).getBytes(StandardCharsets.UTF_8));
            for (String entry : signatureHeader.split(",")) {
                String value = entry.trim();
                int versionIndex = value.indexOf("v1:");
                if (versionIndex < 0)
                    continue;
                byte[] received = Base64.getDecoder().decode(value.substring(versionIndex + 3));
                if (java.security.MessageDigest.isEqual(expected, received))
                    return true;
            }
            return false;
        } catch (NoSuchAlgorithmException | InvalidKeyException | IllegalArgumentException e) {
            return false;
        }
    }
}
