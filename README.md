# Projet - Systèmes Distribués
## Partie 1 : Mise en place des microservices

Cette partie porte sur la mise en place des premiers éléments de l'architecture microservices du projet. Elle comprend le développement de Customer-Service et EBank-Service, leur communication avec OpenFeign, ainsi que la configuration de la Gateway et du Discovery Service.

### 1. Customer-Service et EBank-Service

Le service Customer-Service permet de gérer les informations des clients à travers des API REST. Le service EBank-Service permet de gérer les comptes et de récupérer les informations des clients lorsque cela est nécessaire.

Les endpoints des deux services ont été testés.

![Customer-Service](img.png)

![EBank-Service](images/img_1.png)

![Tests des services](images/img_2.png)

### 2. Documentation avec Swagger UI

Swagger UI permet de consulter les endpoints disponibles et de tester les API REST directement depuis le navigateur.

![Documentation Swagger - 1](images/1.PNG)

![Documentation Swagger - 2](images/2.PNG)

![Documentation Swagger - 3](images/3.PNG)

![Documentation Swagger - 4](images/4.PNG)

### 3. Gateway et Discovery Service

Spring Cloud Gateway sert de point d'entrée pour accéder aux services. Le Discovery Service, basé sur Eureka, permet aux services de s'enregistrer et de se découvrir dynamiquement.

La configuration comprend des routes statiques et dynamiques pour acheminer les requêtes vers les services concernés.

![Configuration statique](images/5%20-%20conf%20stattique.PNG)

![Configuration de la Gateway](images/6.PNG)

![Configuration dynamique](images/7%20-%20conf%20dynamique.PNG)

### 4. Communication avec OpenFeign

OpenFeign est utilisé pour établir la communication entre EBank-Service et Customer-Service à travers des appels REST déclaratifs. Cela permet à EBank-Service de récupérer les informations d'un client sans gérer manuellement les requêtes HTTP.

![Configuration OpenFeign](images/8-%20open%20feign.PNG)

![Test OpenFeign](images/8%20-2.PNG)

### 5. Gestion des pannes avec Resilience4j

Resilience4j permet de mettre en place le pattern Circuit Breaker pour gérer les échecs des appels entre les services.

Lorsque Customer-Service devient indisponible, le Circuit Breaker peut interrompre temporairement les appels afin d'éviter de répéter les requêtes vers un service en panne, selon la configuration définie.

![Circuit Breaker en cas de panne](images/9-%20resilience%20en%20panne.PNG)

## Partie 2 : Mise en place de l'agent AI
![img_1.png](img_1.png)

### 1. Documentation swagger
![img_2.png](img_2.png)

### 2. MCP Tool calling

Avec Customer service
![img_3.png](img_3.png)

Avec Ebank Service
![img_4.png](img_4.png)

Creation d'un serveur discord 
![img_5.png](img_5.png)

Le Bot discord
![img_6.png](img_6.png)

Le Bot Telegram
![img_7.png](img_7.png)

## Partie 3 : Client Angular

La liste des clients : 

![img_8.png](img_8.png)

Test de chatbot :

![img_9.png](img_9.png)

![img_10.png](img_10.png)

![img_11.png](img_11.png)

Test de l'historique de conversation

![img_12.png](img_12.png)

Creation d'un nouveau compte

![img_13.png](img_13.png)

## Partie 4 : Parcours de demandes de crédit

Cette section documente les deux parcours de dépôt ajoutés : l'espace Angular du client et le bot Telegram. Le service `credit-service` enregistre les demandes des deux canaux, leur attribue une référence et publie un événement Kafka après l'enregistrement.

### Prérequis et limites connues

