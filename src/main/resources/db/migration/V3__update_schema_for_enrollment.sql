-- V3__update_schema_for_enrollment.sql
-- Add missing columns to eleves
ALTER TABLE eleves ADD COLUMN genre TEXT NOT NULL DEFAULT 'M' CHECK(genre IN ('M', 'F', 'Autre'));
ALTER TABLE eleves ADD COLUMN tuteurNom TEXT NOT NULL DEFAULT '';
ALTER TABLE eleves ADD COLUMN tuteurContact TEXT NOT NULL DEFAULT '';
ALTER TABLE eleves ADD COLUMN statut TEXT NOT NULL DEFAULT 'ACTIF' CHECK(statut IN ('ACTIF', 'ARCHIVE', 'DIPLOME'));

-- Add missing columns to classes
ALTER TABLE classes ADD COLUMN anneeScolaireId INTEGER REFERENCES annees_scolaires(id);

-- Add missing columns to inscriptions
ALTER TABLE inscriptions ADD COLUMN dateTransfert TEXT;

-- Add missing columns to matieres
ALTER TABLE matieres ADD COLUMN classeId INTEGER REFERENCES classes(id);
ALTER TABLE matieres ADD COLUMN enseignantId INTEGER REFERENCES utilisateurs(id);
