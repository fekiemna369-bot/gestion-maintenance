# Guide d’intégration de M5 avec M3 et M4

## 1. Objectif

Ce guide décrit le travail réalisé dans la branche `feature/optimization` pour relier la partie optimisation (M5) aux modules de gestion des techniciens (M3) et des demandes/interventions (M4).

M5 construit deux propositions de planning pour une date choisie :
- **Glouton** : traite d’abord les demandes ayant le score le plus élevé.
- **FIFO** : traite les demandes de la plus ancienne à la plus récente.

Les propositions sont enregistrées comme brouillons pour laisser le responsable les examiner.

## 2. Où se trouve le code

Le code Java suit l’organisation Maven standard, sous `src/main/java` :

- `tn/enetcom/maintenance/optimisation/` : moteur et intégration M5.
- `tn/enetcom/maintenance/demande/` : classes M4 reprises pour lire les demandes.
- `com/maintenance/technician/` : classes M3 reprises pour rechercher les techniciens éligibles.
- `tn/enetcom/maintenance/common/Database.java` : connexion partagée à la base de données.

Le projet utilise le fichier `pom.xml` pour déclarer Maven, Java 21 et les dépendances principales.

## 3. Rôle de chaque partie

### M4 — Demandes

M5 récupère les demandes au statut `OPEN` avec `DemandeDAO.findByStatut`. Chaque demande est convertie en entrée d’optimisation avec :
- son identifiant ;
- sa compétence requise ;
- le poids de sa priorité défini dans `Demande.Priorite` ;
- l’indication si elle est critique ;
- sa durée estimée ;
- sa date de signalement.

Les demandes signalées après la date de planification ne sont pas retenues.

### M3 — Techniciens

Pour chaque demande, M5 appelle `TechnicianService.findEligible`. M3 applique alors ses règles existantes :
- le technicien possède la compétence demandée ;
- il est disponible à la date choisie ;
- sa capacité journalière peut couvrir la durée ;
- sa charge déjà enregistrée et les heures proposées dans le calcul sont prises en compte.

La liste triée par M3 est conservée : le moteur choisit le premier technicien éligible.

### M5 — Optimisation

`OptimisationService` calcule les propositions gloutonne et FIFO. Le score d’une demande est calculé ainsi :

`poids de priorité × (1 + nombre de jours d’attente)`

Le moteur garde également la liste des demandes non affectées et le nombre de demandes critiques restées sans affectation.

## 4. Classe qui relie les modules

La classe `OptimisationIntegrationService` fait le lien entre les trois modules. Pour utiliser la configuration standard de la base de données :

```java
OptimisationIntegrationService optimisation =
        OptimisationIntegrationService.depuisBaseDeDonnees();

ComparaisonOptimisation comparaison = optimisation.comparer(datePlanifiee);
```

`comparaison` contient les résultats glouton et FIFO. Le responsable peut consulter les deux résultats et choisir celui qu’il souhaite conserver.

Pour enregistrer un résultat choisi comme brouillon :

```java
int planificationId = optimisation.enregistrerBrouillon(
        responsableId,
        resultatChoisi
);
```

Le brouillon ajoute une ligne de planification et ses affectations proposées. Il ne fait pas passer les demandes M4 de `OPEN` à `ASSIGNED` : cette transition doit être faite lors d’une étape distincte de validation du planning.

## 5. Classes M5 principales

- `optimisation/service/OptimisationService.java` : algorithmes glouton et FIFO.
- `optimisation/service/OptimisationIntegrationService.java` : lecture des demandes M4, appel des règles M3 et enregistrement du brouillon.
- `optimisation/service/FournisseurTechniciensEligibles.java` : interface entre le moteur et M3.
- `optimisation/model/` : objets d’entrée, candidats, affectations proposées, résultats et comparaison.
- `optimisation/dao/PlanificationDAO.java` : enregistrement transactionnel du brouillon.
- `optimisation/dao/SqlConnectionProvider.java` : abstraction du fournisseur JDBC.

## 6. Correction appliquée à M3

Dans la classe `Unavailability`, le champ de date était déclaré en `Date` alors que le constructeur et les accesseurs utilisaient `LocalDate`. Le champ est maintenant déclaré en `LocalDate`, ce qui rend les types cohérents avec le reste de la classe et le dépôt M3.

## 7. Configuration nécessaire

Avant l’exécution, vérifier que :
1. MySQL est démarré et la base `gestion_maintenance` existe.
2. Les identifiants de connexion dans `common/Database.java` correspondent à l’installation locale.
3. Les tables contiennent des compétences, techniciens, disponibilités et demandes cohérentes.
4. Les colonnes utilisées par `PlanificationDAO` existent dans les tables `PLANIFICATIONS` et `AFFECTATIONS`, et autorisent le statut `proposed`.
5. Le responsable passé à `enregistrerBrouillon` est un identifiant utilisateur valide pour la colonne `responsable_id`.

## 8. Compilation

Le projet est configuré pour Java 21 et Maven. Depuis le dossier racine du projet, compiler avec :

```text
mvn -DskipTests compile
```

Dans la session où ce guide a été rédigé, Maven n’était pas disponible dans le terminal. La compilation n’a donc pas pu être confirmée ici. Aucun test automatisé n’a été exécuté.

## 9. Limites actuelles

- Ce travail ajoute le service d’intégration métier. Il ne crée pas encore de servlet, d’API REST ou d’écran web pour déclencher l’optimisation.
- La validation d’un brouillon, avec mise à jour atomique des statuts M4, reste à relier à l’action de validation prévue dans l’application.
- Le schéma SQL réel doit être vérifié pour confirmer les noms de colonnes et les valeurs autorisées des statuts.
- L’algorithme propose une affectation par demande pour la date sélectionnée ; il ne découpe pas une intervention sur plusieurs jours.

## 10. Résumé du parcours

1. Le responsable choisit une date.
2. M5 charge les demandes M4 ouvertes et antérieures ou égales à cette date.
3. M5 demande à M3 les techniciens éligibles, en tenant compte de la charge et de la capacité.
4. M5 calcule les propositions gloutonne et FIFO.
5. Le responsable examine les propositions.
6. Le résultat choisi est enregistré comme brouillon.
7. Une étape distincte doit valider le planning avant de modifier les statuts des demandes.
