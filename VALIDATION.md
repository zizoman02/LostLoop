# État de la version d’intégration

Cette version part du commit `c9fd13a` du dépôt de Zineddine. Elle est préparée sur
une branche distincte, sans publication automatique ni modification de `main`.
Le binôme est autorisé par la prof, selon la confirmation de Salim.

## Correspondance avec les consignes

| Demande | Code fourni |
|---|---|
| Au moins un MS métier par étudiant | Salim : Déclarations + Réclamations ; Zineddine : Matching + Restitutions |
| 3 à 5 MS métier | Quatre services, plus Gateway, Eureka et Config Server |
| Base propre à chaque MS | Quatre PostgreSQL séparés et quatre volumes persistants |
| API REST et appels entre MS | Contrôleurs REST ; quatre dépendances Feign avec découverte Eureka |
| Gateway et sécurité | Routage `lb://`, JWT Keycloak, rôles et contrôles de propriété |
| Configuration centralisée | Config Server et fichiers `config-repo` versionnés, snapshot Git dans l’image |
| Gestion des pannes | Timeouts, circuit breakers et réponses 503 sans faux succès |
| Docker et lancement unique | Dockerfiles multiétages et Compose avec dépendances et healthchecks |
| Événement métier Kafka | `ObjetRestitue`, outbox transactionnelle, deux consommateurs avec déduplication |
| Monitoring | Actuator, Prometheus et compteur des événements restant à publier |
| CI | Workflow Maven et validation Compose sur push/pull request |

Le score de matching reste déterministe. La preuve reste privée, la décision est
humaine et motivée, et les confirmations de remise sont idempotentes. Aucun paiement,
reconnaissance faciale ni service de livraison n’a été ajouté.

## Vérifications réellement exécutées

- Compilation et packaging des sept modules avec Java 21, Boot 4.1.1 et Cloud 2025.1.3.
- `verify` Maven : 19 tests, aucun échec et aucune erreur.
- Tests de confidentialité des réclamations, d’identité issue du JWT, de validation
  des entrées et de refus d’une création si une dépendance est indisponible.
- Contraintes uniques et confirmations simultanées testées en H2 ; transaction
  de confirmation et événement outbox vérifiés ensemble.
- Structure Compose validée avec le schéma officiel Compose Specification ; graphe
  de dépendances vérifié sans cycle et healthchecks présents pour les dépendances.
- Gateway exécutée en Java avec les fichiers de configuration fournis : santé HTTP
  200/UP et refus HTTP 401 d’une requête métier anonyme. Ce contrôle isolé ne valide
  pas encore le routage vers les conteneurs ni les jetons réels de Keycloak.

L’environnement de vérification dispose de Java, mais pas de moteur Docker. Les tests
H2 ne remplacent pas une exécution sur PostgreSQL avec tous les conteneurs. Le passage
de `docker compose config` est aussi inclus dans la CI, qui sera exécutée après publication.

## Validation à réaliser sur votre PC

Après le démarrage Docker, exécuter :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\outils\Verifier_LostLoop.ps1
```

Ce script contrôle le parcours REST/Feign, les droits JWT, l’idempotence et les effets
Kafka. Il écrit un résultat local seulement après réussite de tous ses contrôles.
Il faut également vérifier les enregistrements Eureka, la persistance après redémarrage,
la répartition entre deux instances et les essais de panne avant la démonstration.

Les objectifs p95 ne sont pas encore mesurés. L’outil Python fourni permet de produire
de vraies mesures. Un front-end et un backend de traces OpenTelemetry restent des
extensions ; ils ne sont pas présentés comme réalisés. Postman est utilisable pour
les API, comme l’autorise le mail.

La présentation finale, les captures de votre exécution et la remise au professeur
restent à préparer après cette validation. Les captures ne doivent pas afficher de
tokens, mots de passe ni preuves privées.
