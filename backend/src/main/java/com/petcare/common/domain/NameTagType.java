package com.petcare.common.domain;

/**
 * Optional laser-engraved name tag add-on service for Boss (pet) and/or Sen (owner) on an order.
 */
public enum NameTagType {
    NONE(0L),
    BOSS(39_000L),
    SEN(39_000L),
    BOTH(69_000L);

    private final long feeVnd;

    NameTagType(long feeVnd) {
        this.feeVnd = feeVnd;
    }

    public long feeVnd() {
        return feeVnd;
    }
}
