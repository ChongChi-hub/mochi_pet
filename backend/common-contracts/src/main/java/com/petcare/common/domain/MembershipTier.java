package com.petcare.common.domain;

/**
 * Lifetime customer loyalty tiers with non-downgrading progression and stackable discount percentages.
 */
public enum MembershipTier {
    BRONZE("Đồng", 0L, 0),
    SILVER("Bạc", 2_000_000L, 2),
    GOLD("Vàng", 5_000_000L, 4),
    PLATINUM("Bạch kim", 12_000_000L, 6),
    DIAMOND("Kim cương", 25_000_000L, 10);

    private final String labelVi;
    private final long minSpendVnd;
    private final int discountPercent;

    MembershipTier(String labelVi, long minSpendVnd, int discountPercent) {
        this.labelVi = labelVi;
        this.minSpendVnd = minSpendVnd;
        this.discountPercent = discountPercent;
    }

    public String getLabelVi() {
        return labelVi;
    }

    public long getMinSpendVnd() {
        return minSpendVnd;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public MembershipTier nextTier() {
        MembershipTier[] values = values();
        int nextOrdinal = ordinal() + 1;
        return nextOrdinal < values.length ? values[nextOrdinal] : null;
    }

    /**
     * Resolves the highest tier qualified for a lifetime spend amount.
     */
    public static MembershipTier fromSpend(long totalSpent) {
        long safeSpend = Math.max(0L, totalSpent);
        MembershipTier matched = BRONZE;
        for (MembershipTier tier : values()) {
            if (safeSpend >= tier.minSpendVnd) {
                matched = tier;
            }
        }
        return matched;
    }

    /**
     * Returns the monotonic lifetime tier, ensuring an existing tier never downgrades.
     */
    public static MembershipTier maxTier(MembershipTier current, MembershipTier candidate) {
        MembershipTier safeCurrent = current != null ? current : BRONZE;
        MembershipTier safeCandidate = candidate != null ? candidate : BRONZE;
        return safeCandidate.ordinal() > safeCurrent.ordinal() ? safeCandidate : safeCurrent;
    }

    public static long computeDiscountAmount(MembershipTier tier, long baseAmount) {
        if (tier == null || tier.discountPercent <= 0 || baseAmount <= 0) {
            return 0L;
        }
        return Math.floorDiv(Math.multiplyExact(baseAmount, (long) tier.discountPercent), 100L);
    }
}
