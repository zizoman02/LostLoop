# Tests et validation

Les contrôles couvrent les règles métier, les autorisations, les échanges entre
services, la persistance et la télémétrie de LostLoop.

## Pipeline CI/CD

Le workflow [Verify LostLoop](https://github.com/zizoman02/LostLoop/actions/workflows/verify.yml)
exécute trois phases :

| Job | Contrôles |
| --- | --- |
| `verify` | Compilation Java, tests, build React, outils PowerShell/Python et configuration des conteneurs |
| `integration` | Démarrage Docker, parcours REST, Kafka, observabilité et parcours navigateur |
| `images` | Construction et publication des neuf images dans GHCR après succès sur `main` |

Exécution de référence : [CI réussie pour `cf8a72d`](https://github.com/zizoman02/LostLoop/actions/runs/53334553249).
Les deux phases de tests et les neuf publications d’images sont réussies.

## Couverture des tests

| Domaine | Contrôles |
| --- | --- |
| Java | 29 tests : règles métier, accès, contraintes d’unicité, concurrence, idempotence et rejeu d’événements |
| Résilience HTTP | Reprise limitée des GET, refus 404 non réessayé, indisponibilité et circuit ouvert |
| Frontend | Tests JavaScript, build de production et formulaires étudiant/gestionnaire |
| Navigateur | Rendu adaptatif, contrats UI avec doublures OIDC/API et parcours complet avec les services réels |
| Réponses JSON | Objets et listes vides/un/deux éléments, avec comportements PowerShell natif et compatible 5.1 |
| Disponibilité | 503 transitoire ou persistant, connexion interrompue, refus 401/404, stabilité des routes et écriture unique |
| Keycloak | Création et mise à jour du client web sans modification des comptes existants |
| Télémétrie | Cibles Prometheus, trace distribuée, logs corrélés et dashboard Grafana |

Les tests Java utilisent H2. Le job `integration` utilise les bases PostgreSQL,
le broker Kafka et le serveur Keycloak démarrés par Docker Compose. Les tests
navigateur avec doublures sont distincts du parcours exécuté sur la pile réelle.

## Parcours automatique

Après le démarrage des services :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
python .\outils\verifier_observabilite.py
```

Le parcours REST vérifie :

- le refus des appels anonymes ;
- la création des déclarations et des correspondances ;
- le dépôt d’une réclamation et les droits de décision ;
- les appels OpenFeign ;
- la programmation idempotente du rendez-vous ;
- la confirmation idempotente de la remise ;
- la publication Kafka, la clôture et le retrait des correspondances actives.

Le contrôle d’observabilité vérifie les huit cibles Java, une trace
Gateway → Matching → Déclarations, ses logs corrélés et le dashboard.

Le test de disponibilité précède les créations. Il sonde les routes par GET,
avec une limite de 180 secondes et une fenêtre de stabilité de 35 secondes.
Une erreur 4xx interrompt immédiatement cette phase ; les écritures métier
ne sont pas réessayées.

## Tests du navigateur

Prérequis : Node 24, services Docker démarrés et identifiants locaux dans `.env`.

```powershell
cd frontend
npm ci
npx playwright install chromium
npm run test:e2e
cd ..
```

Le parcours réel couvre les connexions étudiant et gestionnaire, les déclarations,
la correspondance, la preuve, la décision, le rendez-vous et la remise confirmée.
Il utilise des données de test et vérifie aussi l’affichage mobile.

## Rapports

| Fichier | Contenu |
| --- | --- |
| `verification.local.json` | Résultats du parcours métier et identifiants des ressources testées |
| `observability.local.json` | Résultats des contrôles de métriques, traces et logs |
| `performance.local.json` | Mesures produites par l’outil de performance |

Les deux premiers rapports sont écrits après réussite des contrôles concernés.
Ils ne contiennent ni token ni mot de passe. Le workflow conserve les rapports
et les résultats Playwright dans l’artefact `lostloop-validation`.

## Persistance et mesures

La conservation des déclarations et des restitutions après `docker compose down`
puis `docker compose up -d --wait` a été vérifiée sur Windows.

Les mesures de performance dépendent de l’installation et de la charge. L’outil
`outils/mesurer_performance.py` produit les temps observés et la latence p95 ;
les valeurs doivent être lues dans le rapport correspondant.

L’outbox assure une publication au moins une fois avec déduplication métier.
Les traitements Kafka sont asynchrones. La publication de l’outbox possède son
propre contexte de trace, distinct de la requête HTTP qui confirme la remise.
