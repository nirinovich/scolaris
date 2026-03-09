-- V4__update_schema_for_grades.sql
-- Add missing columns to notes for grade tracking
ALTER TABLE notes ADD COLUMN auteurId INTEGER REFERENCES utilisateurs(id);
ALTER TABLE notes ADD COLUMN createdAt TEXT NOT NULL DEFAULT (datetime('now'));
ALTER TABLE notes ADD COLUMN updatedAt TEXT NOT NULL DEFAULT (datetime('now'));

-- Index for faster grade lookups
CREATE INDEX IF NOT EXISTS idx_notes_matiere ON notes(matiereId);
CREATE INDEX IF NOT EXISTS idx_notes_periode ON notes(periodeId);
CREATE INDEX IF NOT EXISTS idx_matieres_classe ON matieres(classeId);
