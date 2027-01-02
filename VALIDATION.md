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
| Lecture JSON du test PowerShell       | Douze cas réussis sous PowerShell 7.4.13 : réponses objet et listes vides/un/deux éléments, en mode natif et avec le comportement 5.1 reproduit |
| Disponibilité au démarrage | Sept tests réussis du helper PowerShell contre un serveur HTTP local : 503 transitoire/persistant, connexion coupée, refus 401/404, stabilité et POST unique |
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

## Validation sur le PC Windows

La version fonctionnelle `eb58e8a` a été exécutée sur le PC Windows le 2 janvier
2027. Les sorties PowerShell reçues et le parcours manuel confirmé établissent les
résultats suivants :

| Vérification réelle | Résultat constaté |
| --- | --- |
| Construction des images | Huit images applicatives et l’image Loki corrigée construites avec Docker |
| Démarrage complet | Vingt conteneurs durables démarrés ; trois tâches d’initialisation terminées ; deux instances Déclarations présentes |
| REST, Feign, JWT et autorisations | `Verifier_LostLoop.ps1` réussi, y compris refus 401 anonyme et 403 étudiant sur la décision |
| Idempotence | Rendez-vous rejoué sans doublon et confirmation répétée sans changement de date |
| Propagation Kafka | Événement outbox publié, déclarations clôturées et correspondances actives retirées ; résultat PASS du parcours |
| Métriques, traces et logs | `verifier_observabilite.py` réussi : huit cibles Java, trace Gateway → Matching → Déclarations, logs corrélés et dashboard Grafana |
| Interface et vraie authentification | Parcours manuel confirmé : connexion Salim, déclarations, correspondance, réclamation, décision du gestionnaire, rendez-vous et remise confirmée |
| Persistance | `docker compose down`, puis `docker compose up -d --wait` réussis ; déclarations et remise confirmée toujours présentes après reconnexion |

Les rapports `verification.local.json` et `observability.local.json` sont générés
sur ce PC après réussite. Ils restent locaux et ne contiennent ni token ni mot de
passe. Ils ne sont pas remplacés par des résultats préremplis dans les archives.

Les corrections validées concernent le runtime de la sonde Loki, le chemin de
stockage Alloy accessible à l’UID 10001 et l’énumération des réponses JSON dans le
test Windows PowerShell 5.1. Elles conservent les volumes et l’exécution non
privilégiée des collecteurs.

## Vérifications et publication restantes

La branche a été publiée et la première [exécution GitHub Actions](https://github.com/zizoman02/LostLoop/actions/runs/53311785406)
sur `d4e5307` a réussi le job `verify` : tests Java, frontend, outils et configurations.
Le job `integration` a construit et démarré la pile complète, puis a échoué sur le
premier appel authentifié à `/api/declarations`, avec un HTTP 503 immédiatement
après le démarrage. Ce résultat est compatible avec le délai de convergence du
routage Eureka ; il ne constitue pas une validation de l’intégration distante.

Le script attend désormais la disponibilité stable des quatre routes par des GET
authentifiés avant de créer les données : limite de 180 secondes, dont 35 secondes
de stabilité. Les 4xx ne sont pas masqués et les écritures ne sont pas réessayées.
Les tests de cette attente réussissent contre un serveur HTTP local. Le workflow
ajoute les logs des services lors d’un échec. La nouvelle exécution distante reste
à confirmer ; aucun succès d’intégration n’est annoncé avant son résultat.

Le pipeline vérifie aussi l’observabilité et le parcours navigateur automatisé.
Les images GHCR ne sont publiées qu’après réussite sur `main`.

Le parcours navigateur sur la pile réelle a été validé manuellement. Le test
Playwright réel `frontend/e2e/journey.spec.js` reste à exécuter automatiquement sur
le PC ou dans la CI ; les quatre tests avec doublures déjà exécutés sont distincts.
Les mesures p95 et les essais de panne de la pile complète décrits dans `GUIDE.md`
restent à relever s’ils sont réalisés. Les tests Java de reprise et de circuit
breaker déjà réussis utilisent un vrai serveur HTTP de test, sans arrêter les
conteneurs de cette installation.

L’environnement de préparation dispose de Java, Node et d’un navigateur, mais pas
de moteur Docker. Les validations Docker ci-dessus proviennent du PC Windows.
Aucun succès du job d’intégration distante ni publication GHCR n’est présenté
comme déjà acquis.

## Limites du prototype

Keycloak tourne en mode développement et les accès sont locaux. Les exemples de
compte sont des identités de démonstration ; les secrets sont générés dans `.env`.
L’outbox fournit une publication au moins une fois avec déduplication métier, pas
une garantie globale « exactly once ». Les mises à jour Kafka sont asynchrones.
Les traces de l’outbox démarrent dans le contexte du job, distinct de la requête HTTP.