- Utiliser un JDK compatible avec Java 21 pour les microservices et Node.js/npm compatibles avec le projet Angular.
- Les configurations locales du bot référencent `GROQ_API_KEY`, `TELEGRAM_TOKEN` et `DISCORD_TOKEN`. Définir les valeurs dans l'environnement local ou dans les Run Configurations d'IntelliJ; ne jamais les ajouter au dépôt.
- Le service de crédit valide les JWT avec le realm `ebank` de Keycloak. Angular utilise le client public `ebank-angular` avec PKCE; aucun secret client n'est nécessaire côté navigateur.
- Le bot utilise le flux OAuth2 `client_credentials` pour appeler MCP et consommer un code Telegram. Son secret doit rester dans `KEYCLOAK_BOT_CLIENT_SECRET` dans la configuration locale d'IntelliJ.
- Pour vérifier la publication Kafka, le broker doit être disponible à `localhost:9092`, ou son adresse doit être fournie dans `KAFKA_BOOTSTRAP_SERVERS`. Le sujet de création est `credit-request-events`. Aucun fichier Compose ou script de démarrage Kafka n'est fourni dans le dépôt.
- Le service de crédit utilise actuellement une base H2 en mémoire. Les demandes, codes et associations Telegram sont donc perdus à l'arrêt du service.
- La Gateway refuse les requêtes API sans JWT (sauf le health check). Le service de crédit vérifie également chaque jeton et exige le rôle `Client` pour les parcours client; MCP et la consommation d'un code Telegram exigent le rôle technique `TELEGRAM_BOT`. Le sujet client provient du claim `sub` validé par Keycloak.
- Le bot est configuré pour joindre localement le service crédit sur `8059` (REST et MCP). Les adresses devront être adaptées si les services ne tournent pas sur la même machine.

### Authentification Keycloak locale

Depuis la racine du dépôt, définir un mot de passe administrateur local (non commité), puis lancer Keycloak et importer le realm :

```powershell
$env:KEYCLOAK_ADMIN_PASSWORD = Read-Host "Mot de passe administrateur Keycloak"
docker compose -f keycloak\compose.yaml up -d
```

Le realm `ebank` et le client Angular public sont importés depuis `keycloak\ebank-realm.json`. L'interface d'administration est disponible à `http://localhost:8080/admin` et le realm à `http://localhost:8080/realms/ebank`.

Dans le realm `ebank`, créer deux utilisateurs fictifs (`client-demo` et `advisor-demo`), définir leurs mots de passe dans Keycloak, puis leur attribuer respectivement les rôles realm `Client` et `Conseiller`. Ne pas utiliser de vrais comptes ou mots de passe.

Pour autoriser le bot, créer dans ce realm un client `ebank-bot` avec l'authentification client activée, le flux standard et les accès directs désactivés, et le flux `Service accounts roles` activé. Attribuer le rôle realm `TELEGRAM_BOT` à son compte de service. Copier le secret généré par Keycloak uniquement dans l'environnement local du bot. Dans IntelliJ, définir les variables suivantes dans les configurations d'exécution `credit-service` et `ebank-bot` :

```text
KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/ebank
```

Dans la configuration d'exécution `ebank-bot`, ajouter également :

```text
KEYCLOAK_BOT_CLIENT_ID=ebank-bot
KEYCLOAK_BOT_CLIENT_SECRET=<secret généré par Keycloak>
```

Dans la configuration de la Gateway, l'origine Angular est limitée à `http://localhost:4200`. Pour une autre origine locale, définir `ANGULAR_ALLOWED_ORIGIN` sans réintroduire de wildcard.

### API de décision conseiller (responsabilité B2)

Les routes conseiller sont protégées par le rôle realm `Conseiller` :

- `GET http://localhost:9999/CREDIT-SERVICE/advisor/credit-requests` : liste des demandes triées par date de dépôt décroissante.
- `POST http://localhost:9999/CREDIT-SERVICE/advisor/credit-requests/{reference}/decision` : décide une demande en attente.
- `GET http://localhost:9999/CREDIT-SERVICE/advisor/credit-requests/statistics?from=AAAA-MM-JJ&to=AAAA-MM-JJ` : compte les états et calcule le délai moyen dépôt→décision en secondes, sur les dates de dépôt inclusives interprétées en UTC.

