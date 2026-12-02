package com.railconnectai.ai;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_conversation_logs")
public class AiConversationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_query", nullable = false, columnDefinition = "TEXT")
    private String userQuery;

    @Column(name = "assistant_response", nullable = false, columnDefinition = "TEXT")
    private String assistantResponse;

    @Column(length = 60)
    private String intent;

    @Column(name = "used_fallback", nullable = false)
    private boolean usedFallback = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AiConversationLog() {
    }

    public AiConversationLog(Long userId, String userQuery, String assistantResponse, String intent, boolean usedFallback) {
        this.userId = userId;
        this.userQuery = userQuery;
        this.assistantResponse = assistantResponse;
        this.intent = intent;
        this.usedFallback = usedFallback;
    }

    public Long getId() {
        return id;
    }
}
