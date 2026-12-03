# 토스페이먼츠 V2 가상계좌 설정 및 검증

## 설정

서버 환경에 다음 변수를 설정하고 애플리케이션을 재시작합니다. 개발에는 토스페이먼츠 테스트 키만 사용하세요.

```text
TOSS_PAYMENTS_CLIENT_KEY=test_ck_...
TOSS_PAYMENTS_SECRET_KEY=test_sk_...
TOSS_PAYMENTS_WEBHOOK_SECRET=<토스페이먼츠 웹훅 보안 키>
```

`CLIENT_KEY`는 결제 화면에서 사용하고, `SECRET_KEY`와 웹훅 보안 키는 서버에서만 사용합니다. 웹훅 보안 키는 결제 API 시크릿 키와 별개이며 개발자센터의 웹훅 설정에서 확인합니다.

배포 전에 [20261204_toss_virtual_account.sql](../db/migration/20261204_toss_virtual_account.sql)을 현재 PAYMENT 테이블 스키마와 대조한 뒤 적용합니다. 이 변경은 기존 PortOne 결제 행을 `PORTONE` 공급자로 유지하고 Toss 가상계좌 정보를 추가합니다.

## ngrok 등록

winget install ngrok -s msstore
winget을 사용할 수 없다면 ngrok 공식 Windows 다운로드 페이지에서 설치하거나 실행 파일을 받으면 됩니다

ngrok 계정에 가입하고 대시보드에서 Authtoken을 복사한 뒤, 새 PowerShell 창에서 한 번 등록하세요.
ngrok config add-authtoken "복사한_토큰"

그다음 모아몽 앱은 8080 포트에서 실행해 두고, 별도의 PowerShell 창에서 터널을 엽니다.
ngrok http 8080

ngrok이 표시하는 https://....ngrok-free.dev 주소 뒤에 /payment/toss/webhook.dox를 붙여 토스 개발자센터 웹훅 URL로 등록하면 됩니다.

## 웹훅 등록

토스페이먼츠 개발자센터의 웹훅 설정에 다음 URL과 이벤트를 등록합니다.

```text
https://<서비스 도메인>/payment/toss/webhook.dox
이벤트: DEPOSIT_CALLBACK
```

로컬 검증 때는 HTTPS 터널을 실행하고, 표시된 HTTPS 주소를 사용해 같은 경로를 등록합니다. 예를 들어 `ngrok http 8080`을 실행한 뒤 `https://<ngrok 호스트>/payment/toss/webhook.dox`를 등록합니다. 앱의 포트가 8080이 아니라면 실제 포트로 바꾸세요. 터널 주소가 바뀌면 개발자센터의 URL도 갱신합니다.

수신기는 원본 요청 본문과 전송 시각으로 서명을 검증하고, 본문 `data.secret`을 승인 때 저장한 secret 해시와 비교합니다. 이어 토스 결제 조회 API에서 주문번호·금액·결제수단·현재 상태를 다시 확인한 뒤 DB 트랜잭션 안에서 주문과 결제 상태를 갱신합니다. 정상 처리된 웹훅은 HTTP 200을 반환합니다.

## 테스트 시나리오

1. 테스트 키로 체크아웃에서 가상계좌를 선택하고 발급합니다. 응답의 은행, 계좌번호, 예금주, 입금액, 만료 시각이 주문 상세에 표시되는지 확인합니다.
2. 발급된 주문을 토스페이먼츠 개발자센터의 테스트 결제 내역에서 찾아 모의 입금을 처리합니다. `DEPOSIT_CALLBACK`이 도착한 뒤 `PAYMENT.status=DONE`, 주문 상태 `PAID`, 포인트·회원 구매액·알림이 한 번만 반영되는지 확인합니다.
3. 같은 웹훅을 재전송하거나 개발자센터에서 재전송해도 포인트, 회원 구매액, 재고가 중복 변경되지 않는지 확인합니다.
4. 입금 전 주문을 취소합니다. 환불 계좌 입력 없이 취소되고, 토스 취소 응답이 성공한 경우에만 주문·결제 취소 및 쿠폰·포인트·재고 복구가 반영되는지 확인합니다.
5. 모의 입금 후 고객 주문 취소와 관리자 반품 완료를 각각 실행합니다. 토스 기관 코드, 숫자 계좌번호, 예금주를 입력해 전액 환불되고, 누락/잘못된 계좌 또는 API 오류에는 주문과 결제 DB 상태가 바뀌지 않는지 확인합니다.
6. 금액이 다른 성공 URL, 중복 confirm 요청, 만료 또는 잘못된 서명/오래된 전송 시각의 웹훅을 보내 승인이 거부되는지 확인합니다.
7. 체크아웃에서 PortOne 카드를 선택해 기존 승인·취소 경로가 동작하는지 별도로 확인합니다.

가상계좌 발급 가능 은행과 기관 코드는 토스페이먼츠 [기관 코드 문서](https://docs.tosspayments.com/codes/org-codes)를 따릅니다. 입금 완료와 웹훅 처리 흐름은 [가상계좌 연동 안내](https://docs.tosspayments.com/guides/v2/payment-window/integration-virtual-account), [웹훅 이벤트 문서](https://docs.tosspayments.com/reference/using-api/webhook-events), 취소 요청 규격은 [결제 취소 안내](https://docs.tosspayments.com/guides/v2/cancel-payment)를 참고하세요.
