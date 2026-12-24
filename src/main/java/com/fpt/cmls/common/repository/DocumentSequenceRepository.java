package com.fpt.cmls.common.repository;

import com.fpt.cmls.common.model.entity.DocumentSequence;
import com.fpt.cmls.common.model.entity.DocumentSequenceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface DocumentSequenceRepository extends JpaRepository<DocumentSequence, DocumentSequenceId> {

    @Query(value = "SELECT fn_next_document_code(:prefix, :refDate)", nativeQuery = true)
    String nextDocumentCode(@Param("prefix") String prefix, @Param("refDate") LocalDate refDate);
}
