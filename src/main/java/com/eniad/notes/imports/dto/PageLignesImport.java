package com.eniad.notes.imports.dto;

import com.eniad.notes.imports.domain.LigneImport;
import org.springframework.data.domain.Page;

import java.util.List;

/** Schema PageLigneImport du contrat (PageInfo + content). */
public record PageLignesImport(int page, int size, long totalElements, int totalPages, List<LigneApercu> content) {

    public static PageLignesImport of(Page<LigneImport> page) {
        return new PageLignesImport(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                page.getContent().stream().map(LigneApercu::of).toList());
    }
}
