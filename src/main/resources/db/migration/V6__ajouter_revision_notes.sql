-- F15 : compteur des modifications de notes du PV

ALTER TABLE proces_verbal
ADD COLUMN revision_notes BIGINT NOT NULL DEFAULT 0;