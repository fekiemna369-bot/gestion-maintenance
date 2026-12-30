# Gestion de maintenance

Application web Java 21, Jakarta Servlet 6, JDBC et MySQL 8 ou MariaDB 10.2+ (XAMPP). Les modules couvrent les utilisateurs, équipements, techniciens, demandes, optimisation, planning, statistiques et notifications.

## Démarrage local

1. Installer Java et Maven. L’application cible Java 21 ou une version compatible plus récente.
2. Importer `gestion_maintenance.sql` dans MySQL Workbench ou phpMyAdmin (XAMPP/MariaDB) sur une base neuve. Ce script crée les tables et compétences. Sur une base existante, appliquer `scripts/upgrade_journal.sql` à la place.
3. Pour la configuration locale fournie, le dossier portable Tomcat 10.1.63 se trouve dans `local-tools`. Il est téléchargé séparément et exclu de Git.
4. Lancer `scripts/run-local.ps1` depuis PowerShell à la racine du projet. Il construit l’application, demande le compte MySQL, ajoute des comptes de démonstration sans supprimer les données, déploie le WAR et démarre Tomcat.

   ```powershell
   Set-ExecutionPolicy -Scope Process Bypass
   .\scripts\run-local.ps1              # demande le port (Entrée = 3306)
   .\scripts\run-local.ps1 -DbPort 3307 # MariaDB XAMPP sur le port 3307
   ```

   Le script cherche Maven dans le `PATH` ; sinon définir `$env:MAVEN_CMD` vers `mvn.cmd`. Si `DB_URL` est déjà défini, il est utilisé tel quel.

   Après le démarrage, ouvrir [la page de connexion](http://localhost:8080/maintenance/login). Les comptes de démonstration sont `mehdi.local@example.test` (responsable), `rania.local@example.test`, `anis.local@example.test`, `sarra.local@example.test` (demandeurs), et `samir.local@example.test`, `hela.local@example.test`, `walid.local@example.test` (techniciens). Le mot de passe commun est celui saisi par le script.

Les comptes de démonstration partagent le mot de passe local choisi au lancement. Utilisez un mot de passe temporaire pour vos essais.

Pour importer le schéma depuis MySQL Workbench, choisir **File → Run SQL Script**, sélectionner `gestion_maintenance.sql`, puis exécuter le script. Ne le relancez pas sur une base qui contient déjà les tables.

Si vous préférez déployer à la main, construire le WAR puis le copier dans le dossier `webapps` de Tomcat.


## Variables de connexion

L’application lit `DB_URL`, `DB_USER` et `DB_PASSWORD`. Le script local définit une URL vers `gestion_maintenance` sur le port choisi. Chaque membre peut garder son propre serveur (MySQL sur 3306, MariaDB XAMPP sur 3307) : seule l’URL change, aucun port n’est à modifier dans le code. Exemple : `$env:DB_URL = "jdbc:mysql://localhost:3307/gestion_maintenance?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"`. Si vous démarrez Tomcat manuellement, définir ces variables dans le terminal qui lance Tomcat.

Les variables doivent être accessibles au processus Tomcat. Un service Windows peut utiliser un environnement différent du terminal. Les valeurs par défaut de connexion se trouvent dans `maintenance.config.DBConnection`.

## Notifications par courriel

Configurer `MAINTENANCE_SMTP_HOST` et `MAINTENANCE_SMTP_FROM` dans l’environnement de Tomcat. Les variables facultatives sont `MAINTENANCE_SMTP_PORT` (587), `MAINTENANCE_SMTP_STARTTLS` (true), `MAINTENANCE_SMTP_USER` et `MAINTENANCE_SMTP_PASSWORD`.

Les événements de création, d’affectation et de fin génèrent des lignes dans `NOTIFICATIONS`. Le worker traite les lignes en attente. Après correction d’un problème d’envoi, les lignes en échec peuvent être remises en attente.

## Parcours de vérification

- Demandeur : déclarer une panne, modifier une demande ouverte et consulter son suivi.
- Responsable : affecter une demande manuellement ou comparer les méthodes d’optimisation, enregistrer puis valider un brouillon. Consulter le planning et les statistiques.
- Technicien : démarrer une intervention affectée et la terminer avec un compte rendu.
- Vérifier les notifications et, avec un serveur SMTP configuré, la réception des courriels.

`mvn test` exécute les tests unitaires et les tests de workflow sur une base H2 temporaire. La validation complète nécessite aussi MySQL et Tomcat.
