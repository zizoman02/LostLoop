# LostLoop — objets perdus et restitutions sur un campus

LostLoop relie une déclaration d’objet perdu à une déclaration d’objet trouvé, puis
organise une restitution vérifiée par le gestionnaire. Le score de matching aide à
chercher ; une décision humaine motivée reste nécessaire pour prouver la propriété.

## Services

| Service | Fonction | Base de données |
| --- | --- | --- |
| Déclarations | Publier et modifier les objets perdus ou trouvés | `declaration_db` |
| Matching | Calculer et consulter les correspondances | `matching_db` |
| Réclamations | Déposer une preuve et enregistrer une décision motivée | `claim_db` |
| Restitutions | Organiser le rendez-vous et confirmer la remise | `return_db` |

La Gateway centralise les accès. Eureka assure la découverte des instances et
Config Server distribue leurs propriétés. Keycloak gère les identités, Kafka
propage les événements et l’interface React permet de suivre le parcours complet.

## Lancement complet sous Windows

Prérequis : Git et Docker Desktop avec les conteneurs Linux activés. Les ports
8761, 8888, 8080, 9000, 8088, 3000 et 9090 doivent être disponibles.

Après récupération du code, depuis son dossier :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
docker compose ps
```

Le premier script génère les secrets manquants dans `.env`, exclu de Git, et conserve
les secrets déjà présents. Il active les profils `observability,replicas`. Après cette
préparation initiale, **une seule commande Compose lance l’ensemble**. Les Dockerfiles
compilent eux-mêmes Java et React : aucun JAR ou dossier `dist` à copier à la main.

Le lancement inclut 20 conteneurs durables, ainsi que trois tâches d’initialisation
qui se terminent normalement avec le code 0. Une tâche terminée n’est pas une panne.
La compilation initiale et les téléchargements peuvent prendre plusieurs minutes.

| Adresse locale                | Usage                                   |
| ----------------------------- | --------------------------------------- |
| http://localhost:8088         | Interface React étudiant / gestionnaire |
| http://localhost:9000/api/... | API Gateway, JWT obligatoire            |
| http://localhost:8761         | Eureka                                  |
| http://localhost:8888         | Config Server                           |
| http://localhost:8080         | Keycloak, realm `lostloop`              |
| http://localhost:3000         | Grafana : métriques, logs et traces     |
| http://localhost:9090         | Prometheus : métriques et alertes       |

Les ports publiés écoutent seulement sur `127.0.0.1`. Les API métier, PostgreSQL,
Kafka, Loki et Tempo restent internes au réseau Compose.

## Connexion et parcours dans l’interface

Les mots de passe se trouvent uniquement dans votre fichier local `.env`. L’ouvrir
localement pour se connecter ; ne pas le partager ni le pousser dans Git.

| Compte                 | Mot de passe à lire dans `.env` | Rôle                            |
| ---------------------- | ------------------------------- | ------------------------------- |
| `salim` et `zineddine` | `STUDENT_PASSWORD`              | Étudiant                        |
| `gestionnaire`         | `MANAGER_PASSWORD`              | Gestionnaire                    |
| `admin` sur Grafana    | `GRAFANA_ADMIN_PASSWORD`        | Administration technique locale |
| `admin` sur Keycloak   | `KEYCLOAK_ADMIN_PASSWORD`       | Administration technique locale |

1. Se connecter avec un étudiant et déclarer un objet perdu.
2. Déclarer un objet trouvé cohérent avec cet exemple, éventuellement avec un autre compte.
3. Dans **Correspondances**, sélectionner sa déclaration perdue et lancer la recherche.
4. Déposer une preuve confidentielle pour une correspondance.
5. Dans une autre session, le gestionnaire examine la preuve et motive sa décision.
6. Après acceptation, il prépare le rendez-vous, puis confirme la remise physique.
7. Kafka clôture les déclarations et retire les correspondances. Actualiser pour voir la propagation.

Le front utilise Authorization Code + PKCE S256 et un client public sans secret.
Les jetons restent en mémoire ; aucun token n’est conservé en localStorage. Après
rechargement de la page, le bouton de connexion permet de retrouver la session SSO.
La preuve ne quitte le navigateur que pour l’API protégée des Réclamations.

## Architecture

```mermaid
flowchart TD
    U[Étudiant et gestionnaire] --> W[Interface React]
    W --> G[Gateway et JWT]
    G --> D[Déclarations]
    G --> M[Matching]
    G --> C[Réclamations]
    G --> R[Restitutions]
    M -->|Feign| D
    C -->|Feign| D
    R -->|Feign| C
    R -->|Feign| D
    R --> O[Outbox et Kafka]
    O -->|Clôture| D
    O -->|Retrait des résultats| M
