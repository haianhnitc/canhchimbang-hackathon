package vn.eduone.asset.entity;

/**
 * Lifecycle of a generated asset.
 *
 * PROCESSING → generation + upload still running (record created up front).
 * COMPLETED  → uploaded; {@code url} / {@code publicId} are set.
 * FAILED     → generation or upload errored; {@code errorMessage} explains why.
 */
public enum AssetStatus {
    PROCESSING,
    COMPLETED,
    FAILED
}