Exemple PowerShell, après avoir obtenu un jeton d'accès d'un utilisateur conseiller fictif dans Keycloak :

```powershell
$advisorToken = "<jeton d'accès du compte conseiller de démonstration>"
$headers = @{ Authorization = "Bearer $advisorToken" }
$baseUrl = "http://localhost:9999/CREDIT-SERVICE/advisor/credit-requests"

Invoke-RestMethod -Headers $headers -Uri $baseUrl
Invoke-RestMethod -Headers $headers -Uri "$baseUrl/statistics?from=2026-03-01&to=2026-03-31"
Invoke-RestMethod -Method Post -Headers $headers -ContentType "application/json" `
  -Body '{"decision":"ACCEPTED"}' -Uri "$baseUrl/CR-REFERENCE/decision"
Invoke-RestMethod -Method Post -Headers $headers -ContentType "application/json" `
  -Body '{"decision":"REFUSED","reason":"Motif de démonstration"}' `
  -Uri "$baseUrl/CR-REFERENCE/decision"
```

Le motif est obligatoire pour un refus; une demande déjà décidée ne peut pas être modifiée (HTTP 409). Vérifier que le motif/date de décision sont renvoyés et enregistrés, qu'un utilisateur `Client` reçoit HTTP 403, et qu'une plage de dates filtre selon la date de dépôt. Pour refaire les tests automatisés :

```powershell
.\mvnw.cmd -f credit-service\pom.xml '-Dtest=CreditRequestControllerTests' test
```

### Événement Kafka de décision (responsabilité B3)

Après validation et commit en base d'une décision, le service publie un événement `CREDIT_REQUEST_DECIDED` sur `credit-request-events`. Sa clé Kafka est la référence de demande; le message contient un identifiant UUID unique, le sujet client, le résultat (`ACCEPTED` ou `REFUSED`) et l'horodatage de décision. Les décisions refusées/incomplètes et les demandes déjà décidées ne produisent pas de nouvel événement. L'événement de création existant reste publié sur le même topic.

Pour vérifier manuellement, démarrer un broker Kafka sur `localhost:9092` (ou définir `KAFKA_BOOTSTRAP_SERVERS`), décider une demande via l'API conseiller, puis lire `credit-request-events` et confirmer la clé, le type et l'identifiant unique de l'événement. Les tests automatisés vérifient le contenu envoyé par le producteur et l'absence de doublon après une seconde décision.

### Tableau de bord conseiller Angular (responsabilité B4)

Après connexion avec un utilisateur portant le rôle `Conseiller`, ouvrir `http://localhost:4200/advisor/credit-requests`. L'écran charge la liste des demandes et les compteurs En attente/Acceptées/Refusées, ainsi que le délai moyen dépôt→décision en secondes. Le filtre applique une période inclusive sur la date de dépôt; les deux canaux, Angular et Telegram, sont affichés. Une demande en attente peut être acceptée ou refusée avec un motif obligatoire. Le garde Angular améliore la navigation, mais le rôle est aussi vérifié côté API.

Vérifications automatisées depuis le dossier `angular-front` :

```powershell
npm run build
npx ng test --watch=false --ts-config tsconfig.advisor-dashboard.spec.json --include src/app/advisor-credit-requests/advisor-credit-requests.spec.ts
```

Le test ciblé vérifie l'affichage des compteurs et du délai, le filtre de période, la validation du motif et les appels de décision. En test manuel, connecter un conseiller, comparer les statistiques à la réponse de l'API B2, traiter une demande Telegram, puis vérifier que le tableau recharge son statut et ses indicateurs. Un utilisateur `Client` ne doit pas voir le lien et doit être redirigé vers « Accès refusé » s'il ouvre directement la route.

### Notifications de décision (responsabilité B5)

