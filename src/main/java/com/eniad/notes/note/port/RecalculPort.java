
package com.eniad.notes.note.port;

import com.eniad.notes.note.dto.ResultatDeliberationDTO;
public interface RecalculPort {

    ResultatDeliberationDTO recalculer(Long etudiantId);
}
