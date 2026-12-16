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

Démonstration du dépôt d’une demande par Angular et Telegram, puis de son traitement par un conseiller.

> Masquer les codes de liaison visibles sur les images 12 à 14 avant toute publication.

1. **Connexion du client** — avant-10.PNG

   ![Connexion du client](images/avant-10.PNG)

2. **Formulaire Angular** — 10.PNG

   ![Formulaire de demande](images/10.PNG)

3. **Confirmation du dépôt Angular** — 11.PNG

   ![Demande Angular enregistrée](images/11.PNG)

4. **Code temporaire de liaison** — 12.PNG

   ![Génération du code de liaison](images/12.PNG)

5. **Espace client après la liaison** — 13.PNG

   ![Espace client et demandes](images/13.PNG)

6. **Liaison et dépôt via Telegram** — 14.PNG

   ![Conversation Telegram](images/14.PNG)

7. **Demandes visibles dans Angular** — 15.PNG

   ![Demandes Angular et Telegram](images/15.PNG)

8. **Tableau de bord conseiller** — 16.PNG

   ![Demandes en attente dans l’espace conseiller](images/16.PNG)

9. **Décisions et statuts mis à jour** — 17.PNG

   ![Demandes après traitement par le conseiller](images/17.PNG)

## Architecture globale du projet EBank

Ce schéma décrit les modules et les chemins présents dans la configuration du dépôt. Les traits pleins correspondent aux échanges configurés; les traits pointillés côté Angular signalent des chemins demandés par l'interface mais qui n'ont actuellement pas de route dans la Gateway.

```mermaid
flowchart LR
    subgraph users["Utilisateurs et clients"]
        client["Client"]
        advisor["Conseiller"]
        telegramUser["Client Telegram"]
        discordUser["Utilisateur Discord"]
        angular["angular-front :4200<br/>/accounts<br/>/bot<br/>/credit-requests<br/>/advisor/credit-requests"]
    end

    subgraph identity["Identité"]
        keycloak["Keycloak :8080<br/>realm ebank<br/>Client / Conseiller / TELEGRAM_BOT"]
    end

    subgraph edge["Routage et découverte"]
        gateway["gateway-service :9999<br/>JWT obligatoire"]
        eureka["discovery-service / Eureka :8761"]
    end

    subgraph legacy["Services bancaires existants"]
        customer["customer-service :8056<br/>REST /customers<br/>MCP /mcp"]
        customerDb[("H2 mémoire<br/>customer-db")]
        ebank["ebank-service :8057<br/>REST /accounts<br/>MCP /mcp"]
        accountDb[("H2 mémoire<br/>accounts-db")]
    end

    subgraph assistant["Assistant conversationnel"]
        bot["ebank-bot :8058<br/>REST /chat, /chatStream<br/>Telegram + Discord"]
        aiAgent["EbankAIAgent<br/>mémoire de conversation + outils MCP"]
        groq["API Groq compatible OpenAI<br/>modèle configuré dans application.properties"]
        telegramApi["Telegram Bot API"]
        discordApi["Discord / JDA"]
    end

    subgraph creditFlow["Parcours de crédit et notifications"]
        credit["credit-service :8059<br/>REST + MCP Streamable"]
        creditDb[("H2 mémoire<br/>demandes et liaison Telegram")]
        kafka["Kafka :9092<br/>topic credit-request-events"]
        notification["notification-service :8060<br/>REST GET /notifications<br/>consommateur Kafka"]
        notificationDb[("H2 fichier<br/>notifications-db")]
    end

    client <-->|"OIDC / PKCE"| keycloak
    advisor <-->|"OIDC / PKCE"| keycloak
    client --> angular
    advisor --> angular
    keycloak -->|"jeton d'accès"| angular
    angular -->|"Bearer JWT : préfixes CREDIT-SERVICE et NOTIFICATION-SERVICE"| gateway
    gateway -->|"route configurée lb://CREDIT-SERVICE"| credit
    gateway -->|"route configurée lb://NOTIFICATION-SERVICE"| notification

    angular -.->|"/EBANK-SERVICE/accounts<br/>préfixe appelé, route Gateway absente"| gateway
    angular -.->|"/EBANK-BOT/chat et /chatStream<br/>préfixe appelé, route Gateway absente"| gateway

    ebank -->|"OpenFeign via Eureka<br/>Circuit Breaker + fallback"| customer
    customer --> customerDb
    ebank --> accountDb

    telegramUser <-->|"conversation privée / Updates"| telegramApi
    telegramApi <-->|"long polling et réponses"| bot
    discordUser <-->|"messages"| discordApi
    discordApi <-->|"événements JDA"| bot
    bot --> aiAgent
    aiAgent <-->|"requêtes conversationnelles"| groq
    aiAgent -->|"clients MCP configurés :8056/mcp"| customer
    aiAgent -->|"clients MCP configurés :8057/mcp"| ebank

    angular -->|"POST dépôt / GET demandes<br/>POST code de liaison"| gateway
    bot <-->|"client_credentials : TELEGRAM_BOT<br/>MCP création confirmée / statut"| keycloak
    bot -->|"MCP direct :8059/mcp"| credit
    bot -->|"REST direct :8059<br/>consommation du code"| credit
    credit --> creditDb

    credit -->|"après commit : CREATED et DECIDED<br/>clé Kafka = référence"| kafka
    kafka -->|"DECIDED uniquement<br/>eventId unique"| notification
    notification -->|"dédoublonnage par eventId"| notificationDb
    angular -->|"GET notifications avec JWT Client"| gateway

    customer -.->|"enregistrement"| eureka
    ebank -.->|"enregistrement"| eureka
    bot -.->|"enregistrement configuré"| eureka
    credit -.->|"enregistrement"| eureka
    notification -.->|"enregistrement"| eureka
    gateway -.->|"résolution lb://"| eureka

    gateway -.->|"validation JWT / issuer"| keycloak
    credit -.->|"validation JWT / issuer"| keycloak
    notification -.->|"validation JWT / issuer"| keycloak
```

