package com.fpt.cmls.modules.dispatch.repository;

import com.fpt.cmls.modules.dispatch.model.entity.TripReassignmentLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TripReassignmentLogRepository extends JpaRepository<TripReassignmentLog, Long> {
}
