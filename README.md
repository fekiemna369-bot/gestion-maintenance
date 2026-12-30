# Gestion de maintenance

Application web Java pour la gestion des utilisateurs d'une application de
maintenance. Cette version comprend l'authentification, les rôles et les pages
de profil et d'administration des utilisateurs.

## Fonctionnalités disponibles

- Connexion avec email et mot de passe, et déconnexion.
- Stockage des mots de passe sous forme de hash BCrypt.
- Session limitée à 30 minutes d'inactivité.
- Consultation du profil de l'utilisateur connecté.
- Création et consultation des utilisateurs par le responsable maintenance.
- Contrôle d'accès aux pages `/app/*` et vérification du rôle pour les espaces
  administrateur, technicien et demandeur.

Les rôles actuellement utilisés sont `requester` (demandeur), `technician`
(technicien) et `maintenance_manager` (responsable maintenance). Les écrans et
fonctions de gestion des interventions ne sont pas encore présents dans cette
version.

## Technologies

- Java 17
- Maven
- Jakarta Servlet 6.0
- MySQL et MySQL Connector/J
- JSP et CSS
- BCrypt (`jbcrypt`)

Un conteneur compatible Jakarta Servlet 6.0 est nécessaire pour exécuter le
fichier WAR, par exemple Apache Tomcat 10.1 ou ultérieur.

## Prérequis

- JDK 17
- Maven 3.6 ou ultérieur
- MySQL
- Apache Tomcat 10.1+ (pour le déploiement)

## Configuration de la base de données

Créer la base et la table attendue par l'application :

```sql
CREATE DATABASE gestion_maintenance
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE gestion_maintenance;

CREATE TABLE UTILISATEURS (
    utilisateur_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(60) NOT NULL,
    role VARCHAR(32) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE
);
```

L'application lit les paramètres de connexion dans les variables
d'environnement suivantes :

| Variable | Valeur par défaut |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/gestion_maintenance?useSSL=false&serverTimezone=UTC&characterEncoding=UTF-8` |
| `DB_USER` | `root` |
| `DB_PASSWORD` | vide |

Définir ces variables dans l'environnement du processus qui lance Tomcat. Les
valeurs par défaut sont prévues pour un environnement local ; configurez un
compte MySQL dédié et un mot de passe en dehors du dépôt pour tout autre
environnement. Le projet ne fournit pas de formulaire d'inscription : pour le
premier accès, un compte de rôle `maintenance_manager` doit être provisionné
dans la base avec un hash BCrypt, jamais un mot de passe en clair.

## Compilation

Depuis le dossier du projet :

```bash
mvn clean package
```

Le fichier généré est `target/gestion_maintenance.war`.

## Déploiement et accès

Copier le WAR dans le dossier `webapps` de Tomcat, puis démarrer ou redémarrer
Tomcat. Avec le nom de fichier généré, l'application est accessible à ces
adresses (en supposant Tomcat sur le port `8080`) :

- Connexion : `http://localhost:8080/gestion_maintenance/login`
- Profil après connexion : `http://localhost:8080/gestion_maintenance/app/profil`
- Gestion des utilisateurs (responsable maintenance) :
  `http://localhost:8080/gestion_maintenance/app/admin/utilisateurs`

L'API Servlet est fournie par le conteneur ; les autres dépendances sont gérées
par Maven et incluses dans le WAR.

## Organisation du code

```text
src/main/java/maintenance/
├── config/                    # Connexion JDBC
└── utilisateur/
    ├── controller/            # Servlets et filtres d'accès
    ├── dao/                   # Accès aux utilisateurs en base
    ├── model/                 # Modèles User et Role
    └── service/               # Services et utilitaires d'authentification

src/main/webapp/
├── WEB-INF/views/             # Pages JSP
└── css/                       # Feuille de style
```
