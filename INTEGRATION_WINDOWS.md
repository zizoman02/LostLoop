# Récupérer la version complète et lancer LostLoop

La version Excellence contient le code, le front et toute l’infrastructure. Le bundle
conserve aussi l’historique Git du dépôt de Zineddine. La branche est
`salim/integration-lostloop`. Les anciens TPs restent séparés de LostLoop.

## Nouvelle récupération

Télécharger `LostLoop_Excellence.bundle` dans Téléchargements. Avec Git installé,
ouvrir PowerShell et utiliser un nouveau dossier :

```powershell
git clone -b salim/integration-lostloop "$env:USERPROFILE\Downloads\LostLoop_Excellence.bundle" D:\LostLoop-Excellence
cd D:\LostLoop-Excellence
git remote set-url origin https://github.com/zizoman02/LostLoop.git
```

Ne pas effacer un dossier existant pour refaire le clone. Si le navigateur a renommé
le fichier téléchargé, adapter son nom dans la première commande.

L’archive ZIP fournit les mêmes sources, sans l’historique Git. Le bundle est conseillé
pour poursuivre le travail dans le dépôt du binôme.

## Mise à jour d’une copie déjà récupérée

Si la première intégration est déjà dans `D:\LostLoop-Salim`, conserver ce dossier.
Vérifier d’abord `git status --short`. Si vous avez modifié des fichiers, conserver ou
committer ces modifications avant de poursuivre ; ne pas faire de reset forcé.
Depuis la branche d’intégration sans modifications en attente :

```powershell
cd D:\LostLoop-Salim
git switch salim/integration-lostloop
git fetch "$env:USERPROFILE\Downloads\LostLoop_Excellence.bundle" salim/integration-lostloop
git merge --ff-only FETCH_HEAD
```

Si Git refuse l’avance rapide, s’arrêter et examiner les commits. Le script
d’initialisation ci-dessous complète `.env` sans écraser les secrets précédents.
La tâche Keycloak de Compose configure le client web même sur un realm existant.

## Lancement

Démarrer Docker Desktop en conteneurs Linux. Arrêter les anciens TPs occupant 8761,
8888, 8080 ou 9000. Les ports 8088, 3000 et 9090 doivent aussi être libres.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
docker compose ps
```

Le premier démarrage télécharge les images et compile. Attendre la fin. Les trois
tâches `logs-init`, `observability-init` et `realm-setup` doivent se terminer avec
le code 0 ; les 20 autres conteneurs doivent rester en fonctionnement.

- Interface : http://localhost:8088 ; comptes `salim`, `zineddine`, `gestionnaire`.
- Grafana : http://localhost:3000 ; compte `admin`.
- Les mots de passe correspondants sont dans votre `.env` privé, à lire localement.
- Eureka : http://localhost:8761 ; deux instances Déclarations sont attendues.

Les profils complets sont activés par `COMPOSE_PROFILES=observability,replicas` dans
`.env`. Les données restent dans les mêmes volumes du projet Compose `lostloop`.

## Vérification guidée

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
python .\outils\verifier_observabilite.py
```

Le deuxième outil nécessite Python 3. Il valide des données réellement collectées.
Le premier écrit `verification.local.json` après réussite ; le second écrit
`observability.local.json`. Aucun token ni mot de passe n’est enregistré.

Pour les tests navigateur, installer Node 24 puis :

```powershell
cd frontend
npm ci
npx playwright install chromium
npm run test:e2e
cd ..
```

Le parcours réel crée des données fictives de test. Les autres contrôles de panne,
persistance, répartition et performance sont décrits dans `EXCELLENCE.md`.

## Diagnostic

```powershell
docker compose ps -a
docker compose logs --no-color --tail=100
```

Lire les messages avant de les partager et retirer tout secret éventuel. Ne pas
supprimer les volumes pour corriger un démarrage. `docker compose down` conserve les
données ; `docker compose down -v` les efface.

## Publication dans le dépôt du binôme

Après revue et validation, avec un accès collaborateur au dépôt :

```powershell
git push -u origin salim/integration-lostloop
```

Ouvrir une pull request vers `main`. Le workflow vérifie le code et la pile complète.
Après fusion et réussite des tests sur `main`, les images sont publiées dans GHCR.
La visibilité et les droits de ces images se gèrent sur GitHub. Aucune branche
n’a été publiée ni fusionnée automatiquement pendant cette préparation.
