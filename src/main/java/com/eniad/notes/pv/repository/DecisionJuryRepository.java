
package com.eniad.notes.pv.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eniad.notes.pv.domain.DecisionJury;

public interface DecisionJuryRepository
        extends JpaRepository<DecisionJury, Long> {

    List<DecisionJury> findByPvId(Long pvId);

    List<DecisionJury> findByPvIdAndCodeEtudiant(
            Long pvId,
            String codeEtudiant
    );
}
