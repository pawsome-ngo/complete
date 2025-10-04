package com.pawsome.rescue.features.chat;

import com.pawsome.rescue.features.chat.dto.MessageDto;
import com.pawsome.rescue.auth.repository.CredentialsRepository;
import com.pawsome.rescue.features.chat.repository.ParticipantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import java.util.Map;

@Controller
public class WebSocketController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ChatService chatService;

    @Autowired
    private CredentialsRepository credentialsRepository;

    @Autowired
    private ParticipantRepository participantRepository;

    @MessageMapping("/chat/{chatId}/send")
    public void sendMessageToGroup(Authentication authentication, @DestinationVariable String chatId, @Payload Map<String, String> payload) {
        String username = authentication.getName();
        Long senderId = credentialsRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Sender not found")).getUser().getId();

        boolean isParticipant = participantRepository.findByUserId(senderId).stream()
                .anyMatch(p -> p.getChatGroup().getId().equals(chatId));

        if (isParticipant) {
            String text = payload.get("text");
            String clientMessageId = payload.get("clientMessageId");
            String parentMessageId = payload.get("parentMessageId");

            MessageDto messageDto = chatService.saveMessage(chatId, senderId, text, clientMessageId, parentMessageId);
            if (messageDto != null) {
                messagingTemplate.convertAndSend("/topic/chat/" + chatId, messageDto);
            }
        }
    }

    @MessageMapping("/chat/{chatId}/react")
    public void addReactionToMessage(Authentication authentication, @DestinationVariable String chatId, @Payload Map<String, String> payload) {
        String username = authentication.getName();
        Long userId = credentialsRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found")).getUser().getId();

        String messageId = payload.get("messageId");
        String reaction = payload.get("reaction");

        MessageDto messageDto = chatService.addReaction(messageId, userId, reaction);
        if (messageDto != null) {
            messagingTemplate.convertAndSend("/topic/chat/" + chatId, messageDto);
        }
    }

    @MessageMapping("/chat/{chatId}/read")
    public void markMessageAsRead(Authentication authentication, @DestinationVariable String chatId, @Payload Map<String, String> payload) {
        String username = authentication.getName();
        Long userId = credentialsRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found")).getUser().getId();
        String messageId = payload.get("messageId");

        // This single call now handles saving the receipt and getting the updated message
        MessageDto updatedMessageDto = chatService.markAsReadAndGetUpdatedMessage(messageId, userId);

        // Broadcast the fully updated message DTO
        messagingTemplate.convertAndSend("/topic/chat/" + chatId, updatedMessageDto);
    }
}