USE gestion_maintenance;

CREATE TABLE IF NOT EXISTS JOURNAL_ACTIONS (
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
