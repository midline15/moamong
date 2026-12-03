<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ko">
<head>
	<meta charset="UTF-8">
	<meta name="viewport" content="width=device-width, initial-scale=1">
	<title>가상계좌 발급 실패</title>
	<style>
		body { margin: 0; font-family: sans-serif; color: #29251f; background: #faf8f4; }
		main { max-width: 520px; margin: 12vh auto; padding: 32px; background: #fff; border-radius: 14px; text-align: center; }
		h1 { font-size: 22px; }
		p { line-height: 1.7; color: #625c54; }
		a { display: inline-block; margin-top: 12px; padding: 12px 20px; border-radius: 8px; color: #fff; background: #29251f; text-decoration: none; }
	</style>
</head>
<body>
	<main>
		<h1>가상계좌 발급을 완료하지 못했습니다.</h1>
		<p>주문 상태와 결제 내역을 확인해 주세요. 결제대기 주문이 남아 있으면 주문 내역에서 취소할 수 있습니다.</p>
		<a href="/order/list.do">주문 내역 확인</a>
	</main>
</body>
</html>
