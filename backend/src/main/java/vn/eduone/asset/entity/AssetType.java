package vn.eduone.asset.entity;

/**
 * Kind of generated media asset stored in {@code generated_assets}.
 *
 * Only file-like outputs live here. Structured outputs (generated questions for
 * lecture sections, HSA exams) are modelled by their own tables, not this one.
 */
public enum AssetType {
    VIDEO,
    SLIDE,
    IMAGE
}
