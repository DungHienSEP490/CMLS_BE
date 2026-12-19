package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.AiQueryLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AiQueryLogRepository extends JpaRepository<AiQueryLog, Long> {
}
