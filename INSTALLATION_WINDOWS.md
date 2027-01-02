# Installer LostLoop sous Windows

## Prérequis

- Git ;
- Docker Desktop avec les conteneurs Linux activés ;
- PowerShell ;
- ports 8761, 8888, 8080, 9000, 8088, 3000 et 9090 disponibles.

Python 3 permet d’exécuter les contrôles de télémétrie. Node 24 permet de lancer
les tests du navigateur. Java et React sont compilés dans les images Docker.

## Récupérer les sources

Dans PowerShell, avec un dossier de destination disponible :

```powershell
git clone -b main https://github.com/zizoman02/LostLoop.git D:\LostLoop
cd D:\LostLoop
```

Une archive ZIP peut également être extraite. Le dossier de travail doit contenir
`docker-compose.yml` et `Initialiser_LostLoop.ps1`.

## Configurer et démarrer

Démarrer Docker Desktop, puis exécuter depuis le dossier du projet :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
docker compose ps -a
```

Le script génère les secrets manquants dans `.env` et active les profils
`observability,replicas`. Les secrets déjà présents sont conservés.
La construction et le téléchargement des images peuvent prendre plusieurs minutes.

La pile comprend 20 conteneurs durables et trois tâches d’initialisation.
Les tâches `logs-init`, `observability-init` et `realm-setup` se terminent avec le code 0.

## Accès

| Adresse | Service |
| --- | --- |
| http://localhost:8088 | Interface LostLoop |
| http://localhost:3000 | Grafana |
| http://localhost:8761 | Eureka |
| http://localhost:8080 | Keycloak |
| http://localhost:9090 | Prometheus |

Les comptes étudiants sont `salim` et `zineddine`. Le compte de gestion est
`gestionnaire`. Les comptes d’administration Grafana et Keycloak utilisent `admin`.

```powershell
notepad .env
```

| Variable | Utilisation |
| --- | --- |
| `STUDENT_PASSWORD` | Comptes étudiants |
| `MANAGER_PASSWORD` | Compte gestionnaire |
| `GRAFANA_ADMIN_PASSWORD` | Administration Grafana |
| `KEYCLOAK_ADMIN_PASSWORD` | Administration Keycloak |

## Vérifier les services

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
python .\outils\verifier_observabilite.py
```

Les résultats sont écrits dans `verification.local.json` et
`observability.local.json` après réussite des contrôles.
Le parcours utilise des données de test.

## Mettre à jour un clone Git

Les modifications locales doivent être enregistrées avant la mise à jour.

```powershell
cd D:\LostLoop
git fetch origin
git switch main
git pull --ff-only origin main
docker compose up --build -d --wait
```

Les données sont conservées dans les volumes du projet Compose `lostloop`.

## Arrêt et diagnostic

```powershell
docker compose down
docker compose ps -a
docker compose logs --no-color --tail=100
```

`docker compose down` conserve les volumes. `docker compose down -v` les supprime.
Les procédures de maintenance figurent dans [GUIDE.md](GUIDE.md).
