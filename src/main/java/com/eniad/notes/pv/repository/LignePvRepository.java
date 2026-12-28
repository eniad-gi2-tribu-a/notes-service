package com.eniad.notes.pv.repository;

import com.eniad.notes.pv.domain.LignePv;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LignePvRepository extends JpaRepository<LignePv, Long> {

    List<LignePv> findByPvIdIn(Collection<Long> pvIds);

    Optional<LignePv> findByPvIdAndEtudiantNumero(Long pvId, String etudiantNumero);
}