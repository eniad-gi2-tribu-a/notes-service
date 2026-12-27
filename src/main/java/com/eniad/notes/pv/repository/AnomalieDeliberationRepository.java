package com.eniad.notes.pv.repository;

import com.eniad.notes.pv.domain.AnomalieDeliberation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnomalieDeliberationRepository
        extends JpaRepository<AnomalieDeliberation, Long> {

    List<AnomalieDeliberation> findByPvIdOrderByDateDetectionDesc(Long pvId);

    List<AnomalieDeliberation> findByPvIdAndResolueFalseOrderByDateDetectionDesc(
            Long pvId
    );

    long deleteByPvId(Long pvId);
}