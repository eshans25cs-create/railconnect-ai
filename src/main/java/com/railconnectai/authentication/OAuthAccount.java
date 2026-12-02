package com.railconnectai.authentication;

import com.railconnectai.users.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "oauth_accounts")
public class OAuthAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_subject_id", nullable = false, length = 180)
    private String providerSubjectId;

    @Column(length = 180)
    private String email;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected OAuthAccount() {
    }

    public OAuthAccount(User user, String provider, String providerSubjectId, String email) {
        this.user = user;
        this.provider = provider;
        this.providerSubjectId = providerSubjectId;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getProvider() {
        return provider;
    }

    public String getProviderSubjectId() {
        return providerSubjectId;
    }

    public String getEmail() {
        return email;
    }
}