### Composants et responsabilités

| Composant | Port | Fonction et dépendances observées |
|---|---:|---|
| `angular-front` | 4200 | Interface comptes, chatbot, demandes client et espace conseiller. Les nouveaux parcours de crédit utilisent Keycloak PKCE et les routes Gateway de crédit/notifications. |
| `gateway-service` | 9999 | Gateway WebFlux, valide la présence d'un JWT et route actuellement uniquement `/CREDIT-SERVICE/**` et `/NOTIFICATION-SERVICE/**`. |
| `discovery-service` | 8761 | Serveur Eureka; les autres services y sont configurés comme clients. |
| `customer-service` | 8056 | API REST `/customers` et serveur MCP pour consulter/enregistrer des clients; stockage H2 en mémoire. |
| `ebank-service` | 8057 | API REST `/accounts` et serveur MCP pour consulter/enregistrer des comptes; appelle `customer-service` avec OpenFeign et Resilience4j; stockage H2 en mémoire. |
| `ebank-bot` | 8058 | Contrôleur REST de chat, agent Spring AI, intégrations Telegram et Discord, appels MCP vers Customer/E-Bank et appels dédiés au parcours crédit. Utilise Groq pour les réponses génératives. |
| `credit-service` | 8059 | API client et conseiller, liaison Telegram, serveur MCP et publication Kafka après persistance; stockage H2 en mémoire. Protégé par rôles JWT. |
| `notification-service` | 8060 | Consomme `CREDIT_REQUEST_DECIDED`, persiste les notifications avec `eventId` unique et expose leur lecture au client propriétaire; stockage H2 fichier. |
| Keycloak | 8080 | Realm `ebank`; OIDC/PKCE pour Angular et flux `client_credentials` du bot vers le service crédit. |
| Kafka | 9092 | Topic `credit-request-events`, utilisé par le service crédit et le consommateur de notifications. Configuration locale KRaft dans `kafka/compose.yaml`. |

