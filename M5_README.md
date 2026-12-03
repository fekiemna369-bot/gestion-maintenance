# M5 — Optimisation

Cette branche contient le moteur de planification M5 et son intégration avec les modules M3 (techniciens) et M4 (demandes).

## Fonctionnement

1. Charger les demandes ouvertes signalées au plus tard à la date de planification.
2. Convertir chaque demande en `DemandeOptimisation` en reprenant son identifiant, sa compétence, le poids de sa priorité, son caractère critique, sa durée estimée et sa date de signalement.
3. Demander à M3 les techniciens éligibles avec `TechnicianService.findEligible(competence, date, durée, chargeDéjàProposée)`. M3 vérifie les compétences, les indisponibilités, la charge et la capacité journalière.
4. Appeler `OptimisationService.comparer(...)` pour obtenir les propositions gloutonne et FIFO.
5. Faire examiner une proposition par le responsable avant de l’enregistrer comme brouillon.

La stratégie gloutonne traite les demandes selon leur score décroissant, puis leur ancienneté et leur identifiant. FIFO les traite par date de signalement, puis par identifiant. Les deux stratégies utilisent les mêmes règles d’éligibilité et de capacité.

Le score est calculé à partir du poids de priorité et du nombre de jours d’attente. Les poids proviennent de `Demande.Priorite` et les compétences de la table `COMPETENCES` : ces valeurs ne sont pas recopiées dans le moteur.

## Intégration

La classe `OptimisationIntegrationService` relie M5 aux modules M3 et M4. Pour créer le service à partir de la connexion commune à la base, utiliser `OptimisationIntegrationService.depuisBaseDeDonnees()`. La méthode `comparer(date)` renvoie les deux résultats. La méthode `enregistrerBrouillon(responsableId, resultat)` enregistre le résultat choisi sans modifier le statut des demandes. La validation du planning doit ensuite être réalisée séparément.

Pour les détails, consulter [GUIDE_M5_INTEGRATION.md](GUIDE_M5_INTEGRATION.md).
