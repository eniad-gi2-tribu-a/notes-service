package com.eniad.notes.pv.repository;

import com.eniad.notes.pv.domain.ResultatModuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ResultatModuleRepository extends JpaRepository<ResultatModuleEntity, Long> {

    List<ResultatModuleEntity> findByLigneIdIn(Collection<Long> ligneIds);

    List<ResultatModuleEntity> findByLigneIdAndDecisionIn(
            Long ligneId, Collection<String> decisions);
}