package com.pawsome.rescue.features.chat;

import com.pawsome.rescue.features.chat.dto.MessageDto;
import com.pawsome.rescue.features.chat.dto.ParticipantDto;

import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.auth.repository.CredentialsRepository;
import com.pawsome.rescue.features.chat.repository.ParticipantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private CredentialsRepository credentialsRepository;

    @Autowired
    private ParticipantRepository participantRepository;

    @GetMapping("/groups")
    public ResponseEntity<List<ParticipantDto>> getChatGroupsForUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        Long userId = credentialsRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")).getUser().getId();

        List<ParticipantDto> participantDtos = chatService.getParticipantDtosForUser(userId);

        return ResponseEntity.ok(participantDtos);
    }

    @GetMapping("/messages/{chatId}")
    public ResponseEntity<List<MessageDto>> getChatMessages(@PathVariable String chatId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        Long userId = credentialsRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found")).getUser().getId();

        boolean isParticipant = participantRepository.findByUserId(userId).stream()
                .anyMatch(p -> p.getChatGroup().getId().equals(chatId));

        if (!isParticipant) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<MessageDto> messages = chatService.getMessagesWithDetailsByChatGroupId(chatId);
        return ResponseEntity.ok(messages);
    }

    @PostMapping("/groups/{chatId}/add-user")
    public ResponseEntity<?> addUserToGroup(@PathVariable String chatId, @RequestBody Map<String, String> body) {
        String usernameToAdd = body.get("username");
        User userToAdd = credentialsRepository.findByUsername(usernameToAdd)
                .orElseThrow(() -> new RuntimeException("User to add not found.")).getUser();

        try {
            chatService.addUserToChatGroup(chatId, userToAdd.getId());
            return ResponseEntity.ok("User added to chat group successfully.");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}