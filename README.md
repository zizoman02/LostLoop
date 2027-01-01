# LostLoop — intégration Salim / Zineddine

Plateforme d’objets perdus, rapprochements, réclamations et restitutions sur un campus.
Cette branche complète le dépôt initial de Zineddine, commit `c9fd13a`, selon le cahier
des charges Phase 1 et le rappel de la prof. Le binôme Salim Jridi / Zineddine Mejri est autorisé.

## Répartition et code conservé

| Responsable prévu | Composants |
|---|---|
| Salim Jridi | `ms-declaration-service`, `ms-claim-service`, `ms-gateway`, validation |
| Zineddine Mejri | `ms-matching-service`, `ms-return-service`, `ms-eureka-server`, `ms-config-server` |
| Binôme | contrats, résilience, Compose, intégration, démonstration |

Les services Matching et Return et leurs contrats Feign proviennent du dépôt initial.
L’intégration conserve leur calcul de score et le parcours de restitution, et complète
les contrôles d’accès, contraintes concurrentes, événements et paramètres de déploiement.
Les trois autres composants applicatifs sont ajoutés sur cette branche.

Le détail des consignes couvertes, des contrôles exécutés et des vérifications
encore nécessaires est dans [VALIDATION.md](VALIDATION.md).

## Parcours métier

```mermaid
flowchart TD
    A[Étudiant] --> G[Gateway et JWT]
    H[Gestionnaire] --> G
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

Eureka fournit les adresses des services. Config Server fournit leurs paramètres.
Chaque service métier possède son propre PostgreSQL. La Gateway est le point d’entrée
des utilisateurs ; la communication Kafka intervient après confirmation de la remise.

## Préparer puis lancer sous Windows

Prérequis : Git et Docker Desktop démarré, conteneurs Linux. Les ports 8761, 8888,
8080 et 9000 doivent être libres, notamment si les anciens TPs tournent encore.

```powershell
cd D:\LostLoop-Salim
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
```

L’initialisation crée une fois les secrets dans `.env`, exclu de Git. Elle ne remplace
pas un fichier existant. Le lancement de toute l’architecture se fait ensuite avec
une seule commande Compose. La compilation Maven se fait dans les Dockerfiles :
aucun JAR à construire ou copier manuellement avant Docker.

| Accès Windows | Usage |
|---|---|
| `http://localhost:9000/api/...` | API métier, JWT obligatoire |
| `http://localhost:8761` | Eureka, interface technique locale |
| `http://localhost:8888` | Config Server, accès technique local |
| `http://localhost:8080` | Keycloak, realm `lostloop` |

Les quatre API métier et les quatre bases PostgreSQL restent sur le réseau interne.
Chaque service possède sa propre base, son compte et son mot de passe. Les volumes
conservent les données. `docker compose down` arrête l’ensemble sans effacer ces volumes.
`down -v` efface les données : il ne sert pas à un simple redémarrage.

## Contrats REST publics

| Service | Requêtes principales |
|---|---|
| Déclarations | `POST /api/declarations`, `GET /api/declarations?type=&categorie=`, `GET /api/declarations/{id}`, `PATCH /api/declarations/{id}` |
| Matching | `POST /api/matches?lostId=`, `GET /api/matches?declarationId=`, `GET /api/matches/{id}` |
| Réclamations | `POST /api/claims`, `GET /api/claims/{id}`, `GET /api/claims?demandeurId=`, `PATCH /api/claims/{id}/decision` |
| Restitutions | `POST /api/returns?claimId=&slot=&pointAccueil=` avec `Idempotency-Key`, `GET /api/returns/{id}`, `GET /api/returns?claimId=`, `PATCH /api/returns/{id}/complete` |

Les routes internes sont identiques sans `/api`. Les attributs Déclaration `category`,
`location`, `date`, `status`, `auteurId` et la décision `ACCEPTEE` correspondent aux DTO
de Zineddine. La query string de filtre reste `categorie`. Le score n’est jamais une
preuve de propriété : le gestionnaire prend une décision motivée.

Exemple de déclaration :

```json
{"type":"PERDU","category":"Telephone","description":"Telephone noir, exemple fictif","location":"Bibliotheque","date":"2027-01-01"}
```

Exemple de réclamation :

```json
{"lostId":1,"foundId":2,"proof":"Detail confidentiel fictif justifiant la propriete"}
```

Exemple de décision, uniquement par le gestionnaire :

```json
{"decision":"ACCEPTEE","motif":"Justificatif examine et coherent"}
```

La modification d’une déclaration attend ses nouveaux champs et sa `version` courante.
La clôture après remise n’est pas un champ librement modifiable par un étudiant.

## Authentification et confidentialité

Keycloak est fourni en mode développement local, pour ce prototype. Les utilisateurs
humains `salim` (uid 101), `zineddine` (uid 102) et `gestionnaire` (uid 900) utilisent
les mots de passe `STUDENT_PASSWORD` et `MANAGER_PASSWORD` du fichier privé `.env`.
L’administration Keycloak utilise `admin` et `KEYCLOAK_ADMIN_PASSWORD`.

