package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * NUMERO_DUPLIQUE (BLOQUANT) : le meme numero d'etudiant sur plusieurs lignes.
 * Un signalement par numero, sur la premiere ligne ; la scolarite le leve en rattachant
 * chaque ligne a un etudiant (le numero rattache remplace le numero lu).
 */
@Component
@Order(50)
public class NumeroDupliqueControle implements ControleImport {

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.NUMERO_DUPLIQUE;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        Map<String, List<Integer>> lignesParNumero = new LinkedHashMap<>();
        for (LigneImport ligne : contexte.lignes()) {
            if (ligne.numeroEffectif() != null) {
                lignesParNumero.computeIfAbsent(ligne.numeroEffectif(), n -> new ArrayList<>())
                        .add(ligne.getLigneFichier());
            }
        }

        List<Signalement> signalements = new ArrayList<>();
        lignesParNumero.forEach((numero, lignes) -> {
            if (lignes.size() > 1) {
                signalements.add(Signalement.ligne(CodeAnomalie.NUMERO_DUPLIQUE, lignes.get(0),
                        "Le numéro %s apparaît sur %d lignes (%s)".formatted(numero, lignes.size(),
                                lignes.stream().map(String::valueOf).collect(Collectors.joining(", ")))));
            }
        });
        return signalements;
    }
}
