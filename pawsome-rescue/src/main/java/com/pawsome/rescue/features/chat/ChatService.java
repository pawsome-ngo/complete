package com.pawsome.rescue.features.chat;

import com.pawsome.rescue.auth.entity.User;
import com.pawsome.rescue.auth.repository.UserRepository;
import com.pawsome.rescue.features.chat.dto.ChatGroupDto;
import com.pawsome.rescue.features.chat.dto.MessageDto;
import com.pawsome.rescue.auth.dto.UserDto;
import com.pawsome.rescue.features.chat.dto.ParticipantDto;
import com.pawsome.rescue.features.chat.entity.*;
import com.pawsome.rescue.features.chat.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ChatService {

    @Autowired
    private ChatGroupRepository chatGroupRepository;

    @Autowired
    private ParticipantRepository participantRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReactionRepository reactionRepository;

    @Autowired
    private ReadReceiptRepository readReceiptRepository;

    public List<Participant> getChatGroupsByUserId(Long userId) {
        return participantRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<ParticipantDto> getParticipantDtosForUser(Long userId) {
        List<Participant> participants = participantRepository.findByUserId(userId);

        return participants.stream()
                .map(participant -> {
                    ParticipantDto dto = new ParticipantDto();
                    ChatGroup chatGroup = participant.getChatGroup();

                    ChatGroupDto chatGroupDto = new ChatGroupDto();
                    chatGroupDto.setId(chatGroup.getId());
                    chatGroupDto.setName(chatGroup.getName());
                    chatGroupDto.setPurposeId(chatGroup.getPurposeId());
                    dto.setChatGroup(chatGroupDto);

                    Message lastMessage = messageRepository.findTopByChatGroupIdOrderByTimestampDesc(chatGroup.getId());

                    if (lastMessage != null) {
                        dto.setLastMessage(lastMessage.getText());
                        dto.setLastMessageTimestamp(lastMessage.getTimestamp());

                        boolean isUnread = readReceiptRepository.findByMessageIdAndUserId(lastMessage.getId(), userId).isEmpty()
                                && !lastMessage.getSender().getId().equals(userId);
                        dto.setHasUnreadMessages(isUnread);
                    }

                    return dto;
                })
                .sorted(Comparator.comparing(ParticipantDto::getLastMessageTimestamp, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    public List<Message> getMessagesByChatGroupId(String chatId) {
        return messageRepository.findByChatGroup_IdOrderByTimestampAsc(chatId);
    }

    @Transactional
    public List<MessageDto> getMessagesWithDetailsByChatGroupId(String chatId) {
        List<Message> messages = messageRepository.findByChatGroup_IdOrderByTimestampAsc(chatId);
        return messages.stream().map(this::convertToDto).collect(Collectors.toList());
    }

    @Transactional
    public MessageDto saveMessage(String chatId, Long senderId, String text, String clientMessageId, String parentMessageId) {
        Optional<ChatGroup> chatGroupOptional = chatGroupRepository.findById(chatId);
        Optional<User> senderOptional = userRepository.findById(senderId);

        if (chatGroupOptional.isPresent() && senderOptional.isPresent()) {
            Message message = new Message();
            message.setId(UUID.randomUUID().toString());
            message.setChatGroup(chatGroupOptional.get());
            message.setSender(senderOptional.get());
            message.setText(text);
            message.setClientMessageId(clientMessageId);
            message.setParentMessageId(parentMessageId);
            Message savedMessage = messageRepository.save(message);

            return convertToDto(savedMessage);
        }
        return null;
    }

    @Transactional
    public MessageDto convertToDto(Message message) {
        MessageDto dto = new MessageDto();
        dto.setId(message.getId());
        dto.setText(message.getText());
        dto.setTimestamp(message.getTimestamp());
        dto.setClientMessageId(message.getClientMessageId());
        dto.setParentMessageId(message.getParentMessageId());

        UserDto senderDto = new UserDto();
        senderDto.setId(message.getSender().getId());
        senderDto.setFirstName(message.getSender().getFirstName());
        senderDto.setLastName(message.getSender().getLastName());
        dto.setSender(senderDto);

        List<Reaction> reactions = reactionRepository.findByMessageId(message.getId());
        Map<String, List<UserDto>> reactionsMap = reactions.stream()
                .collect(Collectors.groupingBy(Reaction::getReaction, Collectors.mapping(
                        r -> {
                            UserDto userDto = new UserDto();
                            userDto.setId(r.getUser().getId());
                            userDto.setFirstName(r.getUser().getFirstName());
                            userDto.setLastName(r.getUser().getLastName());
                            return userDto;
                        },
                        Collectors.toList()
                )));
        dto.setReactions(reactionsMap);

        List<ReadReceipt> receipts = readReceiptRepository.findByMessageIn(List.of(message));
        List<UserDto> seenBy = receipts.stream()
                .map(r -> {
                    UserDto userDto = new UserDto();
                    userDto.setId(r.getUser().getId());
                    userDto.setFirstName(r.getUser().getFirstName());
                    userDto.setLastName(r.getUser().getLastName());
                    return userDto;
                })
                .collect(Collectors.toList());
        dto.setSeenBy(seenBy);

        return dto;
    }

    @Transactional
    public MessageDto addReaction(String messageId, Long userId, String reaction) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("Message not found."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        Reaction newReaction = new Reaction();
        newReaction.setMessage(message);
        newReaction.setUser(user);
        newReaction.setReaction(reaction);
        reactionRepository.save(newReaction);

        return convertToDto(message);
    }

    @Transactional
    public MessageDto markAsReadAndGetUpdatedMessage(String messageId, Long userId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("Message not found."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (readReceiptRepository.findByMessageIdAndUserId(messageId, userId).isEmpty()) {
            ReadReceipt newReceipt = new ReadReceipt();
            newReceipt.setMessage(message);
            newReceipt.setUser(user);
            readReceiptRepository.save(newReceipt);
        }

        return convertToDto(message);
    }

    public Participant addUserToChatGroup(String chatId, Long userId) {
        Optional<ChatGroup> chatGroupOptional = chatGroupRepository.findById(chatId);
        Optional<User> userOptional = userRepository.findById(userId);

        if (chatGroupOptional.isPresent() && userOptional.isPresent()) {
            Participant participant = new Participant();
            Participant.ParticipantId participantId = new Participant.ParticipantId();
            participantId.setChatId(chatId);
            participantId.setUserId(userId);
            participant.setId(participantId);
            participant.setChatGroup(chatGroupOptional.get());
            participant.setUser(userOptional.get());
            return participantRepository.save(participant);
        }
        throw new IllegalArgumentException("Chat group or user not found.");
    }

    @Transactional
    public ChatGroup createChatGroup(List<Long> userIds, String groupName, String purpose, Long purposeId) {
        List<User> users = userRepository.findAllById(userIds);
        if (users.size() != userIds.size()) {
            throw new IllegalArgumentException("One or more users not found.");
        }

        ChatGroup newGroup = new ChatGroup();
        newGroup.setId(UUID.randomUUID().toString());
        newGroup.setName(groupName);
        newGroup.setPurpose(purpose);
        newGroup.setPurposeId(purposeId);
        chatGroupRepository.save(newGroup);

        for (User user : users) {
            Participant participant = new Participant();
            Participant.ParticipantId participantId = new Participant.ParticipantId();
            participantId.setChatId(newGroup.getId());
            participantId.setUserId(user.getId());
            participant.setId(participantId);
            participant.setChatGroup(newGroup);
            participant.setUser(user);
            participantRepository.save(participant);
        }

        return newGroup;
    }
}