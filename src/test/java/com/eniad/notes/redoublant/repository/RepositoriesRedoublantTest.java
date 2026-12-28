package com.eniad.notes.redoublant.repository;

import com.eniad.notes.imports.PostgresTestConfiguration;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import com.eniad.notes.redoublant.domain.ArretRedoublants;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
//added this import
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.repository.ImportPvRepository;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest

@AutoConfigureTestDatabase(
	    replace = AutoConfigureTestDatabase.Replace.NONE
	)
	@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
class RepositoriesRedoublantTest {

    @Autowired
    private ProcesVerbalRepository pvRepository;

    @Autowired
    private ArretRedoublantsRepository arretRepository;

    @Autowired
    private TestEntityManager em;
    //
    @Autowired
    private ImportPvRepository importRepository;

    @Test
    void findByAnneeAndFiliere_retourneLesPv() {
        ProcesVerbal pv1 = ProcesVerbal.depuisDigitRound(
        		creerImport("pv1.txt"), "2025-2026", "OBJ1", (short) 1, "PV-1", null);
        setField(pv1, "filiereCode", "GINF");
        setField(pv1, "semestreCode", "S1");
        em.persist(pv1);

        ProcesVerbal pv2 = ProcesVerbal.depuisDigitRound(
        		creerImport("pv2.txt"), "2025-2026", "OBJ2", (short) 1, "PV-2", null);
        setField(pv2, "filiereCode", "GINF");
        setField(pv2, "semestreCode", "S2");
        em.persist(pv2);

        em.flush();

        List<ProcesVerbal> result = pvRepository
                .findByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(ProcesVerbal::getSemestreCode)
                .containsExactlyInAnyOrder("S1", "S2");
    }

    @Test
    void findAvecLignesEtResultats_chargeLignes() {
        ProcesVerbal pv = ProcesVerbal.depuisDigitRound(
        		creerImport("pv3.txt"), "2025-2026", "OBJ3", (short) 1, "PV-3", null);
        setField(pv, "filiereCode", "GINF");
        setField(pv, "semestreCode", "S1");

        LignePv ligne = pv.ajouterLigne(
                1, "2024001", "Ali", "Ahmed", null, "NV");

        em.persist(pv);
        em.flush();
        em.clear();

        List<ProcesVerbal> result = pvRepository
                .findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLignes()).hasSize(1);
        assertThat(result.get(0).getLignes().get(0).getEtudiantNumero())
                .isEqualTo("2024001");
    }

    @Test
    void arretRepository_existsEtFind() {
        ArretRedoublants arret = new ArretRedoublants(
                "2025-2026", "GINF", Instant.now(), "scolarite", 3);
        arretRepository.save(arret);
        em.flush();

        assertThat(arretRepository
                .existsByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .isTrue();
        assertThat(arretRepository
                .findByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .isPresent();
        assertThat(arretRepository
                .existsByAnneeUniversitaireAndFiliereCode("2025-2026", "GINFO"))
                .isFalse();
    }

    //  helper 
    private Long creerImport(String nomFichier) {
        ImportPv importPv = new ImportPv(
                nomFichier,
                100L,
                "a".repeat(64),
                "test",
                Instant.now()
        );

        importPv.valider();

        return importRepository.save(importPv).getId();
    }

    private static void setField(Object target, String name, Object value) {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                var f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Exception e) {
                throw new RuntimeException("Impossible de set " + name, e);
            }
        }
        throw new RuntimeException("Champ introuvable : " + name);
    }
}