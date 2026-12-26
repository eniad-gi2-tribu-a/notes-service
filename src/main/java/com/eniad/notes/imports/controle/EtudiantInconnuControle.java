package com.eniad.notes.imports.controle;

import com.eniad.notes.etudiant.EtudiantConnuRepository;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * ETUDIANT_INCONNU (BLOQUANT) : numero absent de EtudiantConnu, ou pas de numero.
 * Le numero retenu est celui du rattachement s'il existe, sinon celui lu dans le fichier.
 */
@Component
@Order(20)
public class EtudiantInconnuControle implements ControleImport {

    private final EtudiantConnuRepository etudiants;

    public EtudiantInconnuControle(EtudiantConnuRepository etudiants) {
        this.etudiants = etudiants;
    }

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.ETUDIANT_INCONNU;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        List<String> numeros = contexte.lignes().stream()
                .map(LigneImport::numeroEffectif)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Set<String> connus = numeros.isEmpty() ? Set.of() : etudiants.numerosConnus(numeros);

        List<Signalement> signalements = new ArrayList<>();
        for (LigneImport ligne : contexte.lignes()) {
            String numero = ligne.numeroEffectif();
            if (numero == null) {
                signalements.add(Signalement.ligne(CodeAnomalie.ETUDIANT_INCONNU, ligne.getLigneFichier(),
                        "Numéro d'étudiant absent"));
            } else if (!connus.contains(numero)) {
                signalements.add(Signalement.ligne(CodeAnomalie.ETUDIANT_INCONNU, ligne.getLigneFichier(),
                        "Le numéro %s ne correspond à aucun étudiant admis".formatted(numero)));
            }
        }
        return signalements;
    }
}
