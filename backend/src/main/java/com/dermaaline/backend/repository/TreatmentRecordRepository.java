package com.dermaaline.backend.repository;

import com.dermaaline.backend.entity.TreatmentRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface TreatmentRecordRepository extends JpaRepository<TreatmentRecord, Long> {
    List<TreatmentRecord> findByCustomerIdOrderByTreatmentDateDesc(Long customerId);
    List<TreatmentRecord> findByCustomerEmailIgnoreCaseOrderByTreatmentDateDesc(String customerEmail);
    List<TreatmentRecord> findAllByOrderByTreatmentDateDesc();
    Page<TreatmentRecord> findAllByOrderByTreatmentDateDesc(Pageable pageable);

    @Query("SELECT LOWER(t.customerEmail), COUNT(t) FROM TreatmentRecord t WHERE LOWER(t.customerEmail) IN :emails GROUP BY LOWER(t.customerEmail)")
    List<Object[]> countRecordsByCustomerEmails(@Param("emails") Collection<String> emails);

    @Query("SELECT t.treatmentName, COUNT(t) FROM TreatmentRecord t GROUP BY t.treatmentName")
    List<Object[]> countGroupedByTreatmentName();

    long count();
}