Le module `notification-service` consomme le topic `credit-request-events` et ne conserve que les événements `CREDIT_REQUEST_DECIDED`. Chaque notification est enregistrée avec l'identifiant UUID de l'événement comme clé unique; une nouvelle livraison du même événement ne crée donc pas de ligne supplémentaire. Les notifications sont stockées dans une base H2 fichier (`notification-service/notifications-db*` par défaut), indépendante de la durée de vie du consommateur. Tant que les événements n'ont pas expiré selon la politique de rétention Kafka, le même groupe reprend sa lecture après le redémarrage et enregistre les décisions manquées.

L'API `GET http://localhost:9999/NOTIFICATION-SERVICE/notifications` est protégée par le rôle `Client`. Le sujet (`sub`) du JWT détermine les notifications retournées; le client ne peut pas fournir ni choisir un autre sujet. L'espace client `/credit-requests` affiche les notifications d'acceptation et de refus. Aucun endpoint de lecture conseiller n'est ajouté.

Configurer `KAFKA_BOOTSTRAP_SERVERS` si le broker n'écoute pas sur `localhost:9092`, puis démarrer le service depuis la racine :

```powershell
.\mvnw.cmd -f notification-service\pom.xml spring-boot:run
```

Le fichier H2 par défaut persiste les notifications après un redémarrage du service. Pour utiliser un autre emplacement, définir `NOTIFICATION_DB_PATH` dans l'environnement local; ne pas supprimer ou remplacer le fichier de base pendant la démonstration.

Vérifications automatisées :

```powershell
.\mvnw.cmd -f notification-service\pom.xml test
```

Le test de service vérifie l'idempotence et l'isolation par sujet; les tests API vérifient le rôle Client et l'absence d'accès sans authentification. Pour le parcours de reprise demandé dans le PDF :

1. Démarrer Kafka, Keycloak, discovery, `credit-service`, `notification-service`, la Gateway et Angular.
2. Arrêter `notification-service`, puis décider une demande avec un compte conseiller.
3. Redémarrer `notification-service` avec le même `KAFKA_BOOTSTRAP_SERVERS`, le même `notification-service` group ID et le même `NOTIFICATION_DB_PATH`.
4. Se connecter dans Angular avec le compte client propriétaire et vérifier que la décision apparaît dans « Notifications de décision ».
5. Pour rejouer l'événement et vérifier l'absence de doublon, réémettre le même JSON (en conservant exactement son `eventId`) sur `credit-request-events`. Avec les scripts de la distribution Kafka sous Windows, le format clé/valeur est `clé:JSON` :

```powershell
$record = 'CR-REFERENCE:{"eventId":"UUID-DEJA-CONSOMME","eventType":"CREDIT_REQUEST_DECIDED","reference":"CR-REFERENCE","clientSubject":"SUBJECT-CLIENT","decision":"ACCEPTED","occurredAt":"2026-12-10T12:00:00Z"}'
$record | .\bin\windows\kafka-console-producer.bat --bootstrap-server localhost:9092 --topic credit-request-events --property "parse.key=true" --property "key.separator=:"
```

La liste Angular doit toujours contenir une seule notification pour cet identifiant d'événement. Remplacer les valeurs d'exemple par celles d'un événement réellement consommé; la base H2 locale et les scripts Kafka ne sont pas à committer.

### Démarrage local

Depuis la racine du dépôt, lancer chaque commande dans un terminal séparé, dans l'ordre :

```powershell
.\mvnw.cmd -f discovery-service\pom.xml spring-boot:run
```

```powershell
.\mvnw.cmd -f credit-service\pom.xml spring-boot:run
```

Après avoir démarré le broker Kafka :

```powershell
.\mvnw.cmd -f notification-service\pom.xml spring-boot:run
```

```powershell
.\mvnw.cmd -f gateway-service\pom.xml spring-boot:run
```

Pour le parcours Telegram, définir les variables locales du bot puis démarrer celui-ci :

```powershell
.\mvnw.cmd -f ebank-bot\pom.xml spring-boot:run
```

Pour l'espace Angular :

```powershell
Set-Location angular-front
npm ci
npm start
```

Après connexion avec `client-demo`, ouvrir `http://localhost:4200/credit-requests`. Un utilisateur `advisor-demo` ne reçoit pas les autorisations client. Le contrôle serveur reste effectif même si un appel HTTP est fait sans passer par l'interface.

