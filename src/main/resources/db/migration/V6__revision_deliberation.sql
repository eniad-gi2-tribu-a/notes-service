
ALTER TABLE proces_verbal
    ADD COLUMN revision_notes BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN revision_deliberee BIGINT NOT NULL DEFAULT 0;

ALTER TABLE proces_verbal
    ADD CONSTRAINT ck_pv_revisions
    CHECK (
        revision_notes >= 0
        AND revision_deliberee >= 0
        AND revision_deliberee <= revision_notes
    );
