package com.fpt.cmls.modules.pricing.repository;

import com.fpt.cmls.modules.pricing.model.entity.MaterialPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MaterialPriceRepository extends JpaRepository<MaterialPrice, Long> {
}
