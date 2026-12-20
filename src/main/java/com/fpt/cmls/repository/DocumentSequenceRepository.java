package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.DocumentSequence;
import com.fpt.cmls.model.entity.DocumentSequenceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentSequenceRepository extends JpaRepository<DocumentSequence, DocumentSequenceId> {
}
