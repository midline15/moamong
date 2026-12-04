<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
	<!DOCTYPE html>
	<html lang="ko">

	<head>
		<meta charset="UTF-8">
		<meta name="viewport" content="width=device-width, initial-scale=1.0">
		<title>404 - 페이지를 찾을 수 없습니다 | MOAMONG</title>

		<link rel="stylesheet" href="${pageContext.request.contextPath}/css/error/error.css">
	</head>

	<body>

		<main class="error-container">

			<div class="error-logo">
				<img src="${pageContext.request.contextPath}/resources/upload/common/moamongEn.png" alt="로고 이미지">
			</div>

			<div class="error-content">

				<div class="error-image">
					<img src="${pageContext.request.contextPath}/resources/upload/error/404.png" alt="페이지를 찾을 수 없음을 안내하는 이미지">
				</div>


				<div class="error-actions">
					<a href="${pageContext.request.contextPath}/" class="home-button">
						홈으로 돌아가기
					</a>
				</div>

			</div>

			<footer class="error-footer">
				© MOAMONG. All Rights Reserved.
			</footer>

		</main>

	</body>

	</html>