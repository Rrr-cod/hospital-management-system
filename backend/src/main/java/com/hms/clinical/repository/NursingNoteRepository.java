package com.hms.clinical.repository;

import com.hms.clinical.domain.NursingNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NursingNoteRepository extends JpaRepository<NursingNote, Long> {
    List<NursingNote> findByOrgIdAndAdmissionIdOrderByRecordedAtDesc(Long orgId, Long admissionId);
}
