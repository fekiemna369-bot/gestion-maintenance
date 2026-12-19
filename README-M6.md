# M6 — Planning, statistiques, notifications

Module Java 21, Jakarta Servlet 6, JDBC et MySQL 8. Organisation model / dao / service / controller, pages HTML, CSS et JavaScript.

## Fonctionnement

- planning.html affiche les affectations validées par jour, la charge et les indisponibilités.
- dashboard.html présente les indicateurs globaux et les répartitions.
- GET /api/planning?date=2026-11-16 renvoie les entrées du jour.
- GET /api/statistiques renvoie les indicateurs.
- Les deux API utilisent la session M1 (userId et role maintenance_manager ou MAINTENANCE_MANAGER).
- Les notifications sont enregistrées dans NOTIFICATIONS puis envoyées par un worker SMTP. Les échecs restent en statut failed pour inspection.

## Exécution

Installer Java 21 et Maven. Importer gestion_maintenance.sql dans MySQL 8. Configurer les variables MAINTENANCE_DB_URL, MAINTENANCE_DB_USER et MAINTENANCE_DB_PASSWORD. Par défaut, la base est gestion_maintenance sur localhost avec root et un mot de passe vide.

Pour les mails, configurer MAINTENANCE_SMTP_HOST et MAINTENANCE_SMTP_FROM. Les variables MAINTENANCE_SMTP_PORT (587 par défaut), MAINTENANCE_SMTP_STARTTLS (true par défaut), MAINTENANCE_SMTP_USER et MAINTENANCE_SMTP_PASSWORD sont facultatives.

Exécuter mvn test puis mvn package. Déployer target/maintenance.war sur Tomcat 10.1 ou compatible. Les pages se trouvent sous /maintenance/planning.html et /maintenance/dashboard.html.

## Intégration avec les autres modules

Les branches de l'équipe doivent être réunies dans un projet Maven commun. Fusionner les dépendances du pom.xml et conserver une seule configuration de connexion. ConnexionPlanning peut être remplacée par le fournisseur JDBC commun.

Dans les services métier M4/M5, créer un NotificationService(new NotificationDAO()). Appeler avec la même connexion et avant le commit de la transaction :

- demandeRecue(connection, demandeId) après création d'une demande.
- interventionAffectee(connection, demandeId, affectationId) après validation effective d'une affectation.
- interventionTerminee(connection, demandeId, affectationId) après validation du compte rendu et de la fin.

Le worker traite les notifications pending toutes les 30 secondes. Une notification failed peut être remise en pending après correction de la configuration SMTP. Ne pas appeler les hooks pour les propositions non validées. Les appels doivent être effectués une seule fois par événement métier.

Le schéma actuel stocke la catégorie comme compétence de la demande. Les statistiques utilisent les dates calendaires de signalement et de fin réelle. Le taux de respect est calculé sur les interventions terminées avec date de fin. Une absence de données produit une valeur nulle.

## Validation du scénario 6

Après les scénarios précédents, consulter les 16 et 23 novembre 2026. Le 16, Samir doit avoir 6 h, Hela 8 h et Walid 0 h. Le 23, Hela est indisponible. Le tableau de bord doit afficher 9 demandes, dont 4 ouvertes, 3 assignées, 1 en cours et 1 terminée. Le délai moyen doit être de 7 jours et le respect des délais de 100 %. Le serveur de fichiers doit compter 3 demandes.

L'intégration des hooks de notification et l'exécution sur une base commune restent à valider avec M1, M4 et M5.

