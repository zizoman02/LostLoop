# Récupérer la branche et lancer LostLoop

Le fichier `LostLoop_Integration.bundle` contient le code et l’historique Git de la
branche d’intégration. Aucun ancien TP n’est à copier dans ce projet. Les services
Student/Reservation/Candidats/Jobs restent des exercices distincts.

## 1. Récupération

Télécharger le bundle dans le dossier Téléchargements Windows. Ouvrir PowerShell.
Git doit être installé et `D:\LostLoop-Salim` doit être un nouveau dossier :

```powershell
git clone -b salim/integration-lostloop "$env:USERPROFILE\Downloads\LostLoop_Integration.bundle" D:\LostLoop-Salim
cd D:\LostLoop-Salim
git remote set-url origin https://github.com/zizoman02/LostLoop.git
```

Si le dossier existe déjà, choisir un autre nom de dossier libre. Ne pas supprimer
un dossier contenant du travail. Si le navigateur a renommé le téléchargement,
adapter le nom du bundle dans la première commande.

L’archive ZIP contient les mêmes sources, mais pas l’historique Git. Le bundle est
donc le choix conseillé pour travailler sur la branche du binôme.

## 2. Démarrage

Démarrer Docker Desktop en mode conteneurs Linux. Arrêter les anciens TPs qui occupent
8761, 8888, 8080 ou 9000. Puis, dans le dossier du projet :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
docker compose ps
```

Le premier lancement télécharge les images et compile les services. Garder la fenêtre
ouverte jusqu’à la fin. L’initialisation génère `.env` une seule fois ; ne pas le
partager, le pousser dans Git ni régénérer ses secrets à chaque démarrage.

Si Docker annonce une erreur, relever le nom du service puis ses logs :

```powershell
docker compose logs --no-color --tail=100
```

Lire les messages avant de les partager et retirer tout secret éventuel. Ne pas
utiliser de commande d’effacement des volumes pour corriger une simple erreur de démarrage.

## 3. Parcours de vérification

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
```

Le script crée des exemples fictifs, fait les appels par la Gateway et vérifie la
clôture Kafka. En cas de succès, il affiche un message vert et écrit
`verification.local.json`. Il faut ensuite réaliser les essais complémentaires
énumérés dans `VALIDATION.md` avant la présentation.

## 4. Publication dans le dépôt du binôme

Après votre revue et vos essais locaux, avec un accès collaborateur accordé par
Zineddine, la branche peut être publiée :

```powershell
git push -u origin salim/integration-lostloop
```

Ouvrir ensuite une pull request sur GitHub vers `main` pour revoir les changements
ensemble et laisser la CI s’exécuter. Cette publication et cette fusion n’ont pas
été réalisées automatiquement.
