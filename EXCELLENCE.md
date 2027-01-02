# Pistes d’excellence — réalisation et démonstration

Toutes les catégories de pistes du mail sont couvertes par une implémentation dans
cette branche. Le mail propose des choix de technologies et de patterns : il ne faut
pas installer chaque framework ou chaque broker simultanément.

| Piste                     | Choix et code                                                                 | Preuve à obtenir sur l’installation                                               |
| ------------------------- | ----------------------------------------------------------------------------- | --------------------------------------------------------------------------------- |
| Frontend léger            | React/Vite dans `frontend`, parcours étudiant/gestionnaire, rendu adaptatif   | Connexion, déclaration, réclamation, décision et remise dans le navigateur        |
| Monitoring                | Actuator/Micrometer, Prometheus, dashboard Grafana, règles d’alerte           | Huit instances Java disponibles avec la réplication, métriques et latence réelles |
| Logs centralisés          | Logs JSON + Alloy + Loki, sans socket Docker                                  | Une requête métier retrouvée dans Grafana, avec son traceId                       |
| Traces distribuées        | OpenTelemetry, instrumentation Gateway/Feign/Kafka, Tempo                     | Une trace Gateway → Matching → Déclarations et son lien depuis Loki               |
| Authentification          | Keycloak/OIDC, JWT, PKCE, autorisations Gateway + services                    | 401 anonyme, 403 étudiant sur décision, accès privé aux preuves                   |
| Patterns avancés          | Circuit Breaker, reprise des GET, Kafka, outbox, déduplication, idempotence   | Panne temporaire/persistante, circuit ouvert, double confirmation et rejeu        |
| Configuration centralisée | Config Server, dépôt Git de configurations                                    | Configuration récupérée, URL Eureka interne, secrets absents du dépôt             |
| CI/CD                     | GitHub Actions, parcours Compose et navigateur, publication GHCR après succès | Exécution verte de la CI puis images du commit dans GHCR                          |

La reprise s’applique à un GET technique, pas à toute une opération qui écrit en base.
L’outbox évite de perdre une restitution déjà enregistrée quand Kafka est momentanément
indisponible. La déduplication garantit des effets métier idempotents ; elle n’est pas
présentée comme une livraison réseau « exactly once ».

## Vérifier en quelques commandes

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\Initialiser_LostLoop.ps1
docker compose up --build -d --wait
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
python .\outils\verifier_observabilite.py
```

Lancer ensuite le front sur http://localhost:8088 et Grafana sur http://localhost:3000.
Avec Node 24 installé, les tests navigateur complets se lancent ainsi :

```powershell
cd frontend
npm ci
npx playwright install chromium
npm run test:e2e
cd ..
```

Ces tests utilisent des données fictives explicitement créées pour la validation.
Les rapports contiennent les résultats observés de l’exécution, sans token ni mot de passe.

## Essais de panne et de persistance

Les tests suivants se font sur vos seules données de démonstration :

1. **Persistance** : relever l’identifiant d’une déclaration, exécuter
   `docker compose restart declaration-service declaration-2`, puis retrouver cette déclaration.
2. **Dépendance indisponible** : arrêter les deux instances avec
   `docker compose stop declaration-service declaration-2`, puis lancer un matching.
   Attendre une réponse 503, sans validation fictive. Redémarrer avec
   `docker compose start declaration-service declaration-2`, laisser Eureka se mettre
   à jour, puis relancer après fermeture du circuit.
3. **Kafka indisponible** : préparer un rendez-vous accepté, arrêter Kafka, confirmer
   la remise, puis observer l’outbox en attente. Redémarrer Kafka et attendre sa
   publication et la clôture. Ne pas supprimer les volumes pour cet essai.
4. **Deux instances** : appeler plusieurs fois `/api/declarations/instance` avec un JWT
   pour observer deux identifiants, puis vérifier les deux instances dans Eureka.
5. **Confidentialité** : connecter Zineddine dans une autre session et vérifier qu’il
   ne voit pas les preuves de Salim. Le gestionnaire dispose des droits de revue.

Les délais et les mesures de performance doivent être relevés pendant ces essais.
La sortie des tests Java et le contenu des fichiers de configuration ne prouvent pas
à eux seuls qu’un broker ou un conteneur a réellement été arrêté et redémarré.

## Utiliser les images publiées par la CI

Après publication de la branche, revue et fusion dans `main`, attendre le succès des
jobs `verify`, `integration` et `images`. Définir le préfixe réel du dépôt et le tag
`sha-` suivi du SHA complet de ce commit :

```powershell
$env:LOSTLOOP_IMAGE_PREFIX='ghcr.io/zizoman02/lostloop'
$env:LOSTLOOP_IMAGE_TAG='sha-REMPLACER_PAR_LE_SHA_COMPLET'
docker compose -f docker-compose.yml -f docker-compose.images.yml up -d --pull always --no-build --wait
```

L’accès aux images nécessite les droits GHCR correspondants. Aucun serveur cloud,
compte payant ou environnement public n’a été créé automatiquement. Ce pipeline livre
des images testées, puis le même Compose permet leur déploiement local reproductible.

## Repères pour expliquer au professeur

- **Gateway** : point d’entrée public ; elle route et filtre les accès.
- **Eureka** : annuaire des instances ; il ne transporte pas les requêtes métier.
- **Feign** : client HTTP Java déclaratif ; le nom de service est résolu grâce à Eureka.
- **Config Server** : paramètres communs versionnés ; les secrets viennent de l’environnement.
- **JWT / PKCE** : le serveur valide le token ; le navigateur se connecte sans secret client.
- **Circuit Breaker** : coupe temporairement les appels vers une dépendance en panne.
- **Retry** : deuxième essai limité d’une lecture technique transitoirement en échec.
- **Outbox** : état métier et événement sont enregistrés dans la même transaction locale.
- **Kafka** : propage ensuite la restitution, avec déduplication par les consommateurs.
- **Prometheus / Grafana** : collecter les métriques et les visualiser.
- **Loki / Alloy** : centraliser et interroger les logs.
- **Tempo / OpenTelemetry** : suivre une requête à travers les services.
- **CI/CD** : vérifier à chaque push, tester ensemble, puis publier les images après succès.
