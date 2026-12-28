package com.petcare.user.dto;

import com.petcare.common.domain.MembershipSourceType;
import com.petcare.common.domain.MembershipTier;
import java.time.Instant;
import java.util.List;

/**
 * Customer loyalty membership profile, tier ladder, and accumulation history.
 */
public record MembershipSummaryResponse(
        MembershipTier currentTier,
        String currentTierLabel,
        int discountPercent,
        long totalSpent,
        MembershipTier nextTier,
        String nextTierLabel,
        Long nextTierMinSpend,
        long remainingToNextTier,
        List<TierDefinition> allTiers,
        List<TransactionItem> recentTransactions
) {
    public record TierDefinition(
            MembershipTier tier,
            String label,
            long minSpendVnd,
            int discountPercent
    ) {
    }

    public record TransactionItem(
            Long id,
            MembershipSourceType sourceType,
            String sourceCode,
            long amount,
            MembershipTier tierBefore,
            MembershipTier tierAfter,
            Instant createdAt
    ) {
    }
}
