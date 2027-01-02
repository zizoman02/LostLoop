# Guide d’exploitation LostLoop

## Composants

| Fonction | Composants |
| --- | --- |
| Interface | React, Vite et Nginx |
| Authentification | Keycloak, OIDC, PKCE et JWT |
| Accès aux API | Spring Cloud Gateway |
| Découverte | Eureka |
| Configuration | Spring Cloud Config Server |
| Persistance | Une base PostgreSQL par service métier |
| Échanges synchrones | OpenFeign, timeouts, Retry et Circuit Breaker |
| Événements | Kafka, outbox et déduplication |
| Métriques | Actuator, Micrometer, Prometheus et Grafana |
| Logs | Logs JSON, Alloy et Loki |
| Traces | OpenTelemetry et Tempo |
| Livraison | GitHub Actions et GHCR |

## Démarrage et état

```powershell
docker compose up --build -d --wait
docker compose ps -a
```

Les services durables restent démarrés. Les tâches `logs-init`,
`observability-init` et `realm-setup` se terminent avec le code 0.
La configuration complète active les profils `observability,replicas`.

## Supervision

Grafana est accessible sur http://localhost:3000. Le dashboard
**LostLoop → Santé, performances et événements** présente la disponibilité,
les latences, les erreurs, les circuits, la mémoire JVM et l’outbox.

Les logs peuvent être filtrés par `service_name` et `traceId`. Le lien TraceID
ouvre la trace Tempo correspondante. Les champs `returnId`, `claimId` et
`eventId` permettent de suivre les restitutions et leurs événements.

Prometheus est accessible sur http://localhost:9090 ; Eureka sur
http://localhost:8761. Les services utilisent le réseau Compose pour communiquer.

## Diagnostic

```powershell
docker compose ps -a
docker compose logs --no-color --tail=100 gateway
docker compose logs --no-color --tail=100 declaration-service matching-service claim-service return-service
```

Un HTTP 401 indique une authentification absente ou invalide ; 403 indique un
accès refusé ; 409 indique un conflit métier. Un HTTP 503 signale une dépendance
indisponible ou un circuit ouvert. Les caches de découverte peuvent aussi
retarder le routage pendant le démarrage.

## Maintenance des données

Les bases, Keycloak, Kafka et les outils de supervision utilisent des volumes
nommés. `docker compose down` conserve ces volumes. L’option `-v` les supprime.
Le fichier `.env` contient la configuration privée de l’installation.

## Procédures techniques

Les essais de panne utilisent des données de test.

1. **Persistance** : relever une déclaration et une restitution, relancer la pile
   avec `docker compose down` puis `docker compose up -d --wait`, et retrouver les ressources.
2. **Dépendance indisponible** : arrêter les deux instances avec
   `docker compose stop declaration-service declaration-2`, lancer une recherche
   de correspondances et observer le refus 503. Redémarrer avec
   `docker compose start declaration-service declaration-2`, puis attendre la
   convergence du registre et la fermeture du circuit.
3. **Kafka indisponible** : préparer un rendez-vous accepté, arrêter Kafka,
   confirmer la remise et observer l’outbox. Redémarrer Kafka et contrôler
   la publication puis la clôture des déclarations.
4. **Répartition** : appeler plusieurs fois `/api/declarations/instance` avec
   un JWT pour observer les deux instances et vérifier leurs inscriptions dans Eureka.
5. **Confidentialité** : utiliser deux comptes étudiants distincts et vérifier
   que chacun accède uniquement à ses preuves. Le gestionnaire dispose des droits de revue.

Les résultats de ces procédures sont relevés lors de leur exécution. Les tests
unitaires et les contrôles de panne de conteneurs sont des vérifications distinctes.

## Images GHCR

Chaque publication réussie sur `main` utilise le tag `sha-<commit complet>`.
Pour démarrer les images d’une exécution réussie :

```powershell
$env:LOSTLOOP_IMAGE_PREFIX='ghcr.io/zizoman02/lostloop'
$env:LOSTLOOP_IMAGE_TAG='sha-REMPLACER_PAR_LE_SHA_COMPLET'
docker compose -f docker-compose.yml -f docker-compose.images.yml up -d --pull always --no-build --wait
```

L’accès aux images dépend des permissions du registre. Le fichier Compose
standard construit les images depuis les sources.

## Configuration centralisée

Les propriétés se trouvent dans `config-repo`. Les valeurs confidentielles sont
fournies par l’environnement. Après modification des propriétés, reconstruire
le Config Server et redémarrer les services concernés.

## Configuration locale

Les ports publiés écoutent sur `127.0.0.1`. Keycloak utilise `start-dev`.
Un déploiement public nécessite une configuration HTTPS et une gestion des
secrets adaptées à l’environnement cible.
