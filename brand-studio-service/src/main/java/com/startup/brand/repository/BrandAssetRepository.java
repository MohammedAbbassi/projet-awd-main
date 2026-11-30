package com.startup.brand.repository;

import com.startup.brand.entity.BrandAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BrandAssetRepository extends JpaRepository<BrandAsset, Long> {
    List<BrandAsset> findByBrandId(Long brandId);
}
