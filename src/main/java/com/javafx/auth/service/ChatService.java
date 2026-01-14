package com.javafx.auth.service;

import com.javafx.auth.dao.ChatMessageDAO;
import com.javafx.auth.model.ChatMessage;

import java.util.List;

/**
 * Service pour la gestion du chat
 */
public class ChatService {
    private ChatMessageDAO chatMessageDAO;

    public ChatService() {
        this.chatMessageDAO = new ChatMessageDAO();
    }

    /**
     * Envoie un message
     */
    public boolean sendMessage(Integer itemId, Integer senderId, String message) {
        if (message == null || message.trim().isEmpty()) {
            return false;
        }
        
        ChatMessage chatMessage = new ChatMessage(itemId, senderId, message.trim());
        return chatMessageDAO.create(chatMessage);
    }

    /**
     * Récupère tous les messages d'un item
     */
    public List<ChatMessage> getMessagesForItem(Integer itemId) {
        return chatMessageDAO.findByItemId(itemId);
    }
}

