
package com.eniad.notes.note.service;

import com.eniad.notes.note.domain.ModificationNote;
import com.eniad.notes.note.dto.ModificationNoteRequest;
import com.eniad.notes.note.dto.HistoriqueModificationDTO;
import com.eniad.notes.note.repository.ModificationNoteRepository;
import com.eniad.notes.pv.domain.Note;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.repository.NoteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final ModificationNoteRepository modificationRepository;

    public NoteService(
            NoteRepository noteRepository,
            ModificationNoteRepository modificationRepository) {

        this.noteRepository = noteRepository;
        this.modificationRepository = modificationRepository;
    }

    // Modifier une note et enregistrer son historique
    @Transactional
    public void modifierNote(Long noteId, ModificationNoteRequest request) {

        // 1. Vérifier la nouvelle note
        BigDecimal nouvelleNote = request.getNouvelleNote();

        if (nouvelleNote == null
                || nouvelleNote.compareTo(BigDecimal.ZERO) < 0
                || nouvelleNote.compareTo(BigDecimal.valueOf(20)) > 0) {

            throw new IllegalArgumentException(
                    "La note doit être comprise entre 0 et 20");
        }

        // 2. Vérifier le motif
        if (request.getMotif() == null || request.getMotif().isBlank()) {
            throw new IllegalArgumentException("Le motif est obligatoire");
        }

        // 3. Récupérer la note existante
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Note introuvable"));

        // 4. Récupérer le PV associé
        ProcesVerbal pv = note.getLigne().getPv();

        // 5. Vérifier si le PV autorise la modification
        if (pv.isVerrouille()
                || pv.getStatut().name().equals("PUBLIE")
                || pv.getStatut().name().equals("DEFINITIF")) {

            throw new IllegalArgumentException(
                    "Impossible de modifier une note : le PV est verrouillé ou définitif");
        }

        // 6. Récupérer l'ancienne note
        BigDecimal ancienneNote = note.getValeur();

        if (ancienneNote == null) {
            throw new IllegalArgumentException(
                    "La note actuelle n'est pas renseignée");
        }

        // 7. Éviter une modification inutile
        if (ancienneNote.compareTo(nouvelleNote) == 0) {
            return;
        }

        // 8. Modifier la vraie note
        note.modifierValeur(nouvelleNote);

        // 9. Enregistrer l'historique
        ModificationNote historique = new ModificationNote();

        historique.setNoteId(noteId);
        historique.setPvId(pv.getId());
        historique.setAncienneNote(ancienneNote);
        historique.setNouvelleNote(nouvelleNote);
        historique.setMotif(request.getMotif());
        historique.setAuteur(request.getAuteur());
        historique.setOrigine(request.getOrigine());
        historique.setReclamationId(request.getReclamationId());

        modificationRepository.save(historique);

        // 10. Incrémenter la révision du PV
        pv.enregistrerModificationNote();
    }

    // Consulter l'historique d'une note
    @Transactional(readOnly = true)
    public List<HistoriqueModificationDTO> consulterHistorique(Long noteId) {

        return modificationRepository
                .findByNoteIdOrderByDateEnregistrementDesc(noteId)
                .stream()
                .map(m -> new HistoriqueModificationDTO(
                        m.getId(),
                        m.getAncienneNote(),
                        m.getNouvelleNote(),
                        m.getMotif(),
                        m.getAuteur(),
                        m.getDateEnregistrement()
                ))
                .toList();
    }
}
