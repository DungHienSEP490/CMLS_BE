package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.TripReassignmentLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TripReassignmentLogRepository extends JpaRepository<TripReassignmentLog, Long> {
}
