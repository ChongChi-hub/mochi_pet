package com.petcare.user.domain;

import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.MembershipSourceType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Immutable audit ledger entry recording spend accumulation and tier upgrades across channels.
 */
@Entity
@Table(name = "membership_transactions")
public class MembershipTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private MembershipSourceType sourceType;

    @Column(name = "source_id", nullable = false)
    private Long sourceId;

    @Column(name = "source_code", nullable = false, length = 40)
    private String sourceCode;

    @Column(nullable = false)
    private Long amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "tier_before", nullable = false, length = 20)
    private MembershipTier tierBefore;

    @Enumerated(EnumType.STRING)
    @Column(name = "tier_after", nullable = false, length = 20)
    private MembershipTier tierAfter;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public MembershipSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(MembershipSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public MembershipTier getTierBefore() {
        return tierBefore;
    }

    public void setTierBefore(MembershipTier tierBefore) {
        this.tierBefore = tierBefore;
    }

    public MembershipTier getTierAfter() {
        return tierAfter;
    }

    public void setTierAfter(MembershipTier tierAfter) {
        this.tierAfter = tierAfter;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
