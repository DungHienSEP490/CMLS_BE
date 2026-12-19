package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.DeliveryTrip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DeliveryTripRepository extends JpaRepository<DeliveryTrip, Long> {
}
