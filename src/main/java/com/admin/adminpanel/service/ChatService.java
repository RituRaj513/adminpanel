package com.admin.adminpanel.service;

import com.admin.adminpanel.model.Chat;
import com.admin.adminpanel.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRepository chatRepository;

    // 🔥 SEND MESSAGE (LOWERCASE FIX ADDED)
    public Chat sendMessage(Chat chat){

        if(chat.getUser() != null){
            chat.setUser(chat.getUser().toLowerCase().trim());
        }

        if(chat.getToUser() != null){
            chat.setToUser(chat.getToUser().toLowerCase().trim());
        }

        return chatRepository.save(chat);
    }

    // 🔥 GET CHAT (LOWERCASE FIX ADDED)
    public List<Chat> getChat(String user1, String user2){

        if(user1 != null) user1 = user1.toLowerCase().trim();
        if(user2 != null) user2 = user2.toLowerCase().trim();

        return chatRepository.getChat(user1, user2);
    }
}