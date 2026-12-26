package com.eniad.notes.etudiant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.Set;

public interface EtudiantConnuRepository extends JpaRepository<EtudiantConnu, String> {

    /** Parmi les numeros donnes (collection non vide), ceux qui sont connus. */
    @Query("select e.numero from EtudiantConnu e where e.numero in :numeros")
    Set<String> numerosConnus(Collection<String> numeros);
}
