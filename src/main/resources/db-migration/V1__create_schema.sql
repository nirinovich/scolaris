-- V1__create_schema.sql
CREATE TABLE utilisateurs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nom TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    motDePasseHash TEXT NOT NULL,
    role TEXT NOT NULL CHECK(role IN ('ADMIN', 'ENSEIGNANT')),
    actif INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE annees_scolaires (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    libelle TEXT NOT NULL,
    dateDebut TEXT NOT NULL,
    dateFin TEXT NOT NULL,
    active INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE periodes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    anneeScolaireId INTEGER NOT NULL,
    libelle TEXT NOT NULL,
    type TEXT NOT NULL CHECK(type IN ('TRIMESTRE', 'SEMESTRE')),
    ordre INTEGER NOT NULL,
    FOREIGN KEY (anneeScolaireId) REFERENCES annees_scolaires(id)
);

CREATE TABLE classes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    libelle TEXT NOT NULL,
    niveau TEXT NOT NULL
);

CREATE TABLE eleves (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nom TEXT NOT NULL,
    prenom TEXT NOT NULL,
    dateNaissance TEXT NOT NULL,
    actif INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE inscriptions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    eleveId INTEGER NOT NULL,
    classeId INTEGER NOT NULL,
    anneeScolaireId INTEGER NOT NULL,
    dateInscription TEXT NOT NULL,
    actif INTEGER NOT NULL DEFAULT 1,
    FOREIGN KEY (eleveId) REFERENCES eleves(id),
    FOREIGN KEY (classeId) REFERENCES classes(id),
    FOREIGN KEY (anneeScolaireId) REFERENCES annees_scolaires(id)
);

CREATE TABLE matieres (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    libelle TEXT NOT NULL,
    coefficient REAL NOT NULL
);

CREATE TABLE notes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    inscriptionId INTEGER NOT NULL,
    matiereId INTEGER NOT NULL,
    periodeId INTEGER NOT NULL,
    valeur REAL NOT NULL,
    FOREIGN KEY (inscriptionId) REFERENCES inscriptions(id),
    FOREIGN KEY (matiereId) REFERENCES matieres(id),
    FOREIGN KEY (periodeId) REFERENCES periodes(id)
);

CREATE TABLE plans_scolarite (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    libelle TEXT NOT NULL,
    montant REAL NOT NULL
);

CREATE TABLE echeances (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    planId INTEGER NOT NULL,
    dateEcheance TEXT NOT NULL,
    montant REAL NOT NULL,
    FOREIGN KEY (planId) REFERENCES plans_scolarite(id)
);

CREATE TABLE versements (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    inscriptionId INTEGER NOT NULL,
    echeanceId INTEGER NOT NULL,
    dateVersement TEXT NOT NULL,
    montant REAL NOT NULL,
    FOREIGN KEY (inscriptionId) REFERENCES inscriptions(id),
    FOREIGN KEY (echeanceId) REFERENCES echeances(id)
);

-- Indexes
CREATE INDEX idx_utilisateurs_email ON utilisateurs(email);
CREATE INDEX idx_eleves_nom_prenom ON eleves(nom, prenom);
CREATE INDEX idx_inscriptions_eleve ON inscriptions(eleveId);
CREATE INDEX idx_notes_inscription ON notes(inscriptionId);
CREATE INDEX idx_versements_inscription ON versements(inscriptionId);
