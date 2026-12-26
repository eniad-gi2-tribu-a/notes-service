package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.StatutImport;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * PV_DEJA_IMPORTE (BLOQUANT) :
 * <ul>
 *   <li>le meme fichier (SHA-256) est deja dans un autre import non annule ;</li>
 *   <li>le meme PV (objet ELP, annee, session, numero) existe deja.</li>
 * </ul>
 * Relance a la validation : l'autre import a pu etre annule ou valide depuis le depot.
 */
@Component
@Order(60)
public class PvDejaImporteControle implements ControleImport {

    private final ImportPvRepository imports;
    private final ProcesVerbalRepository pvs;

    public PvDejaImporteControle(ImportPvRepository imports, ProcesVerbalRepository pvs) {
        this.imports = imports;
        this.pvs = pvs;
    }

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.PV_DEJA_IMPORTE;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        ImportPv importPv = contexte.importPv();
        List<Signalement> signalements = new ArrayList<>();
        if (imports.existsBySha256AndStatutNotAndIdNot(importPv.getSha256(), StatutImport.ANNULE, importPv.getId())) {
            signalements.add(Signalement.fichier(CodeAnomalie.PV_DEJA_IMPORTE,
                    "Ce fichier a déjà été déposé (même empreinte SHA-256) dans un autre import"));
        }
        if (enteteComplet(importPv)) {
            pvs.findByObjetElpAndAnneeUniversitaireAndSessionAndNumeroPv(importPv.getObjetElp(),
                            importPv.getAnneeUniversitaire(), importPv.getSession(), importPv.getNumeroPv())
                    .ifPresent(pv -> signalements.add(Signalement.fichier(CodeAnomalie.PV_DEJA_IMPORTE,
                            "Le PV n° %s de %s, %s, session %d existe déjà (statut %s)".formatted(
                                    pv.getNumeroPv(), pv.getObjetElp(), pv.getAnneeUniversitaire(),
                                    pv.getSession(), pv.getStatut()))));
        }
        return signalements;
    }

    private static boolean enteteComplet(ImportPv i) {
        return i.getObjetElp() != null && i.getAnneeUniversitaire() != null && i.getSession() != null
                && i.getNumeroPv() != null;
    }
}
