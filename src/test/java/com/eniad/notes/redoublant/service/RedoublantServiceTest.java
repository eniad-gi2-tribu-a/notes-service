package com.eniad.notes.redoublant.service;

import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.ResultatModuleEntity;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import com.eniad.notes.redoublant.domain.ArretRedoublants;
import com.eniad.notes.redoublant.dto.ArretResultDto;
import com.eniad.notes.redoublant.dto.RedoublantDto;
import com.eniad.notes.redoublant.dto.RedoublantsArretesEvent;
import com.eniad.notes.redoublant.exception.ArretDejaEffectueException;
import com.eniad.notes.redoublant.exception.AucunPvException;
import com.eniad.notes.redoublant.exception.PvNonDefinitifException;
import com.eniad.notes.redoublant.exception.PvNonDelibereException;
import com.eniad.notes.redoublant.repository.ArretRedoublantsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedoublantServiceTest {

    @Mock
    private ProcesVerbalRepository pvRepository;

    @Mock
    private ArretRedoublantsRepository arretRepository;

    @Mock
    private RedoublantEventPublisher eventPublisher;

    private RedoublantService service;

    @BeforeEach
    void setUp() {
        service = new RedoublantService(pvRepository, arretRepository, eventPublisher);
    }


  private static <T> T newInstance(Class<T> clazz) {
    try {
        var ctor = clazz.getDeclaredConstructor();
        ctor.setAccessible(true);
        return ctor.newInstance();
    } catch (Exception e) {
        throw new RuntimeException("Impossible d'instancier " + clazz, e);
    }
}

private ProcesVerbal pv(String semestre, short session, StatutPv statut, LignePv... lignes) {
    ProcesVerbal pv = newInstance(ProcesVerbal.class);
    setField(pv, "anneeUniversitaire", "2025-2026");
    setField(pv, "filiereCode", "GINF");
    setField(pv, "semestreCode", semestre);
    setField(pv, "session", session);
    setField(pv, "statut", statut);
    setField(pv, "objetElp", "OBJ");
    setField(pv, "numeroPv", "PV-" + semestre + "-" + session);
    List<LignePv> list = new java.util.ArrayList<>();
    for (LignePv l : lignes) {
        setField(l, "pv", pv);
        list.add(l);
    }
    setField(pv, "lignes", list);
    return pv;
}

private LignePv ligne(String numero, String nom, String prenom, String resultat, ResultatModuleEntity... modules) {
    LignePv l = newInstance(LignePv.class);
    setField(l, "etudiantNumero", numero);
    setField(l, "nomLu", nom);
    setField(l, "prenomLu", prenom);
    setField(l, "resultatCalcule", resultat);
    setField(l, "moyenneRecalculee", new BigDecimal("9.50"));
    List<ResultatModuleEntity> list = new java.util.ArrayList<>();
    for (ResultatModuleEntity m : modules) {
        setField(m, "ligne", l);
        list.add(m);
    }
    setField(l, "resultatsModules", list);
    return l;
}

private ResultatModuleEntity module(String code, String decision, String moyenne) {
    ResultatModuleEntity m = newInstance(ResultatModuleEntity.class);
    setField(m, "moduleCode", code);
    setField(m, "decision", decision);
    setField(m, "moyenne", new BigDecimal(moyenne));
    setField(m, "coefficient", new BigDecimal("2.00"));
    return m;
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
    throw new RuntimeException("Champ introuvable : " + name + " sur " + target.getClass());
}


    @Test
    void consulter_aucunPv_retourneListeVide() {
        when(pvRepository.findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF"))
                .thenReturn(List.of());

        List<RedoublantDto> result = service.consulter("2025-2026", "GINF");

        assertThat(result).isEmpty();
    }

    @Test
    void consulter_anneeValidee_S1EtS2Valides_nonRedoublant() {
        LignePv l1 = ligne("2024001", "Ali", "Ahmed", "VALIDE", module("M1", "VALIDE", "14.00"));
        LignePv l2 = ligne("2024001", "Ali", "Ahmed", "COMPENSE", module("M2", "COMPENSE", "11.00"));
        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DEFINITIF, l1);
        ProcesVerbal s2 = pv("S2", (short) 1, StatutPv.DEFINITIF, l2);

        when(pvRepository.findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF"))
                .thenReturn(List.of(s1, s2));

        List<RedoublantDto> result = service.consulter("2025-2026", "GINF");

        assertThat(result).isEmpty();
    }

    @Test
    void consulter_S2NonValide_redoublant_avecModulesS2() {
        LignePv l1 = ligne("2024001", "Ali", "Ahmed", "VALIDE", module("M1", "VALIDE", "14.00"));
        LignePv l2 = ligne("2024001", "Ali", "Ahmed", "NON_VALIDE",
                module("M2", "NON_VALIDE", "08.00"),
                module("M3", "ELIMINATOIRE", "03.00"));
        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DEFINITIF, l1);
        ProcesVerbal s2 = pv("S2", (short) 1, StatutPv.DEFINITIF, l2);

        when(pvRepository.findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF"))
                .thenReturn(List.of(s1, s2));

        List<RedoublantDto> result = service.consulter("2025-2026", "GINF");

        assertThat(result).hasSize(1);
        RedoublantDto r = result.get(0);
        assertThat(r.numeroEtudiant()).isEqualTo("2024001");
        assertThat(r.nom()).isEqualTo("Ali");
        assertThat(r.prenom()).isEqualTo("Ahmed");
        assertThat(r.modulesARepasse()).hasSize(2);
        assertThat(r.modulesARepasse())
                .extracting("elementCode")
                .containsExactlyInAnyOrder("M2", "M3");
    }

    @Test
    void consulter_session2Prioritaire_surSession1() {
        LignePv lS1 = ligne("2024001", "Ali", "Ahmed", "VALIDE");
        LignePv lS2session1 = ligne("2024001", "Ali", "Ahmed", "NON_VALIDE",
                module("M2", "NON_VALIDE", "08.00"));
        LignePv lS2session2 = ligne("2024001", "Ali", "Ahmed", "VALIDE",
                module("M2", "VALIDE", "12.00"));

        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DEFINITIF, lS1);
        ProcesVerbal s2s1 = pv("S2", (short) 1, StatutPv.DEFINITIF, lS2session1);
        ProcesVerbal s2s2 = pv("S2", (short) 2, StatutPv.DEFINITIF, lS2session2);

        when(pvRepository.findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF"))
                .thenReturn(List.of(s1, s2s1, s2s2));

        List<RedoublantDto> result = service.consulter("2025-2026", "GINF");

        assertThat(result).isEmpty();
    }

    @Test
    void consulter_resultatCalculeNull_levePvNonDelibereException() {
        LignePv l1 = ligne("2024001", "Ali", "Ahmed", null);
        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DELIBERE, l1);

        when(pvRepository.findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF"))
                .thenReturn(List.of(s1));

        assertThatThrownBy(() -> service.consulter("2025-2026", "GINF"))
                .isInstanceOf(PvNonDelibereException.class);
    }


    @Test
    void arreterListe_aucunPv_leveAucunPvException() {
        when(pvRepository.findByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.arreterListe("2025-2026", "GINF", "scolarite"))
                .isInstanceOf(AucunPvException.class);
    }

    @Test
    void arreterListe_pvNonDefinitif_levePvNonDefinitifException_sansKafka() {
        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DELIBERE);
        when(pvRepository.findByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .thenReturn(List.of(s1));

        assertThatThrownBy(() -> service.arreterListe("2025-2026", "GINF", "scolarite"))
                .isInstanceOf(PvNonDefinitifException.class);

        verify(eventPublisher, never()).publier(any());
        verify(arretRepository, never()).save(any());
    }

    @Test
    void arreterListe_dejaArrete_leveArretDejaEffectueException() {
        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DEFINITIF);
        when(pvRepository.findByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .thenReturn(List.of(s1));
        when(arretRepository.existsByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.arreterListe("2025-2026", "GINF", "scolarite"))
                .isInstanceOf(ArretDejaEffectueException.class);

        verify(eventPublisher, never()).publier(any());
    }

    @Test
    void arreterListe_succes_persisteEtPublie() {
        LignePv l1 = ligne("2024001", "Ali", "Ahmed", "NON_VALIDE",
                module("M1", "NON_VALIDE", "08.00"));
        LignePv l2 = ligne("2024001", "Ali", "Ahmed", "NON_VALIDE");
        ProcesVerbal s1 = pv("S1", (short) 1, StatutPv.DEFINITIF, l1);
        ProcesVerbal s2 = pv("S2", (short) 1, StatutPv.DEFINITIF, l2);

        when(pvRepository.findByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .thenReturn(List.of(s1, s2));
        when(pvRepository.findAvecLignesEtResultatsByAnneeAndFiliere("2025-2026", "GINF"))
                .thenReturn(List.of(s1, s2));
        when(arretRepository.existsByAnneeUniversitaireAndFiliereCode("2025-2026", "GINF"))
                .thenReturn(false);

        ArretResultDto result = service.arreterListe("2025-2026", "GINF", "scolarite");

        assertThat(result.anneeUniversitaire()).isEqualTo("2025-2026");
        assertThat(result.filiereCode()).isEqualTo("GINF");
        assertThat(result.auteur()).isEqualTo("scolarite");
        assertThat(result.nombreRedoublants()).isEqualTo(1);

        ArgumentCaptor<ArretRedoublants> arretCaptor = ArgumentCaptor.forClass(ArretRedoublants.class);
        verify(arretRepository).save(arretCaptor.capture());
        assertThat(arretCaptor.getValue().getNombreRedoublants()).isEqualTo(1);

        ArgumentCaptor<RedoublantsArretesEvent> eventCaptor = ArgumentCaptor.forClass(RedoublantsArretesEvent.class);
        verify(eventPublisher).publier(eventCaptor.capture());
        assertThat(eventCaptor.getValue().redoublants()).hasSize(1);
        assertThat(eventCaptor.getValue().anneeUniversitaire()).isEqualTo("2025-2026");
    }
}