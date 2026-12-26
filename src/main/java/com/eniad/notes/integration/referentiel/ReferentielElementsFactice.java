package com.eniad.notes.integration.referentiel;

import com.eniad.notes.integration.referentiel.ElementReferentiel.Nature;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Referentiel factice, en attendant le client Feign vers referentiel-service.
 * Contient les elements du semestre S2 AIIR du fichier d'exemple ; coefficients tous a 1.
 * A remplacer par une implementation qui appelle GET /api/referentiel/elements/{code}.
 */
@Component
public class ReferentielElementsFactice implements ReferentielElements {

    private static final Map<String, ElementReferentiel> ELEMENTS = Stream.of(
                    module("AIIR2105", "ADM SYS"),
                    module("AIIR2205", "INT RES"),
                    module("AIIR2305", "ING BDA"),
                    module("AIIR2405", "ING PROMPT"),
                    module("AIIR2505", "RECH OPER"),
                    module("AIIR2605", "LTC 2"),
                    element("AIIR2615", "Français", "AIIR2605"),
                    element("AIIR2625", "Anglais", "AIIR2605"),
                    module("AIIR2705", "ANL DON"),
                    module("AIIR2805", "PROG SHELL"))
            .collect(Collectors.toUnmodifiableMap(ElementReferentiel::code, Function.identity()));

    @Override
    public Optional<ElementReferentiel> trouver(String code) {
        return Optional.ofNullable(ELEMENTS.get(code));
    }

    private static ElementReferentiel module(String code, String libelle) {
        return new ElementReferentiel(code, libelle, Nature.MODULE, null, BigDecimal.ONE);
    }

    private static ElementReferentiel element(String code, String libelle, String module) {
        return new ElementReferentiel(code, libelle, Nature.ELEMENT, module, BigDecimal.ONE);
    }
}
