package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.CustomerDeliverySite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerDeliverySiteRepository extends JpaRepository<CustomerDeliverySite, Long> {
}
