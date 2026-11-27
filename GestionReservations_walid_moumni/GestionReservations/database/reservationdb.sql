-- MySQL 8 / InnoDB. Script non destructif : aucune table supprimée.
CREATE DATABASE IF NOT EXISTS reservationdb CHARACTER SET utf8mb4;
USE reservationdb;
CREATE TABLE IF NOT EXISTS utilisateur (
 id INT AUTO_INCREMENT PRIMARY KEY,
 nom VARCHAR(120) NOT NULL,
 email VARCHAR(190) NOT NULL UNIQUE,
 motDePasse VARCHAR(255) NOT NULL,
 role ENUM('ADMIN','USER') NOT NULL DEFAULT 'USER'
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS salle (
 id INT AUTO_INCREMENT PRIMARY KEY,
 nom VARCHAR(120) NOT NULL UNIQUE,
 type VARCHAR(100) NOT NULL,
 capacite INT NOT NULL CHECK (capacite > 0),
 disponible BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS reservation (
 id INT AUTO_INCREMENT PRIMARY KEY,
 idUtilisateur INT NOT NULL,
 idSalle INT NOT NULL,
 `date` DATE NOT NULL,
 heureDebut TIME NOT NULL,
 heureFin TIME NOT NULL,
 motif VARCHAR(255) NOT NULL,
 statut ENUM('CONFIRMEE','ANNULEE') NOT NULL DEFAULT 'CONFIRMEE',
 FOREIGN KEY (idUtilisateur) REFERENCES utilisateur(id) ON DELETE RESTRICT,
 FOREIGN KEY (idSalle) REFERENCES salle(id) ON DELETE RESTRICT,
 CHECK (heureDebut < heureFin),
 INDEX idx_creneau (idSalle, `date`, statut, heureDebut, heureFin)
) ENGINE=InnoDB;
-- Les comptes existants ne sont pas modifiés. Comptes de démonstration uniquement.
INSERT INTO utilisateur(nom,email,motDePasse,role)
SELECT 'Administrateur','admin@reserva.test','$2a$10$6nubDjyh50GhMcHlDxc1Eu6237plf9Dn0wi.XOpbv66oHYz755cie','ADMIN' WHERE NOT EXISTS (SELECT 1 FROM utilisateur WHERE email='admin@reserva.test');
INSERT INTO utilisateur(nom,email,motDePasse,role) SELECT 'Utilisateur Demo','user@reserva.test','$2a$10$xBvDTIkaCvnAuQRje05/5eRJAGfN40YRgacRiCKGqIxUahN3oKtYe','USER' WHERE NOT EXISTS (SELECT 1 FROM utilisateur WHERE email='user@reserva.test');
INSERT INTO utilisateur(nom,email,motDePasse,role) SELECT 'Utilisateur Test','test@reserva.test','$2a$10$50.5H6eZUss1XXZH/uqCSuptqCplpDKEeV76R4vZxAfcCixeEV9aa','USER' WHERE NOT EXISTS (SELECT 1 FROM utilisateur WHERE email='test@reserva.test');
INSERT INTO salle(nom,type,capacite,disponible) SELECT 'Salle A','Cours',40,TRUE WHERE NOT EXISTS (SELECT 1 FROM salle WHERE nom='Salle A');
INSERT INTO salle(nom,type,capacite,disponible) SELECT 'Salle B','Réunion',12,TRUE WHERE NOT EXISTS (SELECT 1 FROM salle WHERE nom='Salle B');
INSERT INTO salle(nom,type,capacite,disponible) SELECT 'Labo Info','Informatique',25,FALSE WHERE NOT EXISTS (SELECT 1 FROM salle WHERE nom='Labo Info');
