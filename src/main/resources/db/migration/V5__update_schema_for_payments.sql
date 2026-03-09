-- V5__update_schema_for_payments.sql
-- Update plans_scolarite: add inscriptionId, statut, noteExoneration
ALTER TABLE plans_scolarite ADD COLUMN inscriptionId INTEGER REFERENCES inscriptions(id);
ALTER TABLE plans_scolarite ADD COLUMN statut TEXT NOT NULL DEFAULT 'ACTIF' CHECK(statut IN ('ACTIF', 'EXONERE'));
ALTER TABLE plans_scolarite ADD COLUMN noteExoneration TEXT;

-- Update echeances: add statut
ALTER TABLE echeances ADD COLUMN statut TEXT NOT NULL DEFAULT 'EN_ATTENTE' CHECK(statut IN ('EN_ATTENTE', 'PAYE', 'PARTIEL', 'EN_RETARD'));

-- Update versements: add methodePaiement, drop inscriptionId dependency (use echeance → plan → inscription)
ALTER TABLE versements ADD COLUMN methodePaiement TEXT NOT NULL DEFAULT 'ESPECES' CHECK(methodePaiement IN ('ESPECES', 'CHEQUE', 'VIREMENT', 'MOBILE'));

-- Indexes for payment queries
CREATE INDEX IF NOT EXISTS idx_plans_inscription ON plans_scolarite(inscriptionId);
CREATE INDEX IF NOT EXISTS idx_echeances_plan ON echeances(planId);
CREATE INDEX IF NOT EXISTS idx_versements_echeance ON versements(echeanceId);