`customer-service` et `ebank-service` insèrent des données de démonstration au démarrage. Les bases H2 de ces services et de `credit-service` sont en mémoire; elles sont perdues à l'arrêt du service. La base du service de notifications est un fichier local.

### Flux fonctionnels

#### Comptes et assistant bancaire existants

1. L'écran Angular `/accounts` appelle `http://localhost:9999/EBANK-SERVICE/accounts`.
2. L'écran `/bot` appelle `http://localhost:9999/EBANK-BOT/chat` ou `/chatStream`.
3. Le contrôleur du bot utilise `EbankAIAgent`, qui combine l'historique de conversation, le modèle externe configuré via `GROQ_API_KEY` et les outils MCP configurés vers `customer-service` et `ebank-service`.
4. Les appels du service E-Bank au service Customer passent par OpenFeign et Eureka; le Circuit Breaker possède un fallback si Customer ne répond pas.
5. Telegram et Discord peuvent également envoyer des messages au même bot; l'intégration Telegram traite en plus les commandes de liaison, de dépôt confirmé et de suivi de crédit.

#### Crédit et notifications

1. Le client s'authentifie avec Keycloak dans Angular. Les appels de crédit et de notification passent par la Gateway avec un Bearer JWT.
2. `credit-service` vérifie le rôle `Client` ou `Conseiller` selon l'API; le bot utilise un jeton de compte de service `TELEGRAM_BOT` pour les appels dédiés.
3. Le service crédit publie les événements de création et de décision après commit, sur `credit-request-events`, avec la référence comme clé.
4. `notification-service` ignore les créations, enregistre les décisions et évite les doublons grâce à l'identifiant d'événement.
5. L'API de notifications sélectionne les lignes selon le sujet `sub` du JWT; elle ne prend pas de sujet client fourni par le navigateur.

### Routes et frontières à connaître

| Préfixe appelé | Cible attendue | État dans `gateway-service/src/main/resources/application.yml` |
|---|---|---|
| `/CREDIT-SERVICE/**` | `credit-service` | Route présente, avec `StripPrefix=1`. |
| `/NOTIFICATION-SERVICE/**` | `notification-service` | Route présente, avec `StripPrefix=1`. |
| `/EBANK-SERVICE/**` | `ebank-service` | Aucune route déclarée; l'écran Angular `/accounts` utilise pourtant ce préfixe. |
| `/EBANK-BOT/**` | `ebank-bot` | Aucune route déclarée; l'écran Angular `/bot` utilise pourtant ce préfixe. |
| `/CUSTOMER-SERVICE/**` | `customer-service` | Aucune route déclarée. Customer est appelé via OpenFeign et les clients MCP configurés du bot. |

Eureka ne crée pas automatiquement ces routes : le fichier Gateway déclare des routes explicites. En conséquence, les chemins Angular `/accounts` et `/bot` pointent vers des préfixes qui ne sont pas routés par la configuration actuelle. Les services Customer/E-Bank ne déclarent pas de resource server OAuth dans leurs POM; ne pas déduire que leur API REST/MCP est protégée parce que Gateway et les services crédit/notifications valident des JWT.

Le dépôt contient aussi un POM Spring Boot indépendant à la racine (`EBank-ms-app`) et des sources `src/main` avec une application racine ainsi qu'une seconde classe `CustomerServiceApplication`. Ils ne sont pas dans l'ordre de démarrage documenté des microservices et ne sont ni ciblés par les routes Gateway ni nécessaires aux parcours ci-dessus. L'application racine n'a pas de port configuré; son port Spring Boot par défaut serait 8080, le même que Keycloak.

Pour plus de détails, consultez la [documentation d’architecture](docs/architecture.md).