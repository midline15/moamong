package com.mori.moamong.chatbot.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.mori.moamong.chatbot.mapper.ChatbotMapper;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;


@Service
public class ChatbotService {

	private final ChatbotMapper chatbotMapper;
	private final ChatClient chatClient;

	private static final String SYSTEM_PROMPT = "당신은 감성 선물 편집숍 '모아몽(MOAMONG)'의 AI 컨시어지입니다. "
			+ "상품구성: 대상별(가족·연인·친구·동료·나에게) × 목적별(생일·감사·축하·위로·마음전달) 1+3 커스텀 선물 패키지 및 메시지 카드 동봉 가능. "
			+ "배송비: 3만원 이상 무료배송(미만 3,000원). "
			+ "취소/반품: 결제완료 시 즉시 취소, 수령 후 반품(패키지는 일괄 반품) 및 사진 리뷰 가능. "
			+ "주의: 긴 서론이나 추론 없이 핵심만 다정하고 간결하게 2~3문장 이내 한국어로 즉시 답변하세요.";

	public ChatbotService(ChatbotMapper chatbotMapper, ChatClient.Builder builder) {
		this.chatbotMapper = chatbotMapper;
		var optionsBuilder = GoogleGenAiChatOptions.builder()
				.model("gemini-3.5-flash-lite")
				.temperature(0.4)
				.maxOutputTokens(220);
		this.chatClient = builder
				.defaultSystem(SYSTEM_PROMPT)
				.defaultOptions(optionsBuilder)
				.build();
	}

	// 추천 질문 버튼용 0.05초 즉시 응답 매핑
	private String getFastFaqReply(String userMsg) {
		String q = userMsg.trim();
		if (q.contains("안녕") || q.contains("누구") || q.contains("뭐야") || q.contains("소개")) {
			return "안녕하세요! 감성 선물 큐레이션 편집숍 '모아몽(MOAMONG)'의 AI 컨시어지입니다 😊\n선물 대상과 목적에 맞는 1+3 커스텀 패키지 추천부터 배송·환불 안내까지 무엇이든 도와드릴게요!";
		}
		if (q.contains("무료배송") || q.contains("배송비") || q.contains("배송")) {
			return "모아몽은 총 결제금액 30,000원 이상 구매 시 무료배송 혜택을 드리고 있습니다 🚚\n30,000원 미만 주문 시에는 기본 배송비 3,000원이 부과됩니다.";
		}
		if (q.contains("선물 포장") || q.contains("메시지 카드")) {
			return "모아몽의 모든 선물 패키지는 전용 감성 기프트 박스에 정성껏 포장되어 발송됩니다 💌\n주문서 작성 시 원하시는 메시지 카드 문구를 입력하시면 예쁘게 인쇄해 동봉해 드려요!";
		}
		if (q.contains("주문 취소") || q.contains("반품") || q.contains("환불")) {
			return "결제 완료 및 상품 준비 전 단계에서는 [마이페이지 > 주문 목록]에서 즉시 주문 취소가 가능합니다 🔄\n상품 수령 후에는 배송완료 상태의 주문 상세 화면에서 반품/환불 신청을 진행하실 수 있습니다.";
		}
		if (q.contains("3만원대 생일 선물")) {
			return "3만원대 생일 선물로는 [작은 축하 커스텀 패키지] 구성을 가장 추천드려요 🎁\n받는 분의 취향에 맞는 메인 소품 1종과 미니 디저트·향기 아이템을 조합하고 생일 축하 메시지 카드까지 함께 담아보세요!";
		}
		return null;
	}

	// 활성 상담방 조회 또는 신규 생성 (비로그인 방의 로그인 회원 연동 포함)
	@Transactional
	public Long getOrCreateRoom(String sessionKey, Long memberId) {
		Map<String, Object> room = chatbotMapper.selectActiveRoomBySessionKey(sessionKey);
		if (room != null) {
			Long chatbotId = ((Number) room.get("chatbot_id")).longValue();
			if (memberId != null && room.get("member_id") == null) {
				chatbotMapper.updateRoomMemberId(chatbotId, memberId);
			}
			return chatbotId;
		}
		Map<String, Object> newRoom = new HashMap<>();
		newRoom.put("memberId", memberId);
		newRoom.put("sessionKey", sessionKey);
		chatbotMapper.insertChatRoom(newRoom);
		return ((Number) newRoom.get("chatbot_id")).longValue();
	}

	// 최근 6개 대화 이력을 Spring AI Message 리스트로 변환 (토큰 절약으로 응답 속도 향상)
	private List<Message> buildRecentHistory(Long chatbotId) {
		List<Map<String, Object>> rows = chatbotMapper.selectMessagesByChatbotId(chatbotId);
		int start = Math.max(0, rows.size() - 6);
		List<Message> history = new ArrayList<>();
		for (int i = start; i < rows.size(); i++) {
			Map<String, Object> row = rows.get(i);
			String sender = String.valueOf(row.get("sender_type"));
			String content = String.valueOf(row.get("message_content"));
			if ("USER".equals(sender)) {
				history.add(new UserMessage(content));
			} else {
				history.add(new AssistantMessage(content));
			}
		}
		return history;
	}

	// 사용자 메시지 저장 후 AI 응답 생성 및 DB 기록 (외부 AI 호출 중 DB 커넥션 점유 방지)
	public Map<String, Object> sendMessage(String sessionKey, Long memberId, String userMsg) {
		Long chatbotId = getOrCreateRoom(sessionKey, memberId);
		List<Message> history = buildRecentHistory(chatbotId);

		Map<String, Object> userParam = new HashMap<>();
		userParam.put("chatbotId", chatbotId);
		userParam.put("senderType", "USER");
		userParam.put("messageContent", userMsg);
		chatbotMapper.insertChatMessage(userParam);

		String botReply = getFastFaqReply(userMsg);
		if (botReply == null) {
			try {
				botReply = chatClient.prompt().messages(history).user(userMsg).call().content();
			} catch (Exception e) {
				e.printStackTrace();
				botReply = "죄송합니다. 현재 AI 상담 응답이 지연되고 있습니다. 잠시 후 다시 시도해 주세요.";
			}
		}

		Map<String, Object> botParam = new HashMap<>();
		botParam.put("chatbotId", chatbotId);
		botParam.put("senderType", "BOT");
		botParam.put("messageContent", botReply);
		chatbotMapper.insertChatMessage(botParam);

		Map<String, Object> result = new HashMap<>();
		result.put("chatbotId", chatbotId);
		result.put("reply", botReply);
		return result;
	}


	// 현재 활성 상담방의 전체 대화 내역 조회
	public List<Map<String, Object>> getChatHistory(String sessionKey) {
		Map<String, Object> room = chatbotMapper.selectActiveRoomBySessionKey(sessionKey);
		if (room == null)
			return List.of();
		Long chatbotId = ((Number) room.get("chatbot_id")).longValue();
		return chatbotMapper.selectMessagesByChatbotId(chatbotId);
	}

	// 현재 진행 중인 상담방 종료 처리
	@Transactional
	public void endChatRoom(String sessionKey) {
		chatbotMapper.closeChatRoom(sessionKey);
	}
}

