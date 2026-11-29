# Documentation de test CRUD - Microservice Trésorerie

## Objectif

Ce document présente les tests de création, consultation, modification et suppression des mouvements de trésorerie effectués avec Swagger UI.

## Préparation

- Démarrer MySQL et vérifier que la base `tresorerie_db` est accessible.
- Démarrer le microservice Trésorerie sur le port `8084`.
- Ouvrir Swagger UI : [http://localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html).
- Dans Swagger, repérer les opérations sous `/api/treasury/transactions`.
- Pour chaque opération, cliquer sur **Try it out**, remplir les champs et cliquer sur **Execute**.

Les captures d'écran sont à placer dans un dossier `captures` à côté de ce document. Chaque capture doit montrer l'opération exécutée, son code HTTP et sa réponse.

## 1. Créer un mouvement - POST `/api/treasury/transactions`

Le client envoie l'identifiant de l'entreprise, le type de mouvement, le montant, la date et le statut. Dans ce scénario, il déclare une entrée de trésorerie attendue de 1 250,50 pour l'entreprise `11111111-1111-1111-1111-111111111111`. Le service enregistre le mouvement et génère son identifiant.

**Résultat attendu :** code HTTP `201 Created`. La réponse contient notamment l'identifiant généré `id`. Le conserver pour les étapes suivantes.

![Capture 1 - Création réussie du mouvement (POST, 201)](captures/01-create.png)

## 2. Consulter le mouvement - GET `/api/treasury/transactions/{id}`

Le client demande les détails du mouvement créé à l'étape précédente en fournissant son identifiant. Le service recherche ce mouvement et renvoie ses informations.

**Résultat attendu :** code HTTP `200 OK` et les informations du mouvement créé.

![Capture 2 - Consultation du mouvement par ID (GET, 200)](captures/02-get-by-id.png)

## 3. Lister les mouvements d'une société - GET `/api/treasury/transactions`

Le client demande tous les mouvements associés à l'entreprise `11111111-1111-1111-1111-111111111111`. Il peut aussi préciser une période avec les dates de début (`from`) et de fin (`to`), au format `YYYY-MM-DD`. Dans ce scénario, aucune période n'est spécifiée.

**Résultat attendu :** code HTTP `200 OK` et une liste contenant le mouvement créé.

![Capture 3 - Liste des mouvements de la société (GET, 200)](captures/03-list.png)

## 4. Modifier le mouvement - PUT `/api/treasury/transactions/{id}`

Le client modifie le mouvement créé précédemment : le montant de l'entrée prévue passe de 1 250,50 à 1 500,00 et son statut devient `REALIZED`, car l'argent a été reçu. Il fournit l'identifiant du mouvement à modifier. Le service met à jour les informations et renvoie le mouvement actualisé.

**Résultat attendu :** code HTTP `200 OK`. La réponse doit refléter le montant `1500.00` et le statut `REALIZED`.

![Capture 4 - Modification du mouvement (PUT, 200)](captures/04-update.png)

## 5. Supprimer le mouvement - DELETE `/api/treasury/transactions/{id}`

Le client supprime le mouvement en fournissant son identifiant. Cette étape termine le scénario de test et retire l'enregistrement de la base de données.

**Résultat attendu :** code HTTP `204 No Content`. Pour confirmer la suppression, le client recherche à nouveau ce mouvement avec son identifiant. Comme il n'existe plus, le service doit répondre `404 Not Found`.

![Capture 5 - Suppression du mouvement (DELETE, 204)](captures/05-delete.png)

![Capture 6 - Vérification après suppression (GET, 404)](captures/06-get-after-delete.png)

## Conclusion

Compléter cette section après les essais : indiquer si les cinq opérations ont obtenu les résultats attendus et noter les éventuelles erreurs observées.
