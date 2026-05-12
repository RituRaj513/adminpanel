package com.admin.adminpanel.controller;

import com.admin.adminpanel.model.Chat;
import com.admin.adminpanel.repository.ChatRepository; // ✅ ADD THIS
import com.admin.adminpanel.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin("*")
public class ChatController {

    private final ChatService chatService;
    private final ChatRepository chatRepository; // ✅ ADD THIS

    // ✅ SEND MESSAGE
    @PostMapping("/send-message")
    public Chat sendMessage(@RequestBody Chat chat){
        return chatService.sendMessage(chat);
    }

    // ✅ MARK AS SEEN
    @PutMapping("/mark-seen/{id}")
    public ResponseEntity<?> markSeen(@PathVariable Long id) {

        Chat chat = chatRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        chat.setSeen(true);
        chatRepository.save(chat);

        return ResponseEntity.ok("Seen updated");
    }

    // ✅ DELETE FOR ME
    @PutMapping("/delete-for-me/{id}/{user}")
    public ResponseEntity<?> deleteForMe(@PathVariable Long id,
                                         @PathVariable String user) {

        Chat chat = chatRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        if(chat.getUser().equals(user)) {
            chat.setDeletedForSender(true);
        } else {
            chat.setDeletedForReceiver(true);
        }

        chatRepository.save(chat);

        return ResponseEntity.ok("Deleted for me");
    }

    // ✅ DELETE FOR EVERYONE
    @PutMapping("/delete-for-everyone/{id}")
    public ResponseEntity<?> deleteForEveryone(@PathVariable Long id) {

        Chat chat = chatRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        chat.setMessage("This message was deleted");
        chat.setDeletedForSender(true);
        chat.setDeletedForReceiver(true);

        chatRepository.save(chat);

        return ResponseEntity.ok("Deleted for everyone");
    }

    @PutMapping("/edit-message/{id}")
    public ResponseEntity<?> editMessage(@PathVariable Long id,
                                         @RequestBody Chat updatedChat){

        Chat chat = chatRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        chat.setMessage(updatedChat.getMessage());
        chatRepository.save(chat);

        return ResponseEntity.ok("Message updated");
    }
    // ✅ GET MESSAGES
    @GetMapping("/get-messages/{user1}/{user2}")
    public Map<String, Object> getMessages(
            @PathVariable String user1,
            @PathVariable String user2){

        return Map.of(
                "success", true,
                "messages", chatService.getChat(user1, user2)
        );
    }
}