package vn.eduone.examgeneration.entity;

public enum LeafTransactionType {
    /** Daily quota consumed during exam generation. */
    DAILY_DEDUCTION,
    /** Bonus pool consumed during exam generation. */
    BONUS_DEDUCTION,
    /** System reset of daily quota at midnight. */
    DAILY_REFRESH,
    /** Admin or payment system top-up of bonus leaves. */
    BONUS_TOPUP,
    /** Manual admin correction. */
    ADMIN_ADJUSTMENT
}