```

Chaque service métier possède son PostgreSQL et son volume. Les deux instances
Déclarations partagent la base du même service logique. Eureka fournit les adresses ;
Config Server fournit les propriétés. La Gateway retire `/api` et route avec `lb://`.
Les routes publiques sont explicites, les adresses des instances sont découvertes.

Le socle est Java 21 / Spring Boot 4.1.1 / Spring Cloud 2025.1.3. L’interface utilise
React, Vite et l’adaptateur officiel Keycloak, avec versions verrouillées et lockfile.

## REST, règles métier et confidentialité

| Service      | Routes publiques principales                                                                                                                          |
| ------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| Déclarations | `POST /api/declarations`, `GET /api/declarations?type=&categorie=`, `GET /api/declarations/{id}`, `PATCH /api/declarations/{id}`                      |
| Matching     | `POST /api/matches?lostId=`, `GET /api/matches?declarationId=`, `GET /api/matches/{id}`                                                               |
| Réclamations | `POST /api/claims`, `GET /api/claims/{id}`, `GET /api/claims?demandeurId=`, `PATCH /api/claims/{id}/decision`                                         |
| Restitutions | `POST /api/returns?claimId=&slot=&pointAccueil=` + `Idempotency-Key`, `GET /api/returns`, `GET /api/returns/{id}`, `PATCH /api/returns/{id}/complete` |

Sans filtre, un étudiant voit uniquement ses réclamations et ses restitutions ; un
gestionnaire peut consulter la file complète. Une demande explicite concernant la
réclamation d’un autre étudiant reste refusée. Les décisions et remises exigent le rôle
GESTIONNAIRE. Gateway et services vérifient le JWT, son issuer, son audience et son
expiration. L’identité `uid` est issue du token signé, jamais d’un auteur librement
fourni dans un JSON.

Exemple de déclaration :

```json
{
  "type": "PERDU",
  "category": "Téléphone",
  "description": "Téléphone noir, exemple fictif",
  "location": "Bibliothèque",
  "date": "2027-01-02"
}
```

Exemple de réclamation :

```json
{ "lostId": 1, "foundId": 2, "proof": "Détail confidentiel fictif à vérifier" }
```

Décision du gestionnaire :

```json
{ "decision": "ACCEPTEE", "motif": "Justificatif examiné et cohérent" }
```

La modification d’une déclaration exige sa `version` courante. Un étudiant ne peut pas
la clôturer arbitrairement. Les contraintes uniques interdisent deux réclamations
acceptées ou deux rendez-vous actifs pour le même objet. Une réclamation ne peut
programmer qu’une restitution. Les remises simultanées sont sérialisées par verrou de
ligne et ne produisent qu’un événement outbox. Une clé d’idempotence réutilisée avec
un autre contenu est refusée avec 409.

## Résilience et événements

Les quatre dépendances Feign sont Matching → Déclarations, Réclamations → Déclarations,
Restitutions → Réclamations et Restitutions → Déclarations. Les délais sont 500 ms de
connexion et 800 ms de lecture. Seuls les **GET distants transitoirement en échec** sont
réessayés, deux tentatives au total séparées de 100 ms. Le retry est dans un bean séparé,
à l’intérieur du circuit breaker ; les écritures métier restent hors de cette reprise.
Les 4xx ne sont pas réessayées et ne comptent pas comme panne dans les circuits.

Circuits : fenêtre 10 appels, minimum 5, seuil 50 %, ouverture 10 s, deux appels en
semi-ouvert. Un circuit ouvert ou une panne persistante produit 503, sans faux succès.

La confirmation enregistre `TERMINE` et `ObjetRestitue` dans une même transaction.
L’outbox publie sur `objets.restitues.v1` après acquittement Kafka. Un message non
acquitté reste à publier. La livraison peut être répétée ; chaque consommateur déduplique
`eventId` dans sa base, dans la même transaction que la mise à jour métier. Le message
contient les identifiants métier et la date, pas la preuve ni le token.

## Monitoring, logs et traces

Dans Grafana, ouvrir **Dashboards → LostLoop → Santé, performances et événements**.
Les sources Prometheus, Loki et Tempo et le dashboard sont provisionnés automatiquement.

