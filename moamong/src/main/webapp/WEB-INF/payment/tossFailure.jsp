<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ko">
<head>
	<link rel="stylesheet" href="<%=ctx%>/css/payment/tossFailure.css">
	<meta charset="UTF-8">
	<meta name="viewport" content="width=device-width, initial-scale=1">
	<title>가상계좌 발급 실패</title>
	
</head>
<body>
	<main>
		<h1>가상계좌 발급을 완료하지 못했습니다.</h1>
		<p>주문 상태와 결제 내역을 확인해 주세요. 결제대기 주문이 남아 있으면 주문 내역에서 취소할 수 있습니다.</p>
		<a href="/order/list.do">주문 내역 확인</a>
	</main>
</body>
</html>
