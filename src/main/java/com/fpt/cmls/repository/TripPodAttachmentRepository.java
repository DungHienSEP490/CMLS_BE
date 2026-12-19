package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.TripPodAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TripPodAttachmentRepository extends JpaRepository<TripPodAttachment, Long> {
}
