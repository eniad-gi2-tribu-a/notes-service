
package com.eniad.notes.pv.exception;

public class PvNotFoundException extends RuntimeException {

    public PvNotFoundException(Long id) {
        super("Aucun PV trouve avec l'identifiant : " + id);
    }
}
