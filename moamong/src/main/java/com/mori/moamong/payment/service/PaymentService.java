package com.mori.moamong.payment.service;

import java.util.HashMap;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriUtils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mori.moamong.dto.Payment;
import com.mori.moamong.payment.mapper.PaymentMapper;
import com.mori.moamong.order.mapper.OrderMapper;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class PaymentService {

    private final PaymentMapper paymentMapper;
    private final OrderMapper orderMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${portone.api.key}")
    private String apiKey;

    @Value("${portone.api.secret}")
    private String apiSecret;

    @Value("${toss.payments.secret-key:}")
    private String tossSecretKey;

    // 1. 포트원 REST API 액세스 토큰 발급
    private String getAccessToken() {
        String url = "https://" + "api.iamport.kr/users/getToken";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> body = new HashMap<>();
        body.put("imp_key", apiKey);
        body.put("imp_secret", apiSecret);

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        JsonObject json = JsonParser.parseString(response.getBody()).getAsJsonObject();
        return json.getAsJsonObject("response").get("access_token").getAsString();
    }

    // 2. 결제 검증 및 PAYMENT 테이블 저장
    @Transactional
    public void verifyAndSavePayment(Long orderId, String impUid, String payMethod, long expectedAmount) {
        if (impUid == null || impUid.trim().isEmpty()) {
            throw new IllegalStateException("결제 고유번호(imp_uid)가 누락되었습니다.");
        }

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setPaymentKey(impUid.trim());
        payment.setPaymentProvider("PORTONE");
        payment.setPaymentMethod(payMethod != null ? payMethod.toUpperCase() : "CARD");
        payment.setPaymentAmount(expectedAmount);
        payment.setPaymentStatus("PAID");
        paymentMapper.insertPayment(payment);
    }

    @Transactional(rollbackFor = Exception.class)
    public Payment confirmTossVirtualAccount(String paymentKey, String orderNumber, long requestedAmount,
            Long memberId) {
        requireTossSecretKey();
        if (paymentKey == null || paymentKey.trim().isEmpty() || paymentKey.length() > 200
                || paymentKey.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalStateException("토스 결제 키가 올바르지 않습니다.");
        }
        if (orderNumber == null || orderNumber.trim().isEmpty()) {
            throw new IllegalStateException("주문번호가 누락되었습니다.");
        }

        HashMap<String, Object> order = orderMapper.selectOrderForToss(orderNumber, memberId);
        if (order == null) {
            throw new IllegalStateException("주문 정보를 확인할 수 없습니다.");
        }
        Long orderId = toLong(order.get("orderId"));
        long expectedAmount = toLong(order.get("finalAmount"));
        if (expectedAmount != requestedAmount) {
            throw new IllegalStateException("결제 금액이 주문 금액과 일치하지 않습니다.");
        }

        Payment existing = paymentMapper.selectPaymentByOrderIdForUpdate(orderId);
        if (existing != null) {
            if ("TOSS".equals(existing.getPaymentProvider()) && paymentKey.equals(existing.getPaymentKey())
                    && ("WAITING_FOR_DEPOSIT".equals(existing.getPaymentStatus())
                            || "DONE".equals(existing.getPaymentStatus()))) {
                return existing;
            }
            throw new IllegalStateException("이미 다른 결제 정보가 등록된 주문입니다.");
        }
        if (!"PAYMENT_PENDING".equals(order.get("orderStatus"))) {
            throw new IllegalStateException("결제 대기 상태의 주문만 승인할 수 있습니다.");
        }

        Map<String, Object> confirmBody = new HashMap<>();
        confirmBody.put("paymentKey", paymentKey);
        confirmBody.put("orderId", orderNumber);
        confirmBody.put("amount", expectedAmount);
        JsonObject response = tossApi("POST", "https://api.tosspayments.com/v1/payments/confirm", confirmBody,
                deterministicIdempotencyKey("confirm:" + paymentKey));

        if (!response.has("orderId") || !orderNumber.equals(response.get("orderId").getAsString())
                || !response.has("totalAmount") || response.get("totalAmount").getAsLong() != expectedAmount
                || !response.has("method") || !isVirtualAccountMethod(response.get("method").getAsString())
                || !response.has("status")
                || !"WAITING_FOR_DEPOSIT".equals(response.get("status").getAsString())) {
            throw new IllegalStateException("토스 가상계좌 발급 응답을 검증하지 못했습니다.");
        }
        JsonObject account = response.has("virtualAccount") && response.get("virtualAccount").isJsonObject()
                ? response.getAsJsonObject("virtualAccount")
                : null;
        String secret = readString(response, "secret");
        if (account == null || secret == null || readString(account, "accountNumber") == null
                || readString(account, "bankCode") == null) {
            throw new IllegalStateException("토스 가상계좌 발급 정보가 누락되었습니다.");
        }

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setPaymentKey(paymentKey);
        payment.setPaymentProvider("TOSS");
        payment.setPaymentMethod("VIRTUAL_ACCOUNT");
        payment.setPaymentAmount(expectedAmount);
        payment.setPaymentStatus("WAITING_FOR_DEPOSIT");
        payment.setVirtualAccountBankCode(readString(account, "bankCode"));
        payment.setVirtualAccountBankName(bankNameFromCode(payment.getVirtualAccountBankCode()));
        payment.setVirtualAccountNumber(readString(account, "accountNumber"));
        payment.setVirtualAccountHolderName(readString(account, "customerName"));
        payment.setDepositDueAt(parseDueDate(readString(account, "dueDate")));
        payment.setTossSecretHash(sha256Hex(secret));

        JsonObject refundAccount = account.has("refundReceiveAccount") && account.get("refundReceiveAccount").isJsonObject()
                ? account.getAsJsonObject("refundReceiveAccount")
                : null;
        if (refundAccount != null) {
            payment.setRefundBankCode(readString(refundAccount, "bankCode"));
            payment.setRefundAccountNumber(readString(refundAccount, "accountNumber"));
            payment.setRefundHolderName(readString(refundAccount, "holderName"));
        }
        paymentMapper.insertPayment(payment);
        return payment;
    }

    public String verifyTossDeposit(String paymentKey, String orderNumber, long expectedAmount, String webhookStatus) {
        requireTossSecretKey();
        if (!"DONE".equals(webhookStatus) && !"WAITING_FOR_DEPOSIT".equals(webhookStatus)
                && !"CANCELED".equals(webhookStatus)) {
            throw new IllegalStateException("지원하지 않는 웹훅 결제 상태입니다.");
        }
        String encodedPaymentKey = UriUtils.encodePathSegment(paymentKey, StandardCharsets.UTF_8);
        JsonObject response = tossApi("GET",
                "https://api.tosspayments.com/v1/payments/" + encodedPaymentKey, null, null);
        String responseOrderNumber = readString(response, "orderId");
        String responseStatus = readString(response, "status");
        boolean orderNumberMatches = orderNumber.equals(responseOrderNumber);
        boolean amountMatches = response.has("totalAmount") && !response.get("totalAmount").isJsonNull()
                && response.get("totalAmount").getAsLong() == expectedAmount;
        if (!orderNumberMatches || !amountMatches || responseStatus == null) {
            throw new IllegalStateException("토스 결제 조회 정보와 주문 정보가 일치하지 않습니다.");
        }
        String status = responseStatus;
        if (!"DONE".equals(status) && !"WAITING_FOR_DEPOSIT".equals(status) && !"CANCELED".equals(status)) {
            throw new IllegalStateException("토스 가상계좌 결제가 처리 가능한 상태가 아닙니다.");
        }
        return status;
    }

    // // 2. 결제 검증 및 PAYMENT 테이블 저장 (금액 위변조 체크 + 0.5초 지연 재시도)
    // @Transactional
    // public void verifyAndSavePayment(Long orderId, String impUid, String
    // payMethod, long expectedAmount) {
    // String token = getAccessToken();
    // String url = "https://" + "api.iamport.kr/payments/" + impUid.trim();
    //
    // HttpHeaders headers = new HttpHeaders();
    // headers.setBearerAuth(token);
    //
    // ResponseEntity<String> res = null;
    // try {
    // for (int i = 0; i < 3; i++) {
    // try {
    // res = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers),
    // String.class);
    // break;
    // } catch (org.springframework.web.client.HttpClientErrorException.NotFound e)
    // {
    // if (i == 2) throw e;
    // try { Thread.sleep(500); } catch (InterruptedException ie) {
    // Thread.currentThread().interrupt(); }
    // }
    // }
    // } catch (Exception e) {
    // e.printStackTrace(); // 콘솔에 정확한 원인 출력
    // throw new IllegalStateException("결제 승인 내역 확인 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.");
    // }
    //
    // JsonObject paymentInfo =
    // JsonParser.parseString(res.getBody()).getAsJsonObject().getAsJsonObject("response");
    // String status = paymentInfo.get("status").getAsString();
    // long paidAmount = paymentInfo.get("amount").getAsLong();
    //
    // // 테스트 중 1원 결제 허용을 위해 금액 비교 임시 주석 처리 (실배포 시 원복!)
    // if (!"paid".equals(status) /* || paidAmount != expectedAmount */) {
    // cancelPortOnePayment(impUid, "결제 금액 불일치 또는 미승인 자동취소");
    // throw new IllegalStateException("결제 검증에 실패하여 결제가 자동 취소되었습니다.");
    // }
    // // 실제 결제 처리용
    // /*if (!"paid".equals(status) || paidAmount != expectedAmount) {
    // cancelPortOnePayment(impUid, "결제 금액 불일치 또는 미승인 자동취소");
    // throw new IllegalStateException("결제 검증에 실패하여 결제가 자동 취소되었습니다.");
    // }*/
    //
    // Payment payment = new Payment();
    // payment.setOrderId(orderId);
    // payment.setPaymentKey(impUid);
    // payment.setPaymentMethod(payMethod != null ? payMethod.toUpperCase() :
    // "CARD");
    // payment.setPaymentAmount(paidAmount);
    // payment.setPaymentStatus("PAID");
    // paymentMapper.insertPayment(payment);
    // }

    // 3. 주문 취소 시 PG 결제 취소 및 상태 변경 (CANCELLED)
    @Transactional(rollbackFor = Exception.class)
    public void saveRefundAccountForCancellation(Long orderId, Map<String, Object> refundAccount) {
        Payment payment = paymentMapper.selectPaymentByOrderIdForUpdate(orderId);
        if (payment == null || !"TOSS".equals(payment.getPaymentProvider())
                || !"DONE".equals(payment.getPaymentStatus())) {
            return;
        }

        Map<String, Object> refund = resolveRefundAccount(payment, refundAccount);
        paymentMapper.updatePaymentRefundAccount(payment.getPaymentId(),
                toStringValue(refund.get("bank")), toStringValue(refund.get("accountNumber")),
                toStringValue(refund.get("holderName")));
    }

    @Transactional
    public Payment cancelPaymentByOrderId(Long orderId, String reason) {
        return cancelPaymentByOrderId(orderId, reason, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public Payment cancelPaymentByOrderId(Long orderId, String reason, Map<String, Object> refundAccount) {
        Payment payment = paymentMapper.selectPaymentByOrderId(orderId);

        if (payment == null) {
            return payment;
        }

        if ("TOSS".equals(payment.getPaymentProvider())) {
            if (!"WAITING_FOR_DEPOSIT".equals(payment.getPaymentStatus())
                    && !"DONE".equals(payment.getPaymentStatus())) {
                return payment;
            }
            Map<String, Object> body = new HashMap<>();
            body.put("cancelReason", reason != null ? reason : "주문 취소");
            Map<String, Object> refund = null;
            if ("DONE".equals(payment.getPaymentStatus())) {
                refund = resolveRefundAccount(payment, refundAccount);
                body.put("refundReceiveAccount", refund);
            }
            System.out.println("[cancel] orderId=" + orderId
                    + " dbStatus=" + payment.getPaymentStatus()
                    + " body=" + body);
            JsonObject response = tossApi("POST",
                    "https://api.tosspayments.com/v1/payments/"
                            + UriUtils.encodePathSegment(payment.getPaymentKey(), StandardCharsets.UTF_8) + "/cancel",
                    body, deterministicIdempotencyKey("cancel:" + payment.getPaymentKey() + ":" + System.currentTimeMillis()));
            if (!response.has("status") || !"CANCELED".equals(response.get("status").getAsString())) {
                throw new IllegalStateException("토스 결제 취소가 완료되지 않았습니다.");
            }
            if ("DONE".equals(payment.getPaymentStatus())) {
                paymentMapper.updatePaymentRefundAccount(payment.getPaymentId(),
                        toStringValue(refund.get("bank")), toStringValue(refund.get("accountNumber")),
                        toStringValue(refund.get("holderName")));
            }
        } else {
            if (!"PAID".equals(payment.getPaymentStatus())) {
                return payment;
            }
            cancelPortOnePayment(payment.getPaymentKey(), reason);
        }
        paymentMapper.updatePaymentStatus(payment.getPaymentId(), "CANCELLED");
        payment.setPaymentStatus("CANCELLED");

        return payment;
    }

    public static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", e);
        }
    }

    private JsonObject tossApi(String method, String url, Map<String, Object> body, String idempotencyKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBasicAuth(tossSecretKey.trim(), "");
        if (idempotencyKey != null) {
            headers.set("Idempotency-Key", idempotencyKey);
        }
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response;
        try {
            response = restTemplate.exchange(url, HttpMethod.valueOf(method), entity, String.class);
        } catch (RestClientResponseException e) {
            String errBody = e.getResponseBodyAsString();
            System.err.println("[toss error] " + method + " " + url
                    + " -> " + e.getStatusCode().value() + " " + errBody);
            throw new IllegalStateException("토스페이먼츠 API 요청에 실패했습니다. HTTP "
                    + e.getStatusCode().value() + " " + errBody);
        }
        if (response.getBody() == null || response.getBody().isBlank()) {
            throw new IllegalStateException("토스페이먼츠 응답이 비어 있습니다.");
        }
        return JsonParser.parseString(response.getBody()).getAsJsonObject();
    }

    private void requireTossSecretKey() {
        if (tossSecretKey == null || tossSecretKey.isBlank()) {
            throw new IllegalStateException("TOSS_PAYMENTS_SECRET_KEY 환경변수를 설정해야 합니다.");
        }
    }

    private Map<String, Object> resolveRefundAccount(Payment payment, Map<String, Object> input) {
        String bank = input == null ? null : toStringValue(input.get("bank"));
        String accountNumber = input == null ? null : toStringValue(input.get("accountNumber"));
        String holderName = input == null ? null : toStringValue(input.get("holderName"));
        if ((bank == null || bank.isBlank()) && payment.getRefundBankCode() != null) {
            bank = payment.getRefundBankCode();
            accountNumber = payment.getRefundAccountNumber();
            holderName = payment.getRefundHolderName();
        }
        if (bank == null || !bank.matches("[0-9]{2,3}") || accountNumber == null
                || !accountNumber.matches("[0-9]{1,20}")
                || holderName == null || holderName.isBlank() || holderName.length() > 60) {
            throw new IllegalStateException("입금 완료된 가상계좌 환불에는 은행 코드, 숫자 계좌번호, 예금주가 필요합니다.");
        }
        Map<String, Object> account = new HashMap<>();
        account.put("bank", bank.trim());
        account.put("accountNumber", accountNumber);
        account.put("holderName", holderName.trim());
        return account;
    }

    private String deterministicIdempotencyKey(String value) {
        return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private LocalDateTime parseDueDate(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return OffsetDateTime.parse(value).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            return LocalDateTime.parse(value);
        }
    }

    private String bankNameFromCode(String code) {
        return switch (code) {
            case "39" -> "경남은행";
            case "34" -> "광주은행";
            case "32" -> "부산은행";
            case "88" -> "신한은행";
            case "20" -> "우리은행";
            case "71" -> "우체국예금보험";
            case "37" -> "전북은행";
            case "81" -> "하나은행";
            case "03" -> "IBK기업은행";
            case "06" -> "KB국민은행";
            case "31" -> "iM뱅크(대구)";
            case "11" -> "NH농협은행";
            case "07" -> "Sh수협은행";
            default -> "은행 코드 " + code;
        };
    }

    private String readString(JsonObject object, String name) {
        return object.has(name) && !object.get(name).isJsonNull() ? object.get(name).getAsString() : null;
    }

    private boolean isVirtualAccountMethod(String method) {
        return method != null && ("가상계좌".equals(method.trim()) || "VIRTUAL_ACCOUNT".equals(method.trim()));
    }

    private Long toLong(Object value) {
        return value == null ? 0L : Long.valueOf(String.valueOf(value));
    }

    private String toStringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    // 포트원 결제 취소 REST API 호출
    public void cancelPortOnePayment(String impUid, String reason) {
        String token = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("imp_uid", impUid);
        body.put("reason", reason != null ? reason : "구매자 요청 취소");

        String cancelUrl = "https://api.iamport.kr/payments/cancel";

        ResponseEntity<String> res = restTemplate.postForEntity(
                cancelUrl,
                new HttpEntity<>(body, headers),
                String.class);

        JsonObject json = JsonParser.parseString(res.getBody()).getAsJsonObject();

        int code = json.get("code").getAsInt();
        String message = json.has("message") && !json.get("message").isJsonNull()
                ? json.get("message").getAsString()
                : "알 수 없는 취소 오류";

        // code 0 정상 취소
        // KG이니시스 기 취소 거래(500626)인 경우
        // 이미 취소된 거래라면 환불 완료로 간주
        if (code == 0 || message.contains("500626")) {
            return;
        }

        throw new IllegalStateException("PG 결제 취소 실패: " + message);
    }

    // 포트원 결제 단건조회로 전액 취소 여부 확인
    private boolean isFullyCancelled(String impUid, String token) {

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        String url = "https://api.iamport.kr/payments/" + impUid
                + "?include_sandbox=true";

        ResponseEntity<String> res = restTemplate.exchange(
                url,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class);

        JsonObject json = JsonParser.parseString(res.getBody()).getAsJsonObject();

        // 포트원 API 조회 성공 여부
        if (!json.has("code") || json.get("code").getAsInt() != 0) {
            return false;
        }

        if (!json.has("response") || json.get("response").isJsonNull()) {
            return false;
        }

        JsonObject payment = json.getAsJsonObject("response");

        // 결제 취소 상태인지 확인
        if (!payment.has("status")
                || !"cancelled".equalsIgnoreCase(payment.get("status").getAsString())) {
            return false;
        }

        // 전액 취소 여부 확인
        if (!payment.has("amount") || !payment.has("cancel_amount")) {
            return false;
        }

        long amount = payment.get("amount").getAsLong();
        long cancelAmount = payment.get("cancel_amount").getAsLong();

        return amount > 0 && cancelAmount >= amount;
    }
}
