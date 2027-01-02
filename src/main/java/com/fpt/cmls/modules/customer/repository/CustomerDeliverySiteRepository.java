package com.fpt.cmls.modules.customer.repository;

import com.fpt.cmls.modules.customer.model.entity.CustomerDeliverySite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerDeliverySiteRepository extends JpaRepository<CustomerDeliverySite, Long> {

    List<CustomerDeliverySite> findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(Long customerId);

    List<CustomerDeliverySite> findByCustomerIdAndIsActiveOrderByIsDefaultDescIdAsc(Long customerId, Boolean isActive);

    Optional<CustomerDeliverySite> findByIdAndCustomerId(Long id, Long customerId);

    List<CustomerDeliverySite> findByCustomerIdAndIsDefaultTrue(Long customerId);
}
