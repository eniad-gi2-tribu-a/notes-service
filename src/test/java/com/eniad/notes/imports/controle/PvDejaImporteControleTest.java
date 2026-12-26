package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.StatutImport;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PvDejaImporteControleTest {

    private ImportPvRepository imports;
    private ProcesVerbalRepository pvs;
    private PvDejaImporteControle controle;
    private final ImportPv importPv = importPv();

    @BeforeEach
    void setUp() {
        imports = mock(ImportPvRepository.class);
        pvs = mock(ProcesVerbalRepository.class);
        controle = new PvDejaImporteControle(imports, pvs);
    }

    @Test
    void premierDepotSansSignalement() {
        assertThat(controle.controler(contexte(importPv))).isEmpty();
        verify(imports).existsBySha256AndStatutNotAndIdNot("ab".repeat(32), StatutImport.ANNULE, null);
        verify(pvs).findByObjetElpAndAnneeUniversitaireAndSessionAndNumeroPv("AIIR2005", "2025-2026", (short) 1, "1");
    }

    @Test
    void memeFichierDejaDepose() {
        when(imports.existsBySha256AndStatutNotAndIdNot(anyString(), any(), any())).thenReturn(true);

        assertThat(controle.controler(contexte(importPv))).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.PV_DEJA_IMPORTE);
            assertThat(s.ligneFichier()).isNull();
            assertThat(s.message()).contains("SHA-256");
        });
    }

    @Test
    void memePvExisteDeja() {
        ProcesVerbal pv = ProcesVerbal.depuisDigitRound(7L, "2025-2026", "AIIR2005", (short) 1, "1", null);
        when(pvs.findByObjetElpAndAnneeUniversitaireAndSessionAndNumeroPv(anyString(), anyString(), anyShort(), anyString()))
                .thenReturn(Optional.of(pv));

        assertThat(controle.controler(contexte(importPv))).singleElement().satisfies(s ->
                assertThat(s.message()).isEqualTo("Le PV n° 1 de AIIR2005, 2025-2026, session 1 existe déjà (statut IMPORTE)"));
    }

    @Test
    void enTeteIncompletSansRechercheDePv() {
        ImportPv sansEntete = new ImportPv("PV.TXT", 1, "cd".repeat(32), "s", Instant.EPOCH);

        controle.controler(contexte(sansEntete));

        verifyNoInteractions(pvs);
    }
}
