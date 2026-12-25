package com.eniad.notes.note.service;

import com.eniad.notes.note.domain.ModificationNote;
import com.eniad.notes.note.dto.HistoriqueModificationDTO;
import com.eniad.notes.note.dto.ModificationNoteRequest;
import com.eniad.notes.note.repository.ModificationNoteRepository;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.Note;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.repository.NoteRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final ModificationNoteRepository modificationNoteRepository;

    public NoteService(
            NoteRepository noteRepository,
            ModificationNoteRepository modificationNoteRepository) {

        this.noteRepository = noteRepository;
        this.modificationNoteRepository = modificationNoteRepository;
    }

    /**
     * Modifie une note et conserve son historique.
     *
     * La revision du PV est incrementee par Note.modifierValeur().
     * Il ne faut surtout pas l'incrementer une deuxieme fois ici.
     */
    @Transactional
    public void modifierNote(
            Long noteId,
            ModificationNoteRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "La demande de modification est obligatoire."
            );
        }

        if (request.getNouvelleNote() == null) {
            throw new IllegalArgumentException(
                    "La nouvelle note est obligatoire."
            );
        }

        if (request.getAuteur() == null
                || request.getAuteur().isBlank()) {
            throw new IllegalArgumentException(
                    "L'auteur de la modification est obligatoire."
            );
        }

        if (request.getMotif() == null
                || request.getMotif().isBlank()) {
            throw new IllegalArgumentException(
                    "Le motif de la modification est obligatoire."
            );
        }

        // 1. Recuperer la note existante.
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Note introuvable : " + noteId
                ));

        // 2. Recuperer la ligne et le PV associes.
        LignePv ligne = note.getLigne();
        ProcesVerbal pv = ligne.getPv();

        // 3. Verifier que le PV transmis correspond a la note.
        if (request.getPvId() == null
                || !request.getPvId().equals(pv.getId())) {

            throw new IllegalArgumentException(
                    "Le PV transmis ne correspond pas au PV de cette note."
            );
        }

        // 4. Verifier que le PV autorise les modifications.
        if (pv.isVerrouille()) {
            throw new IllegalStateException(
                    "Impossible de modifier une note : le PV est verrouille."
            );
        }

        if (pv.getStatut() == StatutPv.PUBLIE
                || pv.getStatut() == StatutPv.DEFINITIF) {

            throw new IllegalStateException(
                    "Impossible de modifier une note d'un PV publie ou definitif."
            );
        }

        // 5. Recuperer les anciennes informations depuis la base.
        BigDecimal ancienneNote = note.getValeur();

        if (ancienneNote == null) {
            throw new IllegalStateException(
                    "Impossible de modifier une note dont l'ancienne valeur est nulle."
            );
        }

        String ancienResultat = note.getResultatCalcule();
        BigDecimal ancienneMoyenne = ligne.getMoyenneRecalculee();

        // 6. Modifier la note.
        // Cette methode incremente deja revisionNotes si la valeur change.
        boolean modifiee = note.modifierValeur(
                request.getNouvelleNote()
        );

        // Ne pas creer d'historique si la valeur n'a pas change.
        if (!modifiee) {
            return;
        }

        // 7. Creer la trace historique F15.
        ModificationNote historique = new ModificationNote();

        historique.setEventId(UUID.randomUUID());
        historique.setNoteId(note.getId());
        historique.setPvId(pv.getId());

        historique.setAnneeUniversitaire(
                pv.getAnneeUniversitaire()
        );

        historique.setSemestre(
                pv.getSemestreCode()
        );

        historique.setNumero(
                pv.getNumeroPv()
        );

        historique.setElementCode(
                note.getElementCode()
        );

        historique.setAncienneNote(ancienneNote);
        historique.setNouvelleNote(note.getValeur());

        historique.setOrigine(request.getOrigine());
        historique.setReclamationId(request.getReclamationId());

        historique.setAuteur(request.getAuteur().trim());
        historique.setMotif(request.getMotif().trim());

        historique.setResultatModule(ancienResultat);
        historique.setMoyenneSemestre(ancienneMoyenne);

        historique.setOccurredAt(Instant.now());

        // 8. Enregistrer l'historique dans la meme transaction.
        modificationNoteRepository.save(historique);
    }

    /**
     * Retourne l'historique des modifications d'une note.
     */
    @Transactional(readOnly = true)
    public List<HistoriqueModificationDTO> consulterHistorique(
            Long noteId) {

        if (!noteRepository.existsById(noteId)) {
            throw new EntityNotFoundException(
                    "Note introuvable : " + noteId
            );
        }

        return modificationNoteRepository
                .findByNoteIdOrderByDateEnregistrementDesc(noteId)
                .stream()
                .map(historique -> new HistoriqueModificationDTO(
                        historique.getId(),
                        historique.getAncienneNote(),
                        historique.getNouvelleNote(),
                        historique.getMotif(),
                        historique.getAuteur(),
                        historique.getDateEnregistrement()
                ))
                .toList();
    }
}