Le service de découverte utilise le port `8761`, le service crédit `8059`, la Gateway `9999`, le bot `8058` et le serveur de développement Angular utilise le port `4200` par défaut. L'API Angular appelle `http://localhost:9999/CREDIT-SERVICE/credit-requests`.

### Parcours 1 — dépôt depuis l'espace client

1. Après authentification avec un compte ayant le rôle `Client`, ouvrir `http://localhost:4200/credit-requests`.
2. Saisir un montant et une durée entière en mois, puis confirmer le dépôt.
3. Vérifier que l'interface affiche la référence retournée et que la demande apparaît dans « Mes demandes » avec le canal `Angular`.
4. Générer un code de liaison uniquement si le parcours Telegram est également à tester. Le code expire après 10 minutes et ne peut être utilisé qu'une fois; ne pas le partager.

**Résultat attendu :** une demande `PENDING` est créée pour le sujet du client authentifié et apparaît dans sa liste. Les endpoints de création et de lecture utilisent `Principal`; l'identité ne doit pas être fournie dans le corps de la requête.

### Parcours 2 — dépôt depuis Telegram/MCP

1. Depuis l'espace client authentifié, générer un code de liaison.
2. Dans une conversation privée avec le bot, envoyer `/link CODE` avant l'expiration du code.
3. Envoyer `/credit`, puis répondre au bot avec le montant et la durée en mois.
4. Vérifier le récapitulatif, puis répondre `CONFIRMER` (ou `OUI`) pour créer la demande. Pour abandonner, répondre `ANNULER` (ou `NON`). Une conversation non confirmée expire après 10 minutes.
5. Après confirmation, vérifier que le bot renvoie une référence et que la demande apparaît dans l'espace client avec le canal `Telegram`.

**Résultat attendu :** le bot associe le chat Telegram reçu de l'Update au client associé au code. L'outil MCP crée la demande pour ce client lié; l'identifiant du chat n'est pas choisi par le modèle IA. La liaison et le dépôt ne sont acceptés que dans une conversation privée.

### Vérifications automatisées

Depuis la racine :

```powershell
.\mvnw.cmd -f credit-service\pom.xml '-Dtest=CreditRequestControllerTests,KeycloakRealmRoleConverterTests' test
.\mvnw.cmd -f ebank-bot\pom.xml -Dtest=TelegramCreditWorkflowTests test
```

Depuis `angular-front` :

```powershell
npm run build
npx ng test --watch=false --ts-config tsconfig.credit-requests.spec.json --include src/app/credit-requests/credit-requests.spec.ts
```

Pour vérifier la publication Kafka, démarrer également le broker, déposer une demande, puis contrôler qu'un événement apparaît dans `credit-request-events` avec la référence comme clé. La publication se fait après commit en base; sans broker, consulter les journaux du service crédit en cas d'échec.

### Extension retenue — suivi du statut par Telegram

Après avoir déposé une demande, envoyer `/status CR-...` au bot en conversation privée. Le service vérifie que le chat Telegram est lié, puis recherche la référence pour le sujet client associé. Une référence appartenant à un autre client donne le même résultat qu'une référence absente; elle ne révèle ni le statut ni l'existence de la demande.

**Critère de vérification :** depuis un chat lié au client propriétaire, `/status <référence>` renvoie le statut; depuis un autre chat lié à un autre client, la même commande renvoie « Aucune demande trouvée pour cette référence dans votre compte. » Le test `telegramStatusToolOnlyRevealsRequestsOwnedByTheLinkedClient` couvre cette séparation.

> **État d'intégration :** les tests automatisés couvrent les parcours client et Telegram, la liaison, le suivi Telegram, le tableau conseiller et le service/API de notifications. Le test complet avec Keycloak, le broker Kafka réel, le rejeu et l'API Telegram dépend de leurs configurations locales et reste à effectuer pour la démonstration finale.
