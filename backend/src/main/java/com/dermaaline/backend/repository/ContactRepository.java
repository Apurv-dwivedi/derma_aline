package com.dermaaline.backend.repository;

import com.dermaaline.backend.entity.ContactMessage;
import com.dermaaline.backend.entity.ContactStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ContactRepository extends JpaRepository<ContactMessage, Long> {
    List<ContactMessage> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<ContactMessage> findAllByOrderByCreatedAtDesc();
    Page<ContactMessage> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(ContactStatus status);
    long countByStatusIn(Collection<ContactStatus> statuses);
}
