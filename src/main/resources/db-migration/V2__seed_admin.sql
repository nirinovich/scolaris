-- V2__seed_admin.sql
INSERT INTO utilisateurs (nom, email, motDePasseHash, role, actif)
VALUES ('Administrateur', 'admin@scolaris.local', '$2a$12$Sbt1We70doQ3T/8NdMTJj.U67BH6GK/72L0BHy0dwSn.fDHYzcKEW', 'ADMIN', 1);
-- Password: Admin@1234
