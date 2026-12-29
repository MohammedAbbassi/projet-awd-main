package com.startup.ai.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_messages")
public class AiMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    @JsonIgnore
    private AiConversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MessageSender sender = MessageSender.USER;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    private PromptType promptType = PromptType.GENERAL_CHAT;

    private LocalDateTime createdAt = LocalDateTime.now();

    public AiMessage() {}

    public AiMessage(AiConversation conversation, MessageSender sender, String content, PromptType promptType) {
        this.conversation = conversation;
        this.sender = sender;
        this.content = content;
        this.promptType = promptType;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public AiConversation getConversation() { return conversation; }
    public void setConversation(AiConversation conversation) { this.conversation = conversation; }

    public MessageSender getSender() { return sender; }
    public void setSender(MessageSender sender) { this.sender = sender; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public PromptType getPromptType() { return promptType; }
    public void setPromptType(PromptType promptType) { this.promptType = promptType; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
