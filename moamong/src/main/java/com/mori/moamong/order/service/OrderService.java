package com.mori.moamong.order.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.google.gson.Gson;
import com.mori.moamong.dto.MembershipGrade;
import com.mori.moamong.dto.Order;
import com.mori.moamong.dto.OrderStats;
import com.mori.moamong.dto.Payment;
import com.mori.moamong.member.mapper.AddressMapper;
import com.mori.moamong.member.service.MemberService;
import com.mori.moamong.notification.service.NotificationService;
import com.mori.moamong.order.mapper.OrderMapper;
import com.mori.moamong.payment.service.PaymentService;
import com.mori.moamong.payment.mapper.PaymentMapper;
import com.mori.moamong.point.service.PointService;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final AddressMapper addressMapper;
    private final PaymentService paymentService;
    private final PaymentMapper paymentMapper;
    private final MemberService memberService;
    private final NotificationService notificationService;
    private final PointService pointService;

    private static final int FREE_SHIPPING_MIN = 30000;
    private static final int BASIC_SHIPPING_FEE = 3000;

    // ==================== 1. 주문서(Checkout) 초기 데이터 조회 ====================
    public HashMap<String, Object> getCheckoutData(Long memberId, List<Long> cartItemIds) {
        HashMap<String, Object> res = new HashMap<>();

        if (cartItemIds == null || cartItemIds.isEmpty()) {
            res.put("result", "fail");
            res.put("message", "주문할 상품이 선택되지 않았습니다.");
            return res;
        }

        List<HashMap<String, Object>> items = orderMapper.selectCheckoutCartItems(memberId, cartItemIds);
        if (items.isEmpty() || items.size() != cartItemIds.size()) {
            res.put("result", "fail");
            res.put("message", "유효하지 않거나 이미 삭제된 상품이 포함되어 있습니다.");
            return res;
        }
        int productTotal = 0;
        int optionTotal = 0;
        for (HashMap<String, Object> item : items) {
            String type = String.valueOf(item.get("itemType"));
            String status = String.valueOf(item.get("itemStatus"));
            int basePrice = toInt(item.get("basePrice"));
            int qty = toInt(item.get("quantity"));
            int extraPricePerOne = 0;

            if (!"SELLING".equals(status)) {
                res.put("result", "fail");
                res.put("message", "[" + item.get("itemName") + "] 상품은 현재 판매 중이 아닙니다.");
                return res;
            }

            if ("PRODUCT".equals(type)) {
                int stock = toInt(item.get("stockQuantity"));
                if (stock < qty) {
                    res.put("result", "fail");
                    res.put("message", "[" + item.get("itemName") + "] 재고가 부족합니다. (현재 재고: " + stock + "개)");
                    return res;
                }

                // 단품 추가 옵션 조회
                Long cartItemId = toLong(item.get("cartItemId"));
                List<HashMap<String, Object>> productExtras = orderMapper.selectCheckoutProductExtras(cartItemId);

                // 옵션 추가 금액 합산
                for (HashMap<String, Object> pe : productExtras) {
                    extraPricePerOne += toInt(pe.get("additionalPrice"));
                    pe.put("optionValue", "");
                }

                item.put("productExtras", productExtras);
                item.put("packageItems", List.of());
                item.put("packageExtras", List.of());

            } else {
                Long cartItemId = toLong(item.get("cartItemId"));
                List<HashMap<String, Object>> pkgItems = orderMapper.selectCheckoutPackageItems(cartItemId);

                for (HashMap<String, Object> pi : pkgItems) {
                    extraPricePerOne += toInt(pi.get("additionalPrice"));
                    int needQty = toInt(pi.get("itemQuantity")) * qty;
                    int subStock = toInt(pi.get("selectedProductStock"));
                    String subStatus = String.valueOf(pi.get("selectedProductStatus"));

                    if (!"SELLING".equals(subStatus) || subStock < needQty) {
                        res.put("result", "fail");
                        res.put("message", "[" + item.get("itemName") + "] 구성 상품 중 품절 또는 재고 부족 상품이 있습니다.");
                        return res;
                    }
                }

                List<HashMap<String, Object>> pkgExtras = orderMapper.selectCheckoutPackageExtras(cartItemId);
                for (HashMap<String, Object> pe : pkgExtras) {
                    extraPricePerOne += toInt(pe.get("additionalPrice"));
                    pe.put("optionValue", "");
                }
                item.put("packageItems", pkgItems);
                item.put("packageExtras", pkgExtras);
            }
            int unitPrice = basePrice + extraPricePerOne;
            int lineAmount = unitPrice * qty;
            item.put("unitPrice", unitPrice);
            item.put("lineAmount", lineAmount);

            productTotal += (basePrice * qty);
            optionTotal += (extraPricePerOne * qty);
        }
        int sumAmount = productTotal + optionTotal;
        int shippingFee = sumAmount >= FREE_SHIPPING_MIN ? 0 : BASIC_SHIPPING_FEE;
        int finalAmount = sumAmount + shippingFee;

        HashMap<String, Object> defaultAddr = addressMapper.selectDefaultAddress(memberId);
        List<HashMap<String, Object>> addrList = addressMapper.selectAddressList(memberId);

        res.put("result", "success");
        res.put("items", items);
        res.put("defaultAddress", defaultAddr);
        res.put("addressList", addrList);
        res.put("totalProductAmount", productTotal);
        res.put("totalAdditionalAmount", optionTotal);
        res.put("shippingFee", shippingFee);
        res.put("finalAmount", finalAmount);

        res.put("availableCoupons", orderMapper.selectAvailableMemberCoupons(memberId));
        Integer pointBal = pointService.getPointBalance(memberId);
        res.put("availablePoint", pointBal != null ? pointBal : 0);
        return res;
    }

    // ==================== 2. 주문 생성 (PG 검증 + 스냅샷 + 재고 차감) ====================
    @Transactional
    public HashMap<String, Object> createOrder(Long memberId, Map<String, Object> payload) {
        HashMap<String, Object> res = new HashMap<>();

        List<Long> cartItemIds = parseLongList(payload.get("cartItemIds"));
        String name = toStr(payload.get("recipientName"));
        String phone = toStr(payload.get("recipientPhone"));
        String zip = toStr(payload.get("postalCode"));
        String addr1 = toStr(payload.get("addressDefault"));
        String addr2 = toStr(payload.get("addressDetail"));
        String impUid = toStr(payload.get("impUid"));
        String payMethod = toStr(payload.get("payMethod"));
        String paymentProvider = toStr(payload.get("paymentProvider")).toUpperCase();
        if (paymentProvider.isEmpty()) {
            paymentProvider = "PORTONE";
        }
        if (!"PORTONE".equals(paymentProvider) && !"TOSS".equals(paymentProvider)) {
            res.put("result", "fail");
            res.put("message", "지원하지 않는 결제수단입니다.");
            return res;
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> directPurchase = (Map<String, Object>) payload.get("directPurchase");
        boolean isDirect = (directPurchase != null && (cartItemIds.isEmpty() || cartItemIds.contains(-1L)));

        if (cartItemIds.isEmpty() && !isDirect) {

            res.put("result", "fail");
            res.put("message", "주문할 상품이 없습니다.");
            return res;
        }
        if (name.isEmpty() || phone.isEmpty() || zip.isEmpty() || addr1.isEmpty()) {
            res.put("result", "fail");
            res.put("message", "배송지 필수 정보를 모두 입력해주세요.");
            return res;
        }
        Map<String, Object> extraValues = toMap(payload.get("extraValues"));
        HashMap<String, Object> check = isDirect
                ? getDirectCheckoutData(memberId, directPurchase)
                : getCheckoutData(memberId, cartItemIds);
        if (!"success".equals(check.get("result"))) {
            if (!impUid.isEmpty()) {
                paymentService.cancelPortOnePayment(impUid, "주문 검증 실패 자동취소");
            }
            return check;
        }
        @SuppressWarnings("unchecked")
        List<HashMap<String, Object>> items = (List<HashMap<String, Object>>) check.get("items");
        long rawProductSum = toInt(check.get("totalProductAmount")) + toInt(check.get("totalAdditionalAmount"));
        long shippingFee = toInt(check.get("shippingFee"));
        long beforeDiscountAmount = rawProductSum + shippingFee;

        // 1) 쿠폰 할인 서버 검증 및 계산
        Long memberCouponId = toLong(payload.get("memberCouponId"));
        long discountAmount = 0L;
        if (memberCouponId != null && memberCouponId > 0) {
            HashMap<String, Object> coupon = orderMapper.selectUsableMemberCouponOne(memberId, memberCouponId);
            if (coupon == null) {
                if (!impUid.isEmpty())
                    paymentService.cancelPortOnePayment(impUid, "유효하지 않은 쿠폰 자동취소");
                res.put("result", "fail");
                res.put("message", "사용할 수 없거나 만료된 쿠폰입니다.");
                return res;
            }
            long minOrder = toInt(coupon.get("minimumOrderAmount"));
            if (rawProductSum < minOrder) {
                if (!impUid.isEmpty())
                    paymentService.cancelPortOnePayment(impUid, "쿠폰 최소주문금액 미달 자동취소");
                res.put("result", "fail");
                res.put("message", "쿠폰 최소 주문 금액(" + minOrder + "원)을 충족하지 못했습니다.");
                return res;
            }
            String discountType = toStr(coupon.get("discountType"));
            long discountValue = toInt(coupon.get("discountValue"));
            if ("PERCENT".equalsIgnoreCase(discountType)) {
                discountAmount = (rawProductSum * discountValue) / 100L;
                int maxDisc = toInt(coupon.get("maximumDiscountAmount"));
                if (maxDisc > 0 && discountAmount > maxDisc) {
                    discountAmount = maxDisc;
                }
            } else {
                discountAmount = discountValue;
            }
            if (discountAmount > rawProductSum) {
                discountAmount = rawProductSum;
            }
        }

        // 2) 포인트 사용 서버 검증 및 계산
        long requestedPoint = Math.max(0L, toInt(payload.get("usedPoint")));
        long usedPoint = 0L;
        if (requestedPoint > 0) {
            Integer currentPointObj = pointService.getPointBalance(memberId);
            long currentPoint = currentPointObj != null ? currentPointObj : 0L;
            if (requestedPoint > currentPoint) {
                if (!impUid.isEmpty())
                    paymentService.cancelPortOnePayment(impUid, "보유 포인트 초과 자동취소");
                res.put("result", "fail");
                res.put("message", "보유 포인트를 초과하여 사용할 수 없습니다.");
                return res;
            }
            long maxUsablePoint = Math.max(0L, beforeDiscountAmount - discountAmount);
            usedPoint = Math.min(requestedPoint, maxUsablePoint);
        }

        long finalAmount = Math.max(0L, beforeDiscountAmount - discountAmount - usedPoint);
        if ("TOSS".equals(paymentProvider) && finalAmount < 200) {
            res.put("result", "fail");
            res.put("message", "가상계좌 결제는 200원 이상부터 이용할 수 있습니다.");
            return res;
        }

        // 멤버십 누적 금액 (배송비 제외)
        long membershipAmount = Math.max(0L, finalAmount - shippingFee);

        String orderNumber = makeOrderNumber();
        HashMap<String, Object> orderMap = new HashMap<>();
        orderMap.put("memberId", memberId);
        orderMap.put("orderNumber", orderNumber);
        orderMap.put("recipientName", name);
        orderMap.put("recipientPhone", phone);
        orderMap.put("postalCode", zip);
        orderMap.put("addressDefault", addr1);
        orderMap.put("addressDetail", addr2);
        orderMap.put("totalProductAmount", toInt(check.get("totalProductAmount")));
        orderMap.put("totalAdditionalAmount", toInt(check.get("totalAdditionalAmount")));
        orderMap.put("discountAmount", discountAmount);
        orderMap.put("usedPoint", usedPoint);
        orderMap.put("shippingFee", shippingFee);
        orderMap.put("finalAmount", finalAmount);
        orderMap.put("orderStatus", "TOSS".equals(paymentProvider) ? "PAYMENT_PENDING" : "PAID");

        try {
            orderMapper.insertOrder(orderMap);
            Long orderId = toLong(orderMap.get("orderId"));

            // 쿠폰 사용 처리 및 ORDER_COUPON 이력 기록
            if (memberCouponId != null && memberCouponId > 0 && discountAmount > 0) {
                int usedOk = orderMapper.useMemberCoupon(memberId, memberCouponId);
                if (usedOk == 0) {
                    throw new IllegalStateException("이미 사용되었거나 만료된 쿠폰입니다.");
                }
                HashMap<String, Object> ocMap = new HashMap<>();
                ocMap.put("orderId", orderId);
                ocMap.put("memberCouponId", memberCouponId);
                ocMap.put("discountAmount", discountAmount);
                orderMapper.insertOrderCoupon(ocMap);
            }

            // 포인트 차감 이력(POINT_HISTORY) 기록
            if (usedPoint > 0) {
                pointService.addPointHistory(memberId, orderId, "USE", (int) -usedPoint,
                        "주문 결제 포인트 사용 (" + orderNumber + ")");
            }

            // [테스트결제용] PG 검증 금액 1원 고정 (원복 시 아래 1줄 삭제)
            long testPayAmount = 1L;
            if (!impUid.isEmpty()) {
                // [테스트결제용] 원복 시 testPayAmount -> finalAmount 로 변경
                paymentService.verifyAndSavePayment(orderId, impUid, payMethod, testPayAmount);
            }

            for (HashMap<String, Object> item : items) {
                String type = String.valueOf(item.get("itemType"));
                Long productId = toLong(item.get("productId"));
                Long packageId = toLong(item.get("packageId"));
                int qty = toInt(item.get("quantity"));

                HashMap<String, Object> itemMap = new HashMap<>();
                itemMap.put("orderId", orderId);
                itemMap.put("productId", productId);
                itemMap.put("packageId", packageId);
                itemMap.put("itemNameSnapshot", item.get("itemName"));
                itemMap.put("unitPrice", toInt(item.get("unitPrice")));
                itemMap.put("quantity", qty);
                itemMap.put("lineAmount", toInt(item.get("lineAmount")));

                orderMapper.insertOrderItem(itemMap);
                Long orderItemId = toLong(itemMap.get("orderItemId"));
                if ("PRODUCT".equals(type)) {

                    // 단품 추가 옵션 스냅샷 저장
                    @SuppressWarnings("unchecked")
                    List<HashMap<String, Object>> productExtras = (List<HashMap<String, Object>>) item
                            .get("productExtras");

                    if (productExtras != null) {
                        for (HashMap<String, Object> pe : productExtras) {
                            HashMap<String, Object> peMap = new HashMap<>();

                            peMap.put("orderItemId", orderItemId);
                            peMap.put("sourceProductExtraOptionId",
                                    toLong(pe.get("productExtraOptionId")));
                            peMap.put("extraTypeSnapshot", pe.get("extraType"));
                            peMap.put("optionNameSnapshot", pe.get("extraName"));
                            peMap.put("optionValue", pe.get("optionName"));
                            peMap.put("additionalPrice", toInt(pe.get("additionalPrice")));

                            orderMapper.insertOrderProductExtra(peMap);
                        }
                    }

                    // 단품 재고 차감
                    int ok = orderMapper.decreaseProductStock(productId, qty);
                    if (ok == 0) {
                        throw new IllegalStateException(
                                "[" + item.get("itemName") + "] 재고가 부족하여 주문을 완료할 수 없습니다.");
                    }

                } else {
                    @SuppressWarnings("unchecked")
                    List<HashMap<String, Object>> pkgItems = (List<HashMap<String, Object>>) item.get("packageItems");
                    for (HashMap<String, Object> pi : pkgItems) {
                        Long subProdId = toLong(pi.get("selectedProductId"));
                        int setQty = toInt(pi.get("itemQuantity"));

                        HashMap<String, Object> piMap = new HashMap<>();
                        piMap.put("orderItemId", orderItemId);
                        piMap.put("sourcePackageItemId", toLong(pi.get("packageItemId")));
                        piMap.put("productId", subProdId);
                        piMap.put("productNameSnapshot", pi.get("selectedProductName"));
                        piMap.put("itemRole", pi.get("itemRole"));
                        piMap.put("quantity", setQty);
                        piMap.put("additionalPrice", toInt(pi.get("additionalPrice")));
                        orderMapper.insertOrderPackageItem(piMap);

                        int ok = orderMapper.decreaseProductStock(subProdId, setQty * qty);
                        if (ok == 0) {
                            throw new IllegalStateException(
                                    "구성 상품 [" + pi.get("selectedProductName") + "]의 재고가 부족합니다.");
                        }
                    }

                    @SuppressWarnings("unchecked")
                    List<HashMap<String, Object>> pkgExtras = (List<HashMap<String, Object>>) item.get("packageExtras");
                    for (HashMap<String, Object> pe : pkgExtras) {
                        String extraKey = String.valueOf(pe.get("cartPackageExtraId"));
                        String msg = extraValues.containsKey(extraKey) ? toStr(extraValues.get(extraKey)) : "";

                        HashMap<String, Object> peMap = new HashMap<>();
                        peMap.put("orderItemId", orderItemId);
                        peMap.put("sourcePackageExtraOptionId", toLong(pe.get("packageExtraOptionId")));
                        peMap.put("extraTypeSnapshot", pe.get("extraType"));
                        peMap.put("optionNameSnapshot", pe.get("optionName"));
                        peMap.put("optionValue", msg.isEmpty() ? null : msg);
                        peMap.put("additionalPrice", toInt(pe.get("additionalPrice")));
                        orderMapper.insertOrderPackageExtra(peMap);
                    }
                }
            }

            if (!isDirect && !"TOSS".equals(paymentProvider)) {
                orderMapper.deleteOrderedCartItems(memberId, cartItemIds);
            }
            res.put("result", "success");
            res.put("orderId", orderId);
            res.put("orderNumber", orderNumber);
            res.put("finalAmount", finalAmount);
            res.put("orderName", items.get(0).get("itemName"));

            if ("TOSS".equals(paymentProvider)) {
                res.put("message", "주문이 생성되었습니다. 가상계좌 발급을 진행해 주세요.");
                return res;
            }

            res.put("message", "결제 및 주문이 정상적으로 완료되었습니다.");

            applyPaidOrderEffects(memberId, orderId, orderNumber, membershipAmount);

            return res;
        } catch (Exception e) {
            if (!impUid.isEmpty()) {
                paymentService.cancelPortOnePayment(impUid, "주문 처리 오류 자동취소");
            }
            throw new IllegalStateException(e.getMessage());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleTossDepositWebhook(String orderNumber, String webhookStatus, String webhookSecret) {
        if (!List.of("WAITING_FOR_DEPOSIT", "DONE", "CANCELED").contains(webhookStatus)) {
            throw new IllegalStateException("지원하지 않는 가상계좌 상태입니다.");
        }
        HashMap<String, Object> order = orderMapper.selectOrderForToss(orderNumber, null);
        if (order == null) {
            throw new IllegalStateException("웹훅 주문을 찾을 수 없습니다.");
        }
        Long orderId = toLong(order.get("orderId"));
        Payment payment = paymentMapper.selectPaymentByOrderIdForUpdate(orderId);
        if (payment == null || !"TOSS".equals(payment.getPaymentProvider())
                || !"VIRTUAL_ACCOUNT".equals(payment.getPaymentMethod())
                || payment.getTossSecretHash() == null || webhookSecret == null
                || !MessageDigest.isEqual(payment.getTossSecretHash().getBytes(StandardCharsets.US_ASCII),
                        PaymentService.sha256Hex(webhookSecret).getBytes(StandardCharsets.US_ASCII))) {
            throw new IllegalStateException("가상계좌 웹훅 검증에 실패했습니다.");
        }

        String remoteStatus = paymentService.verifyTossDeposit(payment.getPaymentKey(), orderNumber,
                payment.getPaymentAmount(), webhookStatus);
        String nextPaymentStatus = "CANCELED".equals(remoteStatus) ? "CANCELLED" : remoteStatus;
        String currentPaymentStatus = payment.getPaymentStatus();
        String orderStatus = String.valueOf(order.get("orderStatus"));
        Long memberId = toLong(order.get("memberId"));

        if ("DONE".equals(remoteStatus)) {
            if ("PAYMENT_PENDING".equals(orderStatus)) {
                if (paymentMapper.updatePaymentStatusIfCurrent(payment.getPaymentId(), currentPaymentStatus,
                        "DONE") == 0
                        || orderMapper.updateOrderStatusIfCurrent(orderId, "PAYMENT_PENDING", "PAID") == 0) {
                    throw new IllegalStateException("입금 완료 상태를 저장하지 못했습니다.");
                }
                long membershipAmount = Math.max(0L, toInt(order.get("finalAmount")) - toInt(order.get("shippingFee")));
                applyPaidOrderEffects(memberId, orderId, orderNumber, membershipAmount);
            } else if ("PAID".equals(orderStatus) || "PREPARING".equals(orderStatus)
                    || "SHIPPING".equals(orderStatus) || "DELIVERED".equals(orderStatus)) {
                paymentMapper.updatePaymentStatusIfCurrent(payment.getPaymentId(), currentPaymentStatus, "DONE");
            } else if (!"RETURNED".equals(orderStatus) && !"CANCELED".equals(orderStatus)) {
                throw new IllegalStateException("현재 주문 상태에서는 입금 완료를 처리할 수 없습니다.");
            }
            return;
        }

        if ("WAITING_FOR_DEPOSIT".equals(remoteStatus)) {
            paymentMapper.updatePaymentStatusIfCurrent(payment.getPaymentId(), currentPaymentStatus,
                    "WAITING_FOR_DEPOSIT");
            if ("PAID".equals(orderStatus)) {
                if (orderMapper.updateOrderStatusIfCurrent(orderId, "PAID", "PAYMENT_PENDING") == 1) {
                    long membershipAmount = Math.max(0L,
                            toInt(order.get("finalAmount")) - toInt(order.get("shippingFee")));
                    if (membershipAmount > 0) {
                        memberService.updateMembershipPurchaseAmount(memberId,
                                BigDecimal.valueOf(membershipAmount).negate());
                    }
                    pointService.cancelOrderEarnedPoint(memberId, orderId);
                }
            }
            return;
        }

        paymentMapper.updatePaymentStatusIfCurrent(payment.getPaymentId(), currentPaymentStatus, "CANCELLED");
        if (!"CANCELED".equals(orderStatus) && !"RETURNED".equals(orderStatus)
                && orderMapper.updateOrderStatusIfCurrent(orderId, orderStatus, "CANCELED") == 1) {
            restoreStockByOrder(orderId);
            if (payment.getPaidAt() != null) {
                long membershipAmount = Math.max(0L,
                        toInt(order.get("finalAmount")) - toInt(order.get("shippingFee")));
                if (membershipAmount > 0) {
                    memberService.updateMembershipPurchaseAmount(memberId,
                            BigDecimal.valueOf(membershipAmount).negate());
                }
            }
            restoreOrderCouponAndUsedPoints(order, memberId, orderId);
            pointService.cancelOrderEarnedPoint(memberId, orderId);
            HashMap<String, Object> cancel = new HashMap<>();
            cancel.put("orderId", orderId);
            cancel.put("cancelReason", "토스 가상계좌 결제 취소");
            cancel.put("cancelStatus", "CANCELED");
            cancel.put("cancelAmount", toInt(order.get("finalAmount")));
            if (orderMapper.selectOrderCancel(orderId) == null) {
                orderMapper.insertOrderCancel(cancel);
            }
            notificationService.sendNotification(memberId, "RETURN", "가상계좌 주문이 취소되었습니다.",
                    "주문번호 [" + orderNumber + "] 가상계좌 결제가 취소되었습니다.", orderId);
        }
    }

    // 토스 결제창 취소 시 임시 주문 실제 삭제
    @Transactional(rollbackFor = Exception.class)
    public void deletePendingTossOrder(Long memberId, String orderNumber) {

        // 주문 조회 및 잠금
        HashMap<String, Object> order = orderMapper.selectOrderForToss(orderNumber, memberId);

        if (order == null) {
            return;
        }

        if (!"PAYMENT_PENDING".equals(order.get("orderStatus"))) {
            throw new IllegalStateException("결제 대기 상태의 주문만 삭제할 수 있습니다.");
        }

        Long orderId = toLong(order.get("orderId"));

        // 결제 정보가 이미 생성된 주문은 삭제하지 않음
        Payment payment = paymentMapper.selectPaymentByOrderIdForUpdate(orderId);

        if (payment != null) {
            throw new IllegalStateException("결제 정보가 존재하는 주문은 삭제할 수 없습니다.");
        }

        // 1. 상품 및 패키지 구성 상품 재고 복구
        restoreStockByOrder(orderId);

        // 2. 사용 쿠폰 복구
        HashMap<String, Object> usedCoupon = orderMapper.selectOrderCouponByOrderId(orderId);

        if (usedCoupon != null && usedCoupon.get("memberCouponId") != null) {
            orderMapper.restoreMemberCoupon(
                    toLong(usedCoupon.get("memberCouponId")));
        }

        // 4. 임시 포인트 이력 삭제
        orderMapper.deleteOrderPointHistory(orderId);

        // 5. 주문에 종속된 데이터 삭제
        orderMapper.deleteOrderProductExtrasByOrderId(orderId);
        orderMapper.deleteOrderPackageExtrasByOrderId(orderId);
        orderMapper.deleteOrderPackageItemsByOrderId(orderId);
        orderMapper.deleteOrderCouponByOrderId(orderId);
        orderMapper.deleteOrderItems(orderId);

        // 6. 주문 삭제
        orderMapper.deleteOrder(orderId);
    }

    private void applyPaidOrderEffects(Long memberId, Long orderId, String orderNumber, long membershipAmount) {
        MembershipGrade membership = memberService.getMemberMembershipInfo(memberId);
        if (membership == null) {
            throw new IllegalStateException("회원 멤버십 정보를 찾을 수 없습니다.");
        }
        BigDecimal pointRate = new BigDecimal(String.valueOf(membership.getPointRate()));
        int earnedPoint = BigDecimal.valueOf(membershipAmount)
                .multiply(pointRate).divide(BigDecimal.valueOf(100)).intValue();
        if (earnedPoint > 0) {
            pointService.addPointHistory(memberId, orderId, "EARN", earnedPoint,
                    "멤버십 등급별 구매 적립 (" + orderNumber + ")");
        }
        memberService.updateMembershipPurchaseAmount(memberId, BigDecimal.valueOf(membershipAmount));
        notificationService.sendNotification(memberId, "ORDER", "주문이 정상 완료되었습니다.",
                "주문번호 [" + orderNumber + "] 결제가 완료되었습니다.", orderId);
    }

    private void restoreOrderCouponAndUsedPoints(HashMap<String, Object> order, Long memberId, Long orderId) {
        HashMap<String, Object> usedCoupon = orderMapper.selectOrderCouponByOrderId(orderId);
        if (usedCoupon != null && usedCoupon.get("memberCouponId") != null) {
            orderMapper.restoreMemberCoupon(toLong(usedCoupon.get("memberCouponId")));
        }
        int usedPoints = toInt(order.get("usedPoint"));
        if (usedPoints > 0) {
            pointService.addPointHistory(memberId, orderId, "CANCEL", usedPoints,
                    "가상계좌 취소 포인트 복구 (" + order.get("orderNumber") + ")");
        }
    }

    // ==================== 3. 내 주문 내역 조회 ====================
    public HashMap<String, Object> getOrderList(Long memberId) {
        HashMap<String, Object> res = new HashMap<>();
        List<HashMap<String, Object>> orders = orderMapper.selectOrderList(memberId);
        for (HashMap<String, Object> order : orders) {
            Long orderId = toLong(order.get("orderId"));
            order.put("items", loadOrderItemsWithSnapshots(orderId));
            if ("CANCELED".equals(order.get("orderStatus"))) {
                order.put("cancelInfo", orderMapper.selectOrderCancel(orderId));
            }
        }
        res.put("result", "success");
        res.put("list", orders);
        return res;
    }

    // ==================== 3-1. 주문 상세 단건 조회 ====================
    public HashMap<String, Object> getOrderDetail(Long memberId, Long orderId) {
        HashMap<String, Object> res = new HashMap<>();
        HashMap<String, Object> order = orderMapper.selectOrderOne(orderId, memberId);
        if (order == null) {
            res.put("result", "fail");
            res.put("message", "존재하지 않거나 접근 권한이 없는 주문입니다.");
            return res;
        }
        res.put("result", "success");
        res.put("order", order);
        res.put("items", loadOrderItemsWithSnapshots(orderId));
        res.put("payment", orderMapper.selectOrderPayment(orderId));
        if ("CANCELED".equals(order.get("orderStatus"))) {
            res.put("cancelInfo", orderMapper.selectOrderCancel(orderId));
        }
        return res;
    }

    // ==================== 4. 주문 취소 (PG 결제취소 + 재고복구 + 이력기록) ====================
    public HashMap<String, Object> cancelOrder(Long memberId, Long orderId, String cancelReason) {
        return cancelOrder(memberId, orderId, cancelReason, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> cancelOrder(Long memberId, Long orderId, String cancelReason,
            Map<String, Object> refundAccount) {

        HashMap<String, Object> res = new HashMap<>();

        HashMap<String, Object> order = orderMapper.selectOrderForUpdate(orderId, memberId);

        if (order == null) {
            res.put("result", "fail");
            res.put("message", "존재하지 않거나 접근 권한이 없는 주문입니다.");
            return res;
        }

        String status = String.valueOf(order.get("orderStatus"));

        String reason = (cancelReason == null || cancelReason.trim().isEmpty())
                ? "구매자 단순 변심"
                : cancelReason.trim();

        // 상품준비중: 관리자 취소 승인 요청
        if ("PREPARING".equals(status)) {

            // 결제 완료된 토스 가상계좌 주문은 승인 시 환불에 사용할 계좌를 미리 저장
            paymentService.saveRefundAccountForCancellation(orderId, refundAccount);

            HashMap<String, Object> cancelMap = new HashMap<>();
            cancelMap.put("orderId", orderId);
            cancelMap.put("cancelReason", reason);
            cancelMap.put("cancelStatus", "REQUESTED");
            cancelMap.put("cancelAmount", toInt(order.get("finalAmount")));

            orderMapper.insertOrderCancel(cancelMap);

            // 주문 상태를 취소 요청 상태로 변경
            orderMapper.updateOrderStatus(orderId, memberId, "CANCEL_REQUESTED");

            res.put("result", "success");
            res.put("message", "관리자에게 주문 취소 요청을 전달했습니다.");

            return res;
        }

        // 결제대기 및 결제완료: 즉시 취소
        if (!"PAYMENT_PENDING".equals(status)
                && !"PAID".equals(status)
                && !"CANCEL_APPROVED".equals(status)) {
            res.put("result", "fail");
            res.put("message", "현재 주문 상태에서는 취소할 수 없습니다.");
            return res;
        }

        restoreStockByOrder(orderId);

        // 취소 전 결제 상태를 기준으로 실제 환불 대상인지 기억
        Payment paymentBeforeCancellation = paymentMapper.selectPaymentByOrderIdForUpdate(orderId);
        boolean refundRequired = paymentBeforeCancellation != null
                && ("DONE".equals(paymentBeforeCancellation.getPaymentStatus())
                        || "PAID".equals(paymentBeforeCancellation.getPaymentStatus()));

        // PG 결제 취소
        Payment cancelledPayment = paymentService.cancelPaymentByOrderId(orderId, reason, refundAccount);

        // 결제 완료 상태였던 결제가 PG에서 취소된 경우 환불 이력을 별도로 기록
        if (refundRequired) {
            if (cancelledPayment == null || !"CANCELLED".equals(cancelledPayment.getPaymentStatus())) {
                throw new IllegalStateException("결제 취소가 완료되지 않아 환불 정보를 기록할 수 없습니다.");
            }

            HashMap<String, Object> refundMap = new HashMap<>();
            refundMap.put("returnId", null);
            refundMap.put("orderId", orderId);
            refundMap.put("memberId", memberId);
            refundMap.put("refundAmount", toInt(order.get("finalAmount")));
            refundMap.put("refundMethod", cancelledPayment.getPaymentMethod());
            refundMap.put("refundStatus", "COMPLETED");
            refundMap.put("refundReason", reason.length() > 100 ? reason.substring(0, 100) : reason);
            refundMap.put("adminId", refundAccount == null ? null : refundAccount.get("adminId"));
            refundMap.put("refundContent", "주문 취소 결제 환불");
            if (orderMapper.insertRefund(refundMap) == 0) {
                throw new IllegalStateException("환불 정보 등록에 실패했습니다.");
            }
        }

        // 결제 완료 주문인 경우 멤버십 누적 금액 차감
        if ("PAID".equals(status) || "CANCEL_APPROVED".equals(status)) {

            long finalAmount = toInt(order.get("finalAmount"));
            long shippingFee = toInt(order.get("shippingFee"));

            // 배송비 제외한 멤버십 차감 금액
            long membershipAmount = Math.max(0L, finalAmount - shippingFee);

            if (membershipAmount > 0) {
                memberService.updateMembershipPurchaseAmount(
                        memberId,
                        BigDecimal.valueOf(membershipAmount).negate());
            }
        }

        orderMapper.updateOrderStatus(orderId, memberId, "CANCELED");

        // 취소 이력 생성
        if (!"CANCEL_APPROVED".equals(status)) {

            HashMap<String, Object> cancelMap = new HashMap<>();
            cancelMap.put("orderId", orderId);
            cancelMap.put("cancelReason", reason);
            cancelMap.put("cancelStatus", "CANCELED");
            cancelMap.put("cancelAmount", toInt(order.get("finalAmount")));

            orderMapper.insertOrderCancel(cancelMap);
        }

        // 사용했던 쿠폰 복구
        HashMap<String, Object> usedCoupon = orderMapper.selectOrderCouponByOrderId(orderId);

        if (usedCoupon != null && usedCoupon.get("memberCouponId") != null) {
            orderMapper.restoreMemberCoupon(toLong(usedCoupon.get("memberCouponId")));
        }

        // 사용했던 포인트 복구
        int usedPt = toInt(order.get("usedPoint"));

        if (usedPt > 0) {
            pointService.addPointHistory(
                    memberId,
                    orderId,
                    "CANCEL",
                    usedPt,
                    "주문 취소 포인트 복구 (" + order.get("orderNumber") + ")");
        }

        // 적립 포인트 회수
        pointService.cancelOrderEarnedPoint(memberId, orderId);

        notificationService.sendNotification(
                memberId,
                "RETURN",
                "주문 취소가 완료되었습니다.",
                "주문번호 [" + order.get("orderNumber") + "] 취소가 정상 처리되었습니다.",
                orderId);

        res.put("result", "success");
        res.put("message", "주문 취소가 완료되었습니다.");

        return res;
    }

    // ==================== 관리자 주문 취소 승인 / 거절 ====================
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> processOrderCancel(HashMap<String, Object> map) {

        HashMap<String, Object> res = new HashMap<>();

        Long cancelId = toLong(map.get("cancelId"));
        Long adminId = toLong(map.get("adminId"));

        String action = String.valueOf(map.get("action"));
        String adminMemo = map.get("adminMemo") == null
                ? ""
                : String.valueOf(map.get("adminMemo"));

        if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
            res.put("result", "fail");
            res.put("message", "잘못된 처리 요청입니다.");
            return res;
        }

        // 취소 요청 정보 조회
        HashMap<String, Object> cancelInfo = orderMapper.selectOrderCancelOne(cancelId);

        if (cancelInfo == null
                || !"REQUESTED".equals(cancelInfo.get("cancelStatus"))) {

            res.put("result", "fail");
            res.put("message", "이미 처리되었거나 존재하지 않는 취소 요청입니다.");
            return res;
        }

        Long orderId = toLong(cancelInfo.get("orderId"));
        Long memberId = toLong(cancelInfo.get("memberId"));

        // 주문 정보 확인
        HashMap<String, Object> order = orderMapper.selectOrderOne(orderId, memberId);

        if (order == null
                || !"CANCEL_REQUESTED".equals(order.get("orderStatus"))) {

            res.put("result", "fail");
            res.put("message", "취소 요청 상태의 주문이 아닙니다.");
            return res;
        }

        // 관리자 처리 정보
        map.put("adminId", adminId);
        map.put("adminMemo", adminMemo);

        // ==================== 취소 승인 ====================
        if ("APPROVE".equals(action)) {

            // 주문 상태를 취소 승인 상태로 변경
            orderMapper.updateOrderStatus(orderId, memberId, "CANCEL_APPROVED");

            // 기존 주문 취소 메서드 호출
            HashMap<String, Object> cancelResult = cancelOrder(
                    memberId,
                    orderId,
                    String.valueOf(cancelInfo.get("cancelReason")),
                    cancellationRefundAccount(map, adminId));

            // 기존 취소 처리 실패 시 롤백
            if (!"success".equals(cancelResult.get("result"))) {
                throw new RuntimeException(
                        String.valueOf(cancelResult.get("message")));
            }

            // 기존 취소 요청 기록 업데이트
            map.put("cancelStatus", "CANCELED");
            orderMapper.updateOrderCancelStatus(map);

            res.put("result", "success");
            res.put("message", "주문 취소를 승인했습니다.");

        } else {

            // ==================== 취소 거절 ====================

            // 주문 상태 복구
            orderMapper.updateOrderStatus(orderId, memberId, "PREPARING");

            // 취소 요청 기록 거절 처리
            map.put("cancelStatus", "REJECTED");
            orderMapper.updateOrderCancelStatus(map);

            // 고객 알림
            notificationService.sendNotification(
                    memberId,
                    "RETURN",
                    "주문 취소가 거절되었습니다.",
                    "주문번호 [" + order.get("orderNumber")
                            + "] 취소 요청이 거절되었습니다.",
                    orderId);

            res.put("result", "success");
            res.put("message", "주문 취소 요청을 거절했습니다.");
        }

        return res;
    }

    private Map<String, Object> cancellationRefundAccount(Map<String, Object> request, Long adminId) {
        HashMap<String, Object> refundAccount = new HashMap<>();
        refundAccount.put("bank", request.get("refundBankCode"));
        refundAccount.put("accountNumber", request.get("refundAccountNumber"));
        refundAccount.put("holderName", request.get("refundHolderName"));
        refundAccount.put("adminId", adminId);
        return refundAccount;
    }

    // ==================== 5. 사용자 전용 취소/환불 통합 내역 조회 ====================
    public HashMap<String, Object> getCancelRefundList(Long memberId) {
        HashMap<String, Object> res = new HashMap<>();
        res.put("result", "success");
        res.put("list", orderMapper.selectCancelRefundList(memberId));
        return res;
    }

    // ==================== 5-1. 취소/환불 단건 상세 내역 조회 ====================
    public HashMap<String, Object> getCancelRefundDetail(Long memberId, String claimType, Long claimId, Long orderId) {
        HashMap<String, Object> detail = getOrderDetail(memberId, orderId);
        if (!"success".equals(detail.get("result")))
            return detail;
        detail.put("claimType", claimType);
        if ("RETURN".equals(claimType)) {
            detail.put("returnInfo", orderMapper.selectReturnRefundDetail(claimId, memberId));
        } else {
            detail.put("cancelInfo", orderMapper.selectOrderCancel(orderId));
        }
        return detail;
    }

    /**
     * 관리자 반품 완료 처리
     * - 주문 정보 확인, 재고 복구, 주문 상태 변경, PG 환불, 멤버십 누적 구매 금액 차감, 쿠폰 및 포인트 복구, 반품 완료 알림
     */
    @Transactional(rollbackFor = Exception.class)
    public HashMap<String, Object> completeAdminReturn(HashMap<String, Object> map) {

        HashMap<String, Object> result = new HashMap<>();

        Long orderId = toLong(map.get("orderId"));
        Long productId = toLong(map.get("productId"));
        int restoreQty = toInt(map.get("returnQuantity"));
        Long memberId = toLong(map.get("memberId"));
        long refundAmount = toInt(map.get("refundAmount"));

        // 1. 주문 정보 확인
        HashMap<String, Object> orderInfo = orderMapper.selectOrderForUpdate(orderId, memberId);

        if (orderInfo == null) {
            throw new IllegalStateException("유효하지 않은 주문입니다.");
        }
        if (!"DELIVERED".equals(orderInfo.get("orderStatus"))) {
            throw new IllegalStateException("배송 완료 상태의 주문만 반품 완료 처리할 수 있습니다.");
        }

        // 2. PG 결제 취소 및 결제 정보 가져오기
        Map<String, Object> refundAccount = new HashMap<>();
        refundAccount.put("bank", map.get("refundBankCode"));
        refundAccount.put("accountNumber", map.get("refundAccountNumber"));
        refundAccount.put("holderName", map.get("refundHolderName"));
        Payment payment = paymentService.cancelPaymentByOrderId(
                orderId, "반품 완료 환불", refundAccount);

        if (payment == null) {
            throw new IllegalStateException("결제 정보를 찾을 수 없습니다.");
        }

        map.put("refundMethod", payment.getPaymentMethod());
        map.put("refundStatus", "COMPLETED");
        map.put("refundContent", "반품 완료 및 환불 처리");

        // 3. 반품 정보 등록
        int returnResult = orderMapper.insertReturn(map);

        if (returnResult == 0) {
            throw new IllegalStateException("반품 정보 등록에 실패했습니다.");
        }

        // 4. 환불 정보 등록
        int refundResult = orderMapper.insertRefund(map);

        if (refundResult == 0) {
            throw new IllegalStateException("환불 정보 등록에 실패했습니다.");
        }

        // 5. 재고 복구
        if (productId != null && restoreQty > 0) {
            orderMapper.increaseProductStock(productId, restoreQty);
        } else {
            restoreStockByOrder(orderId);
        }

        // 6. 주문 상태 변경
        HashMap<String, Object> statusMap = new HashMap<>();
        statusMap.put("orderId", orderId);
        statusMap.put("orderStatus", "RETURNED");

        orderMapper.updateAdminOrderStatus(statusMap);

        // 7. 멤버십 누적 구매 금액 차감
        long shippingFee = toInt(orderInfo.get("shippingFee"));
        long membershipRefundAmount = Math.max(0L, refundAmount - shippingFee);

        if (membershipRefundAmount > 0) {
            memberService.updateMembershipPurchaseAmount(
                    memberId,
                    BigDecimal.valueOf(membershipRefundAmount).negate());
        }

        // 8. 사용 쿠폰 복구
        HashMap<String, Object> usedCoupon = orderMapper.selectOrderCouponByOrderId(orderId);

        if (usedCoupon != null && usedCoupon.get("memberCouponId") != null) {
            orderMapper.restoreMemberCoupon(toLong(usedCoupon.get("memberCouponId")));
        }

        // 9. 사용 포인트 복구
        int usedPoint = toInt(orderInfo.get("usedPoint"));

        if (usedPoint > 0) {
            pointService.addPointHistory(
                    memberId, orderId, "CANCEL", usedPoint,
                    "주문 반품 포인트 복구 (" + orderInfo.get("orderNumber") + ")");
        }

        // 10. 적립 포인트 회수
        pointService.cancelOrderEarnedPoint(memberId, orderId);

        // 11. 반품 완료 알림
        notificationService.sendNotification(
                memberId,
                "RETURN",
                "반품 및 환불이 완료되었습니다.",
                "신청하신 상품의 반품 및 환불 처리가 완료되었습니다.",
                orderId);

        result.put("result", "success");
        result.put("message", "반품 및 환불 처리가 완료되었습니다.");

        return result;
    }

    // [내부 공통] 주문 상품 및 패키지 스냅샷 로딩
    private List<HashMap<String, Object>> loadOrderItemsWithSnapshots(Long orderId) {
        List<HashMap<String, Object>> items = orderMapper.selectOrderItems(orderId);

        for (HashMap<String, Object> item : items) {
            Long orderItemId = toLong(item.get("orderItemId"));

            if ("PACKAGE".equals(item.get("itemType"))) {
                item.put("packageItems", orderMapper.selectOrderPackageItems(orderItemId));
                item.put("packageExtras", orderMapper.selectOrderPackageExtras(orderItemId));
                item.put("productExtras", List.of());

            } else {
                item.put("productExtras", orderMapper.selectOrderProductExtras(orderItemId));
                item.put("packageItems", List.of());
                item.put("packageExtras", List.of());
            }
        }

        return items;
    }

    // [내부 공통] 주문 취소 시 단품 및 패키지 구성품 재고 복구
    private void restoreStockByOrder(Long orderId) {
        for (HashMap<String, Object> item : orderMapper.selectOrderItems(orderId)) {
            int qty = toInt(item.get("quantity"));
            if ("PRODUCT".equals(item.get("itemType"))) {
                Long productId = toLong(item.get("productId"));
                if (productId != null)
                    orderMapper.increaseProductStock(productId, qty);
            } else {
                Long orderItemId = toLong(item.get("orderItemId"));
                for (HashMap<String, Object> pi : orderMapper.selectOrderPackageItems(orderItemId)) {
                    Long subProdId = toLong(pi.get("productId"));
                    int setQty = toInt(pi.get("quantity"));
                    if (subProdId != null)
                        orderMapper.increaseProductStock(subProdId, setQty * qty);
                }
            }
        }
    }

    private String makeOrderNumber() {
        return "ORD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    // 패키지 바로구매 등에서 BigDecimal 소수점 문자열("37000.00")이 넘어올 때 NumberFormatException 방지를
    // 위해 BigDecimal 경유 변환
    private int toInt(Object val) {
        if (val == null)
            return 0;
        if (val instanceof Number)
            return ((Number) val).intValue();
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? 0 : new BigDecimal(s).intValue();
    }

    private Long toLong(Object val) {
        if (val == null)
            return null;
        if (val instanceof Number)
            return ((Number) val).longValue();
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? null : new BigDecimal(s).longValue();
    }

    private String toStr(Object val) {
        return val == null ? "" : String.valueOf(val).trim();
    }

    private List<Long> parseLongList(Object obj) {
        List<Long> list = new ArrayList<>();
        if (obj instanceof List<?> raw) {
            for (Object o : raw) {
                Long id = toLong(o);
                if (id != null)
                    list.add(id);
            }
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toMap(Object obj) {
        return obj instanceof Map<?, ?> ? (Map<String, Object>) obj : Map.of();
    }

    // ==================== 바로 구매 주문서 초기 데이터 조회 ====================
    public HashMap<String, Object> getDirectCheckoutData(
            Long memberId, Map<String, Object> directPurchase) {

        HashMap<String, Object> res = new HashMap<>();

        String itemType = String.valueOf(directPurchase.get("itemType"));

        // 구매 유형 확인
        if (!"PRODUCT".equals(itemType) && !"PACKAGE".equals(itemType)) {
            res.put("result", "fail");
            res.put("message", "올바르지 않은 구매 정보입니다.");
            return res;
        }

        // 구매 수량 확인
        int quantity;

        try {
            quantity = Integer.parseInt(
                    String.valueOf(directPurchase.get("quantity")));
        } catch (Exception e) {
            res.put("result", "fail");
            res.put("message", "올바르지 않은 구매 수량입니다.");
            return res;
        }

        if (quantity < 1) {
            res.put("result", "fail");
            res.put("message", "구매 수량은 1개 이상이어야 합니다.");
            return res;
        }

        // ==================== 단품 바로 구매 ====================
        if ("PRODUCT".equals(itemType)) {

            Long productId = Long.valueOf(
                    String.valueOf(directPurchase.get("productId")));

            HashMap<String, Object> item = orderMapper.selectDirectProduct(productId);

            if (item == null) {
                res.put("result", "fail");
                res.put("message", "상품 정보를 찾을 수 없습니다.");
                return res;
            }

            // 판매 상태 확인
            if (!"SELLING".equals(item.get("itemStatus"))) {
                res.put("result", "fail");
                res.put("message", "현재 구매할 수 없는 상품입니다.");
                return res;
            }

            // 재고 확인
            int stockQuantity = Integer.parseInt(
                    String.valueOf(item.get("stockQuantity")));

            if (stockQuantity < quantity) {
                res.put("result", "fail");
                res.put("message", "상품 재고가 부족합니다.");
                return res;
            }

            // 선택한 단품 추가 옵션 ID 목록 파싱
            List<Long> selectedOptionIds = new ArrayList<>();

            String optionJson = String.valueOf(
                    directPurchase.get("productExtraOptionIdList"));

            if (!"null".equals(optionJson) && !optionJson.isBlank()) {
                try {
                    selectedOptionIds = new Gson().fromJson(
                            optionJson,
                            new com.google.gson.reflect.TypeToken<List<Long>>() {
                            }.getType());

                    if (selectedOptionIds == null) {
                        selectedOptionIds = new ArrayList<>();
                    }

                } catch (Exception e) {
                    res.put("result", "fail");
                    res.put("message", "추가 옵션 정보가 올바르지 않습니다.");
                    return res;
                }
            }

            // 중복 옵션 ID 검증
            if (new HashSet<>(selectedOptionIds).size() != selectedOptionIds.size()) {
                res.put("result", "fail");
                res.put("message", "중복된 추가 옵션이 포함되어 있습니다.");
                return res;
            }

            // 단품 추가 옵션 조회 및 검증
            List<HashMap<String, Object>> productExtras = new ArrayList<>();

            BigDecimal extraPricePerOne = BigDecimal.ZERO;

            for (Long optionId : selectedOptionIds) {

                if (optionId == null) {
                    res.put("result", "fail");
                    res.put("message", "추가 옵션 정보가 올바르지 않습니다.");
                    return res;
                }

                HashMap<String, Object> extra = orderMapper.selectDirectProductExtra(
                        productId, optionId);

                if (extra == null) {
                    res.put("result", "fail");
                    res.put("message", "선택한 추가 옵션을 확인할 수 없습니다.");
                    return res;
                }

                extra.put("optionValue", "");

                BigDecimal additionalPrice = new BigDecimal(
                        String.valueOf(extra.get("additionalPrice")));

                extraPricePerOne = extraPricePerOne.add(additionalPrice);

                productExtras.add(extra);
            }

            // 필수 추가 옵션 그룹별 선택 여부 검증
            List<HashMap<String, Object>> requiredGroups = orderMapper.selectRequiredProductExtraGroups(productId);

            Set<Long> selectedGroupIds = new HashSet<>();

            for (HashMap<String, Object> extra : productExtras) {
                selectedGroupIds.add(
                        Long.valueOf(String.valueOf(extra.get("productExtraId"))));
            }

            for (HashMap<String, Object> group : requiredGroups) {

                Long productExtraId = Long.valueOf(
                        String.valueOf(group.get("productExtraId")));

                if (!selectedGroupIds.contains(productExtraId)) {
                    res.put("result", "fail");
                    res.put("message",
                            "[" + group.get("extraName") + "] 옵션을 선택해 주세요.");
                    return res;
                }
            }

            // 주문서에서 사용하는 데이터 형태에 맞춤
            item.put("cartItemId", -1L);
            item.put("quantity", quantity);
            item.put("productExtras", productExtras);
            item.put("packageItems", new ArrayList<>());
            item.put("packageExtras", new ArrayList<>());

            // 상품 기본 금액
            BigDecimal basePrice = new BigDecimal(
                    String.valueOf(item.get("basePrice")));

            // 옵션 포함 단가 및 주문 금액
            BigDecimal unitPrice = basePrice.add(extraPricePerOne);

            BigDecimal lineAmount = unitPrice.multiply(
                    BigDecimal.valueOf(quantity));

            item.put("unitPrice", unitPrice);
            item.put("lineAmount", lineAmount);

            List<HashMap<String, Object>> items = new ArrayList<>();
            items.add(item);

            // 금액 계산
            BigDecimal totalProductAmount = basePrice.multiply(
                    BigDecimal.valueOf(quantity));

            BigDecimal totalAdditionalAmount = extraPricePerOne.multiply(
                    BigDecimal.valueOf(quantity));

            BigDecimal shippingFee = lineAmount.compareTo(
                    BigDecimal.valueOf(FREE_SHIPPING_MIN)) >= 0
                            ? BigDecimal.ZERO
                            : BigDecimal.valueOf(BASIC_SHIPPING_FEE);

            BigDecimal finalAmount = lineAmount.add(shippingFee);

            // 주문서 데이터 반환
            res.put("result", "success");
            res.put("items", items);
            res.put("defaultAddress",
                    addressMapper.selectDefaultAddress(memberId));
            res.put("addressList",
                    addressMapper.selectAddressList(memberId));
            res.put("totalProductAmount", totalProductAmount);
            res.put("totalAdditionalAmount", totalAdditionalAmount);
            res.put("shippingFee", shippingFee);
            res.put("finalAmount", finalAmount);

            res.put("availableCoupons", orderMapper.selectAvailableMemberCoupons(memberId));

            Integer pointBal = pointService.getPointBalance(memberId);
            res.put("availablePoint", pointBal != null ? pointBal : 0);

            return res;
        }

        // ==================== 패키지 바로 구매 조회 ====================
        if ("PACKAGE".equals(itemType)) {

            Long packageId = Long.valueOf(
                    String.valueOf(directPurchase.get("packageId")));

            // 패키지 기본 정보 조회
            HashMap<String, Object> item = orderMapper.selectDirectPackage(packageId);

            if (item == null) {
                res.put("result", "fail");
                res.put("message", "패키지 정보를 찾을 수 없습니다.");
                return res;
            }

            // 패키지 판매 상태 확인
            if (!"SELLING".equals(item.get("itemStatus"))) {
                res.put("result", "fail");
                res.put("message", "현재 구매할 수 없는 패키지입니다.");
                return res;
            }

            BigDecimal basePrice = new BigDecimal(
                    String.valueOf(item.get("basePrice")));

            BigDecimal totalAdditionalAmount = BigDecimal.ZERO;

            List<HashMap<String, Object>> packageItems = new ArrayList<>();
            List<HashMap<String, Object>> packageExtras = new ArrayList<>();

            // 선택한 구성 상품 목록
            Object packageItemsObj = directPurchase.get("packageItems");

            if (!(packageItemsObj instanceof List<?>)) {
                res.put("result", "fail");
                res.put("message", "패키지 구성 상품 정보가 올바르지 않습니다.");
                return res;
            }

            List<?> selectedItems = (List<?>) packageItemsObj;

            for (Object obj : selectedItems) {

                if (!(obj instanceof Map<?, ?>)) {
                    res.put("result", "fail");
                    res.put("message", "구성 상품 정보가 올바르지 않습니다.");
                    return res;
                }

                Map<?, ?> selectedItem = (Map<?, ?>) obj;

                Long packageItemId = Long.valueOf(
                        String.valueOf(selectedItem.get("packageItemId")));

                Long selectedProductId = Long.valueOf(
                        String.valueOf(selectedItem.get("selectedProductId")));

                HashMap<String, Object> packageItem = orderMapper.selectDirectPackageItem(
                        packageId, packageItemId, selectedProductId);

                if (packageItem == null) {
                    res.put("result", "fail");
                    res.put("message", "선택한 구성 상품을 확인할 수 없습니다.");
                    return res;
                }

                // 구성 상품 판매 상태 확인
                if (!"SELLING".equals(packageItem.get("selectedProductStatus"))) {
                    res.put("result", "fail");
                    res.put("message", "구성 상품 중 구매할 수 없는 상품이 있습니다.");
                    return res;
                }

                int itemQuantity = Integer.parseInt(
                        String.valueOf(packageItem.get("itemQuantity")));

                int stockQuantity = Integer.parseInt(
                        String.valueOf(packageItem.get("selectedProductStock")));

                // 패키지 구매 수량까지 고려한 재고 확인
                if (stockQuantity < itemQuantity * quantity) {
                    res.put("result", "fail");
                    res.put("message", "구성 상품의 재고가 부족합니다.");
                    return res;
                }

                packageItem.put("cartPackageItemId", packageItemId);

                BigDecimal additionalPrice = new BigDecimal(
                        String.valueOf(packageItem.get("additionalPrice")));

                totalAdditionalAmount = totalAdditionalAmount.add(
                        additionalPrice.multiply(BigDecimal.valueOf(itemQuantity))
                                .multiply(BigDecimal.valueOf(quantity)));

                packageItems.add(packageItem);
            }

            // 선택한 추가 옵션 목록
            Object packageExtrasObj = directPurchase.get("packageExtras");

            if (!(packageExtrasObj instanceof List<?>)) {
                res.put("result", "fail");
                res.put("message", "패키지 추가 옵션 정보가 올바르지 않습니다.");
                return res;
            }

            List<?> selectedExtras = (List<?>) packageExtrasObj;

            // 패키지 필수 추가 옵션 그룹 개수 확인
            int requiredExtraCount = orderMapper.selectRequiredPackageExtraCount(packageId);

            if (selectedExtras.size() < requiredExtraCount) {
                res.put("result", "fail");
                res.put("message", "필수 추가 옵션을 모두 선택해 주세요.");
                return res;
            }

            for (Object obj : selectedExtras) {

                if (!(obj instanceof Map<?, ?>)) {
                    res.put("result", "fail");
                    res.put("message", "추가 옵션 정보가 올바르지 않습니다.");
                    return res;
                }

                Map<?, ?> selectedExtra = (Map<?, ?>) obj;

                Long packageExtraOptionId = Long.valueOf(
                        String.valueOf(selectedExtra.get("packageExtraOptionId")));

                HashMap<String, Object> packageExtra = orderMapper.selectDirectPackageExtra(
                        packageId, packageExtraOptionId);

                if (packageExtra == null) {
                    res.put("result", "fail");
                    res.put("message", "선택한 추가 옵션을 확인할 수 없습니다.");
                    return res;
                }

                packageExtra.put("cartPackageExtraId", packageExtraOptionId);
                packageExtra.put("optionValue", "");

                BigDecimal additionalPrice = new BigDecimal(
                        String.valueOf(packageExtra.get("additionalPrice")));

                totalAdditionalAmount = totalAdditionalAmount.add(
                        additionalPrice.multiply(BigDecimal.valueOf(quantity)));

                packageExtras.add(packageExtra);
            }

            // 주문서 데이터 구성
            item.put("cartItemId", -1L);
            item.put("quantity", quantity);
            item.put("packageItems", packageItems);
            item.put("packageExtras", packageExtras);

            BigDecimal unitPrice = basePrice.add(
                    totalAdditionalAmount.divide(
                            BigDecimal.valueOf(quantity),
                            2,
                            RoundingMode.HALF_UP));

            BigDecimal lineAmount = basePrice
                    .multiply(BigDecimal.valueOf(quantity))
                    .add(totalAdditionalAmount);

            item.put("unitPrice", unitPrice);
            item.put("lineAmount", lineAmount);

            List<HashMap<String, Object>> items = new ArrayList<>();
            items.add(item);

            // 배송비 계산
            BigDecimal shippingFee = lineAmount.compareTo(
                    BigDecimal.valueOf(FREE_SHIPPING_MIN)) >= 0
                            ? BigDecimal.ZERO
                            : BigDecimal.valueOf(BASIC_SHIPPING_FEE);

            BigDecimal finalAmount = lineAmount.add(shippingFee);

            // 주문서 데이터 반환
            res.put("result", "success");
            res.put("items", items);
            res.put("defaultAddress",
                    addressMapper.selectDefaultAddress(memberId));
            res.put("addressList",
                    addressMapper.selectAddressList(memberId));
            res.put("totalProductAmount",
                    basePrice.multiply(BigDecimal.valueOf(quantity)));
            res.put("totalAdditionalAmount", totalAdditionalAmount);
            res.put("shippingFee", shippingFee);
            res.put("finalAmount", finalAmount);

            res.put("availableCoupons", orderMapper.selectAvailableMemberCoupons(memberId));

            Integer pointBal = pointService.getPointBalance(memberId);
            res.put("availablePoint", pointBal != null ? pointBal : 0);

            return res;
        }

        res.put("result", "fail");
        res.put("message", "올바르지 않은 구매 정보입니다.");
        return res;
    }

    // 주문 상품 리뷰 작성 여부 변경
     public void toggleOrderItemReviewed(Long orderItemId) {
        orderMapper.toggleOrderItemReviewed(orderItemId);
    }
    
    // ==================== 관리자 전체 주문 목록 조회 ====================
    public HashMap<String, Object> getAdminOrderList(HashMap<String, Object> map) {
        HashMap<String, Object> res = new HashMap<>();

        try {
            // 페이징 값 숫자 타입으로 변환
            map.put("limit", Integer.parseInt(map.get("limit").toString()));
            map.put("offset", Integer.parseInt(map.get("offset").toString()));

            List<Order> orders = orderMapper.selectAdminOrderList(map);
            int totalCount = orderMapper.selectAdminOrderCount(map);

            res.put("result", "success");
            res.put("list", orders);
            res.put("totalCount", totalCount);

        } catch (Exception e) {
            e.printStackTrace();
            res.put("result", "fail");
            res.put("message", "주문 목록 조회 중 오류가 발생했습니다.");
        }

        return res;
    }

    // 관리자 주문 상태 변경 및 주문 상태 알림 발송
    @Transactional(rollbackFor = Exception.class)
    public void updateAdminOrderStatus(Long orderId, String orderStatus) {

        try {

            // 1. 변경 전 주문 정보 조회
            HashMap<String, Object> map = new HashMap<>();
            map.put("orderId", orderId);

            Order order = orderMapper.selectOrderNotificationInfo(map);

            if (order == null) {
                throw new RuntimeException("존재하지 않는 주문입니다.");
            }

            // 2. 기존 주문 상태 확인
            String beforeStatus = order.getOrderStatus();

            // 기존 상태와 변경할 상태가 같으면 종료
            if (orderStatus != null && orderStatus.equals(beforeStatus)) {
                return;
            }

            // 3. 상품 준비 상태 변경 시 결제 완료 주문만 허용
            if ("PREPARING".equals(orderStatus)
                    && !"PAID".equals(beforeStatus)) {
                throw new RuntimeException("결제 완료 상태의 주문만 상품 준비할 수 있습니다.");
            }

            // 4. 주문 상태 변경
            HashMap<String, Object> updateMap = new HashMap<>();
            updateMap.put("orderId", orderId);
            updateMap.put("orderStatus", orderStatus);

            int result = orderMapper.updateAdminOrderStatus(updateMap);

            if (result == 0) {
                throw new RuntimeException("주문 상태 변경에 실패했습니다.");
            }

            // 5. 주문 정보
            Long memberId = order.getMemberId();
            String orderNumber = order.getOrderNumber();

            // 6. 주문 상태별 알림 발송
            if ("PREPARING".equals(orderStatus)) {

                notificationService.sendNotification(
                        memberId, "ORDER", "상품 준비 중",
                        "주문번호 [" + orderNumber + "] 상품을 준비하고 있습니다.",
                        orderId);

            } else if ("SHIPPING".equals(orderStatus)) {

                notificationService.sendNotification(
                        memberId, "ORDER", "배송 시작",
                        "주문번호 [" + orderNumber + "] 상품이 배송을 시작했습니다.",
                        orderId);

            } else if ("DELIVERED".equals(orderStatus)) {

                notificationService.sendNotification(
                        memberId, "ORDER", "배송 완료",
                        "주문번호 [" + orderNumber + "] 상품의 배송이 완료되었습니다.",
                        orderId);
            }

        } catch (Exception e) {
            throw new RuntimeException("주문 상태 변경 중 오류가 발생했습니다.", e);
        }
    }

    // 관리자 주문 상태 일괄 변경
    @Transactional(rollbackFor = Exception.class)
    public void updateAdminOrderStatusList(List<Long> orderIds, String orderStatus) {

        for (Long orderId : orderIds) {
            updateAdminOrderStatus(orderId, orderStatus);
        }

    }

    // 관리자 주문 통계 조회
    public OrderStats getAdminOrderStats() {
        return orderMapper.selectAdminOrderStats();
    }

    // 관리자 주문 상세 조회
    public HashMap<String, Object> getAdminOrderDetail(Long orderId) {

        HashMap<String, Object> result = new HashMap<>();

        HashMap<String, Object> order = orderMapper.selectAdminOrderOne(orderId);

        if (order == null) {
            result.put("result", "fail");
            result.put("message", "존재하지 않는 주문입니다.");
            return result;
        }

        // 주문 상품 및 패키지 구성품
        result.put("orderItemList", loadOrderItemsWithSnapshots(orderId));

        // 결제 정보
        result.put("payment", orderMapper.selectOrderPayment(orderId));

        // 배송 정보
        HashMap<String, Object> shipment = orderMapper.selectAdminShipment(orderId);

        result.put("shipment", shipment);

        // 배송 이력
        if (shipment != null) {
            result.put("shipmentHistoryList",
                    orderMapper.selectAdminShipmentHistory(
                            (Long) shipment.get("shipmentId")));
        } else {
            result.put("shipmentHistoryList", List.of());
        }

        // 반품 및 환불 정보
        result.put("returnList", orderMapper.selectAdminReturnList(orderId));
        result.put("refundList", orderMapper.selectAdminRefundList(orderId));

        result.put("result", "success");
        result.put("order", order);

        return result;
    }
}
