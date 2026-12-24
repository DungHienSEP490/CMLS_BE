package com.fpt.cmls.common.repository;

import com.fpt.cmls.common.model.entity.DocumentSequence;
import com.fpt.cmls.common.model.entity.DocumentSequenceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentSequenceRepository extends JpaRepository<DocumentSequence, DocumentSequenceId> {
}
