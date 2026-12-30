-- Database schema for equipment maintenance management
-- Target: MySQL 8.0.16+ or MariaDB 10.2+ (enforced CHECK constraints, utf8mb4_unicode_ci)

CREATE DATABASE IF NOT EXISTS gestion_maintenance
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE gestion_maintenance;

CREATE TABLE UTILISATEURS (
  utilisateur_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL,
  prenom VARCHAR(100) NOT NULL,
  email VARCHAR(255) NOT NULL UNIQUE,
  mot_de_passe_hash VARCHAR(255) NOT NULL,
  role ENUM('requester', 'technician', 'maintenance_manager') NOT NULL,
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE TECHNICIENS (
  technicien_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  utilisateur_id INT UNSIGNED NOT NULL UNIQUE,
  capacite_journaliere_heures DECIMAL(4,2) NOT NULL DEFAULT 8.00,
  CONSTRAINT chk_technicien_capacite
    CHECK (capacite_journaliere_heures > 0 AND capacite_journaliere_heures <= 8),
  CONSTRAINT fk_techniciens_utilisateurs
    FOREIGN KEY (utilisateur_id) REFERENCES UTILISATEURS(utilisateur_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE COMPETENCES (
  competence_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE TECHNICIEN_COMPETENCES (
  technicien_id INT UNSIGNED NOT NULL,
  competence_id INT UNSIGNED NOT NULL,
  PRIMARY KEY (technicien_id, competence_id),
  CONSTRAINT fk_tc_techniciens
    FOREIGN KEY (technicien_id) REFERENCES TECHNICIENS(technicien_id)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_tc_competences
    FOREIGN KEY (competence_id) REFERENCES COMPETENCES(competence_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE INDISPONIBILITES (
  indisponibilite_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  technicien_id INT UNSIGNED NOT NULL,
  date_indisponible DATE NOT NULL,
  motif VARCHAR(100) NOT NULL,
  CONSTRAINT uq_indisponibilite_technicien_date
    UNIQUE (technicien_id, date_indisponible),
  CONSTRAINT fk_indisponibilites_techniciens
    FOREIGN KEY (technicien_id) REFERENCES TECHNICIENS(technicien_id)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE EQUIPEMENTS (
  equipement_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  designation VARCHAR(150) NOT NULL,
  lieu VARCHAR(150) NOT NULL,
  actif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE DEMANDES (
  demande_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  demandeur_id INT UNSIGNED NOT NULL,
  equipement_id INT UNSIGNED NOT NULL,
  competence_id INT UNSIGNED NOT NULL,
  description TEXT NOT NULL,
  priorite ENUM('critical', 'high', 'normal', 'low') NOT NULL,
  duree_estimee_heures DECIMAL(4,2) NOT NULL,
  statut ENUM('open', 'assigned', 'in_progress', 'completed', 'cancelled')
    NOT NULL DEFAULT 'open',
  date_signalement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_demande_duree_estimee
    CHECK (duree_estimee_heures >= 1 AND duree_estimee_heures <= 8),
  CONSTRAINT fk_demandes_demandeurs
    FOREIGN KEY (demandeur_id) REFERENCES UTILISATEURS(utilisateur_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_demandes_equipements
    FOREIGN KEY (equipement_id) REFERENCES EQUIPEMENTS(equipement_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_demandes_competences
    FOREIGN KEY (competence_id) REFERENCES COMPETENCES(competence_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  INDEX idx_demandes_statut_priorite_date (statut, priorite, date_signalement)
) ENGINE=InnoDB;

CREATE TABLE PLANIFICATIONS (
  planification_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  responsable_id INT UNSIGNED NOT NULL,
  date_planifiee DATE NOT NULL,
  statut ENUM('proposed', 'validated', 'cancelled') NOT NULL DEFAULT 'proposed',
  score_total DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  date_validation DATETIME NULL,
  CONSTRAINT fk_planifications_responsables
    FOREIGN KEY (responsable_id) REFERENCES UTILISATEURS(utilisateur_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE AFFECTATIONS (
  affectation_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  planification_id INT UNSIGNED NOT NULL,
  demande_id INT UNSIGNED NOT NULL,
  technicien_id INT UNSIGNED NOT NULL,
  date_intervention_prevue DATE NOT NULL,
  heure_debut_prevue TIME NULL,
  heure_fin_prevue TIME NULL,
  duree_estimee_heures DECIMAL(4,2) NOT NULL,
  score_demande DECIMAL(10,2) NOT NULL,
  statut ENUM('proposed', 'validated', 'rejected', 'superseded')
    NOT NULL DEFAULT 'proposed',
  CONSTRAINT uq_affectation_demande_planification
    UNIQUE (planification_id, demande_id),
  CONSTRAINT chk_affectation_duree
    CHECK (duree_estimee_heures >= 1 AND duree_estimee_heures <= 8),
  CONSTRAINT chk_affectation_heures
    CHECK (
      (heure_debut_prevue IS NULL AND heure_fin_prevue IS NULL)
      OR (heure_debut_prevue IS NOT NULL AND heure_fin_prevue IS NOT NULL
          AND heure_fin_prevue > heure_debut_prevue)
    ),
  CONSTRAINT fk_affectations_planifications
    FOREIGN KEY (planification_id) REFERENCES PLANIFICATIONS(planification_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_affectations_demandes
    FOREIGN KEY (demande_id) REFERENCES DEMANDES(demande_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_affectations_techniciens
    FOREIGN KEY (technicien_id) REFERENCES TECHNICIENS(technicien_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  INDEX idx_affectations_technicien_date (technicien_id, date_intervention_prevue, statut)
) ENGINE=InnoDB;

CREATE TABLE INTERVENTIONS (
  intervention_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  affectation_id INT UNSIGNED NOT NULL UNIQUE,
  date_debut_reelle DATETIME NULL,
  date_fin_reelle DATETIME NULL,
  duree_reelle_heures DECIMAL(5,2) NULL,
  cause_panne TEXT NULL,
  action_realisee TEXT NULL,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_intervention_duree_reelle
    CHECK (duree_reelle_heures IS NULL OR duree_reelle_heures > 0),
  CONSTRAINT chk_intervention_dates
    CHECK (date_fin_reelle IS NULL OR date_debut_reelle IS NULL
           OR date_fin_reelle >= date_debut_reelle),
  CONSTRAINT fk_interventions_affectations
    FOREIGN KEY (affectation_id) REFERENCES AFFECTATIONS(affectation_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE NOTIFICATIONS (
  notification_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  utilisateur_id INT UNSIGNED NOT NULL,
  demande_id INT UNSIGNED NULL,
  affectation_id INT UNSIGNED NULL,
  type VARCHAR(40) NOT NULL,
  message TEXT NOT NULL,
  statut_envoi ENUM('pending', 'sent', 'failed') NOT NULL DEFAULT 'pending',
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  date_envoi DATETIME NULL,
  CONSTRAINT fk_notifications_utilisateurs
    FOREIGN KEY (utilisateur_id) REFERENCES UTILISATEURS(utilisateur_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_notifications_demandes
    FOREIGN KEY (demande_id) REFERENCES DEMANDES(demande_id)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_notifications_affectations
    FOREIGN KEY (affectation_id) REFERENCES AFFECTATIONS(affectation_id)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE JOURNAL_ACTIONS (
  journal_id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  utilisateur_id INT UNSIGNED NOT NULL,
  action VARCHAR(50) NOT NULL,
  demande_id INT UNSIGNED NULL,
  details VARCHAR(500) NOT NULL,
  date_action DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_journal_utilisateurs FOREIGN KEY (utilisateur_id)
    REFERENCES UTILISATEURS(utilisateur_id) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_journal_demandes FOREIGN KEY (demande_id)
    REFERENCES DEMANDES(demande_id) ON UPDATE CASCADE ON DELETE SET NULL,
  INDEX idx_journal_utilisateur_date (utilisateur_id,date_action)
) ENGINE=InnoDB;

-- Seed the competency values used by requests and technician skills.
INSERT INTO COMPETENCES (nom) VALUES ('reseau'), ('materiel'), ('logiciel');
