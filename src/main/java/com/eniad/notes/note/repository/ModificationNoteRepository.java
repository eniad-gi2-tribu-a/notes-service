package com.eniad.notes.note.repository;

import com.eniad.notes.note.domain.ModificationNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModificationNoteRepository
        extends JpaRepository<ModificationNote, Long> {

    List<ModificationNote> findByNoteIdOrderByDateEnregistrementDesc(Long noteId);
}