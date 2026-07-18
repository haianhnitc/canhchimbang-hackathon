package vn.eduone.asset.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.eduone.asset.entity.AssetType;
import vn.eduone.asset.entity.GeneratedAsset;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GeneratedAssetRepository extends JpaRepository<GeneratedAsset, UUID> {

    /** Scoped lookup so a user can only read their own asset. */
    Optional<GeneratedAsset> findByIdAndUserId(UUID id, UUID userId);

    List<GeneratedAsset> findByUserIdAndAssetTypeOrderByCreatedAtDesc(UUID userId, AssetType assetType);
}
