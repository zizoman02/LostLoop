# État de validation de LostLoop

Cette version conserve l’historique initial de Zineddine et la première intégration.
Elle complète toutes les catégories de pistes d’excellence du mail. Le binôme est
bien autorisé. Les exigences fonctionnelles restent celles du cahier des charges
LostLoop, le Word servant de cadre à adapter.

## Vérifications exécutées dans cet environnement

| Vérification                          | Résultat constaté                                                                                                                              |
| ------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| Java 21 / Boot 4.1.1 / Cloud 2025.1.3 | Sept modules compilés et packagés                                                                                                              |
| Tests Java Maven                      | 29 tests réussis, zéro échec et zéro erreur                                                                                                    |
| Reprise et circuit breaker            | GET réellement envoyé à un serveur HTTP de test ; reprise transitoire, limite de deux tentatives, 404 non réessayée et circuit ouvert vérifiés |
| Confidentialité et concurrence        | Identité issue du JWT, accès étudiant/gestionnaire, preuves privées, unicité en base et confirmations simultanées vérifiés                     |
| Consommateur d’événements             | Rejeu de la même restitution : clôture et version modifiées une seule fois, identifiant d’événement mémorisé                                   |
| Frontend                              | Cinq tests JavaScript réussis et build de production réussi                                                                                    |
| Navigateur                            | Accueil testé à 1440 et 390 px ; contrats UI étudiant/gestionnaire testés avec doublures OIDC/API explicites, quatre tests réussis             |
| Mise à jour Keycloak                  | Test HTTP de création puis mise à jour du seul client web, sans journalisation des secrets                                                     |
| Compose                               | `docker compose config --quiet` réussi avec le binaire officiel Compose 5.8.1                                                                  |
| Loki 3.7.11                           | Configuration validée par le binaire officiel avec `-verify-config=true`                                                                       |
| Alloy 1.23.0                          | Configuration validée par le binaire officiel avec `validate`                                                                                  |
| Tempo 3.1.2                           | Configuration validée par le binaire officiel avec `-config.verify=true`                                                                       |

Le test navigateur avec doublures vérifie les formulaires, le routage de l’interface,
la connexion côté client, les écrans et l’absence de débordement mobile. Il ne prouve
pas qu’un serveur Keycloak ou PostgreSQL réel fonctionne. Le test séparé
`frontend/e2e/journey.spec.js` cible la pile réelle après démarrage Docker.

Les tests Java utilisent H2. Ils vérifient la logique et les contraintes, sans remplacer
une exécution sur PostgreSQL. Le consommateur a été appelé avec son vrai proxy
transactionnel ; le test de rejeu ne simule pas une livraison par un broker Kafka réel.

## Vérifications restant à exécuter sur la pile complète

L’environnement dispose de Java, Node et d’un navigateur, mais **pas de moteur Docker**.
Les images et la pile Compose complète n’y ont donc pas été démarrées. La connexion
GitHub a été déclinée pour cette demande ; aucune branche n’a été poussée et aucun
résultat de CI distante n’est présenté comme acquis.

Les outils et les jobs sont fournis pour exécuter ces contrôles réellement :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
python .\outils\verifier_observabilite.py
```

Après installation de Node 24 et du navigateur Playwright, `npm run test:e2e` dans
`frontend` ajoute le parcours étudiant/gestionnaire sur le vrai Keycloak et les vraies
API. La CI exécute aussi ce parcours, puis publie les images seulement après succès.

| Contrôle réel                                                  | Moyen fourni                                                        |
| -------------------------------------------------------------- | ------------------------------------------------------------------- |
| Images, healthchecks et ordre de démarrage                     | Compose, tâches d’initialisation et `docker compose ps`             |
| Inscription Eureka et routage entre deux instances             | Tableau Eureka et `/api/declarations/instance`                      |
| REST, JWT, Feign, idempotence et propagation Kafka             | `Verifier_LostLoop.ps1`                                             |
| Métriques, trace de trois services, logs corrélés et dashboard | `verifier_observabilite.py`                                         |
| Connexion PKCE et parcours métier dans le navigateur           | Playwright `journey.spec.js`                                        |
| Persistance et essais de panne                                 | Procédure dans `EXCELLENCE.md`                                      |
| Objectifs p95                                                  | `mesurer_performance.py`, dix workers, résultats réellement mesurés |
| CI/CD et images GHCR                                           | Publication de la branche puis exécution de GitHub Actions          |

Les rapports locaux sont écrits uniquement après réussite des contrôles concernés.
Ils ne constituent pas des résultats préremplis. Les mesures p95, captures de votre
installation, présentation finale et remise sont à produire après cette exécution.

## Limites du prototype

Keycloak tourne en mode développement et les accès sont locaux. Les exemples de
compte sont des identités de démonstration ; les secrets sont générés dans `.env`.
L’outbox fournit une publication au moins une fois avec déduplication métier, pas
une garantie globale « exactly once ». Les mises à jour Kafka sont asynchrones.
Les traces de l’outbox démarrent dans le contexte du job, distinct de la requête HTTP.