Dans Postman, configurer OAuth 2.0 / Authorization Code avec PKCE S256 :

- client : `lostloop-postman`, sans secret ; scope : `openid lostloop-api` ;
- autorisation : `http://localhost:8080/realms/lostloop/protocol/openid-connect/auth` ;
- token : `http://localhost:8080/realms/lostloop/protocol/openid-connect/token` ;
- callback : `https://oauth.pstmn.io/v1/callback`.

Gateway et les services valident signature, issuer, audience et expiration. L’identité
applicative `uid` est lue dans le JWT signé, jamais dans un identifiant de demandeur
fourni librement dans le JSON. Les preuves ne sont lisibles que par leur demandeur
ou un gestionnaire. Les confirmations et décisions exigent le rôle gestionnaire.
Les en-têtes Bearer sont transmis aux appels Feign ; le logging Feign est désactivé.

Les clients confidentiels `test-etudiant` et `test-gestionnaire` sont des identités
d’automatisation réservées aux données fictives de démonstration. Leurs secrets restent
dans `.env`. Ils permettent les tests reproductibles sans simuler une connexion humaine.
Ils ne remplacent pas les utilisateurs humains ni un mécanisme d’inscription réel.

## Résilience et concurrence

Au moins quatre appels interservices sont présents : Matching vers Déclarations,
Réclamations vers Déclarations, et Restitutions vers Réclamations puis Déclarations.
Les timeouts sont 500 ms de connexion et 800 ms de lecture. Les circuits utilisent
une fenêtre de 10 appels, minimum 5, seuil 50 %, pause 10 s et 2 essais en demi-ouvert.
Les erreurs 4xx sont propagées et ignorées par les compteurs de panne ; une panne réseau
ou un circuit ouvert produit 503, sans validation ou programmation fictive.

Les écritures HTTP ne sont pas automatiquement réessayées. Les contraintes uniques en
base interdisent deux réclamations acceptées et deux restitutions actives pour le même
objet. Une réclamation ne peut programmer qu’une restitution. Une clé d’idempotence
réutilisée avec un contenu différent produit 409. Les confirmations simultanées sont
sérialisées par un verrou de ligne et ne créent qu’un événement outbox.

## Kafka et persistance des événements

`PATCH /returns/{id}/complete` enregistre `TERMINE` et l’événement outbox dans la
même transaction PostgreSQL. Un producteur périodique publie `ObjetRestitue` sur
`objets.restitues.v1`. Kafka arrêté, la remise reste enregistrée et l’événement reste
à publier. Un envoi peut être répété après une panne : ce n’est pas une garantie
« exactly once ». Les consommateurs mémorisent `eventId` dans leur propre base.
Ils clôturent les déclarations et retirent les correspondances dans la même transaction
que cette mémorisation. Le payload n’inclut pas la preuve ni les coordonnées personnelles.

## Configuration, métriques et tests

Le socle est aligné sur le Word : Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.3.
`config-repo` était un gitlink sans `.gitmodules` ni contenu récupérable. Il contient
maintenant de vrais fichiers suivis par le dépôt principal. Le Dockerfile Config Server
en fabrique un snapshot Git local avec branche `main` ; le serveur utilise bien le backend
Git. Après modification des configurations, reconstruire Config Server et redémarrer les
clients pour les recharger. Les secrets restent dans les variables d’environnement.

Pour une deuxième instance Déclarations :

```powershell
docker compose --profile replicas up --build -d --wait
```

Appeler plusieurs fois `GET /api/declarations/instance` avec un JWT pour observer les
identifiants d’instances. Les deux instances partagent `declaration_db`, qui appartient
au même service logique.

Pour les métriques :

```powershell
docker compose --profile observability up -d prometheus
```

Prometheus est sur `http://localhost:9090`. Observer disponibilité, latence, erreurs,
circuits Resilience4j et `lostloop_outbox_pending`. La mise en place d’un backend de
traces OpenTelemetry reste une extension distincte ; ne pas la présenter comme validée.

Tests Java : `mvn verify`. Les tests utilisent H2, pas les bases de démonstration.
Parcours réel REST / Feign / sécurité / Kafka, une fois Compose opérationnel :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
```

Le fichier `verification.local.json` est écrit uniquement après réussite des contrôles.
Il ne contient pas de token. Pour les objectifs de performance, l’outil facultatif
`outils/mesurer_performance.py` mesure réellement 100 lectures avec 10 workers ; il
n’invente pas de résultats. Les captures, essais de panne, persistance après redémarrage
et mesures chiffrées doivent être réalisés sur l’installation qui sera présentée.

## Intégrer dans le dépôt du binôme

La branche d’intégration conserve l’historique initial de Zineddine. Après revue et tests
sur votre machine, publier une branche puis ouvrir une pull request vers `main`.
Un accès collaborateur au dépôt est nécessaire pour pousser directement une branche.
Le workflow GitHub Actions exécute `mvn verify` et vérifie la syntaxe Compose à chaque push
ou pull request. Le code d’intégration local n’a pas été poussé automatiquement sur GitHub.