- Prometheus : instances disponibles, latence p95, débit, erreurs, circuits, reprises,
  mémoire JVM et événements outbox en attente. Les alertes sont visibles dans Prometheus.
- Loki : logs JSON des sept applications Java, collectés par Alloy dans un volume
  partagé en lecture seule. Aucun accès au socket Docker n’est accordé au collecteur.
- Tempo : traces HTTP distribuées et instrumentation Feign/Kafka. Les lignes de logs
  contiennent `traceId` / `spanId`. Le lien TraceID de Loki ouvre la trace correspondante.
- Les identifiants `returnId` / `claimId` / `eventId` permettent de suivre les événements.
  L’outbox étant publiée plus tard par un job, sa publication constitue un nouveau
  contexte d’exécution ; elle n’est pas présentée comme un unique span HTTP continu.

Les métriques et graphiques affichent les données réellement reçues. Les logs HTTP
contiennent méthode, modèle de route, statut et durée, sans corps, requête, preuve ou
en-tête d’authentification. Les logs tournent et leur taille est limitée.

Le Dockerfile `loki/Dockerfile` reprend le binaire officiel dans un runtime Alpine
non privilégié avec wget. Le contrôle de santé appelle réellement `/ready` en forme
exec, car l’image officielle minimale ne fournit pas de shell.

## Config Server et démarrage

Le répertoire `config-repo` contient les propriétés partagées et celles des services.
Le Dockerfile Config Server construit un dépôt Git local, branche `main`, que le
serveur utilise comme source de configuration.
Les secrets restent des références aux variables d’environnement. Une modification de
configuration nécessite reconstruction de l’image Config Server et redémarrage des clients.

Ordre : préparation des volumes → Eureka → Config Server ; les bases, Kafka et Keycloak
peuvent démarrer en parallèle. Les services métier attendent leurs dépendances saines.
La Gateway attend les services métier. La tâche `realm-setup` ajoute ou met à jour
uniquement le client web, même si le realm existait déjà ; les comptes sont conservés.
Le front attend la Gateway et cette tâche. Les composants d’observabilité peuvent démarrer
indépendamment du parcours métier.

## Tests locaux et CI/CD

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
python .\outils\verifier_observabilite.py
```

Le premier parcours vérifie REST, Feign, rôles, idempotence et propagation Kafka. Le
second attend de vraies métriques, une trace traversant trois services et ses logs
corrélés. Les rapports `verification.local.json` et `observability.local.json` sont
écrits seulement après réussite et ne contiennent pas de secrets.

Avant les créations, le premier outil sonde les quatre routes par des GET
authentifiés pendant au maximum 180 secondes. Il exige 35 secondes de réponses
stables pour laisser converger les caches de découverte après un démarrage à
froid. Les erreurs transitoires de connexion et les 5xx sont attendues dans cette
phase ; un refus 4xx échoue immédiatement. Les POST et PATCH métier sont envoyés
une seule fois. Un échec persistant reste un échec du test.

Tests Java : `mvn verify`. Frontend : `npm ci`, `npm test`, `npm run build`, puis
`npm run test:e2e` dans `frontend` après installation du navigateur Playwright et
démarrage de Compose. L’outil `mesurer_performance.py` mesure la latence p95 avec
dix workers et exporte les observations dans `performance.local.json`.

GitHub Actions exécute Java, frontend, configuration, parcours Docker, observabilité
et parcours navigateur à chaque push ou pull request. Sur `main`, les images GHCR ne
sont publiées qu’après réussite. Elles portent le tag `sha-<commit complet>`.
Le fichier `docker-compose.images.yml` permet de lancer ces images avec `--no-build` ;
voir [GUIDE.md](GUIDE.md).

## Arrêter et diagnostiquer

`docker compose down` conserve les données. `down -v` les efface et ne sert pas à un
simple redémarrage. En cas de panne : `docker compose ps`, puis
`docker compose logs --no-color --tail=100 <service>`.

Les services exposés sont configurés pour une démonstration locale. Keycloak `start-dev`
et le trafic HTTP local ne constituent pas une configuration de production publique.

## Documentation

- [Installation Windows](INSTALLATION_WINDOWS.md) : installation, configuration et mises à jour.
- [Guide d’exploitation](GUIDE.md) : supervision, maintenance et procédures techniques.
- [Tests et validation](VALIDATION.md) : contrôles automatiques, rapports et exécutions CI.
