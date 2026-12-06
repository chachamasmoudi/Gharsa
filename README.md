
<div align="center">

<img src="frontend/frontend/assets/gharsa-logo.png" alt="Gharsa" width="500">

**L’IoT, l’intelligence artificielle et les systèmes distribués au service de l’agriculture.**

![Java](https://img.shields.io/badge/Java-17+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.11+-3776AB?style=for-the-badge&logo=python&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-0.115-009688?style=for-the-badge&logo=fastapi&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-Embedded-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![License](https://img.shields.io/badge/License-Academic%20Project-78A33B?style=for-the-badge)

*Une plateforme unifiée permettant de suivre les parcelles agricoles, de surveiller leurs conditions environnementales, de détecter les situations à risque et d’assister le diagnostic visuel des oliviers.*

</div>

---

## 📑 Sommaire

- [1. Présentation](#-1-présentation)
- [2. Objectifs](#-2-objectifs)
- [3. Fonctionnalités principales](#-3-fonctionnalités-principales)
- [4. Architecture générale](#-4-architecture-générale)
- [5. Parcours et flux de données](#-5-parcours-et-flux-de-données)
- [6. Technologies](#-6-technologies)
- [7. Structure du dépôt](#-7-structure-du-dépôt)
- [8. Modules en détail](#-8-modules-en-détail)
- [9. API REST](#-9-api-rest)
- [10. Installation et lancement](#-10-installation-et-lancement-sur-un-seul-ordinateur)
- [11. Configuration](#-11-configuration)
- [12. Vérification du fonctionnement](#-12-vérification-du-fonctionnement)
- [13. Dépannage](#-13-dépannage)
- [14. Données, sécurité et limites](#-14-données-sécurité-et-limites)
- [15. Équipe et organisation](#-15-équipe-et-organisation)

---

## 🌱 1. Présentation

**Gharsa** est une plateforme AgriTech dédiée au suivi et à l’accompagnement des exploitations agricoles. Son périmètre fonctionnel actuel est principalement orienté vers la surveillance des parcelles d’oliviers et le diagnostic visuel de leurs feuilles et de leurs branches.

La solution repose sur plusieurs composants complémentaires qui collaborent pour assurer la collecte, le traitement, l’analyse et la restitution des informations agricoles :

- **Interface web :** permet aux utilisateurs de consulter et de gérer leurs parcelles agricoles.
- **Backend Java :** centralise la logique métier et expose les fonctionnalités de la plateforme à travers une API REST.
- **Chaîne IoT simulée :** assure la collecte et la transmission des mesures provenant de quatre types de capteurs virtuels.
- **Moteur d’analyse agricole :** évalue les mesures reçues, détermine l’état des parcelles et gère les alertes.
- **Service d’intelligence artificielle :** réalise des diagnostics visuels spécialisés des feuilles et des branches d’olivier.
- **Service météorologique :** récupère les conditions météorologiques et les prévisions à partir des coordonnées géographiques des parcelles.

L’application est conçue pour fonctionner localement sur **un seul ordinateur Windows**. Ses différents composants restent indépendants sur le plan fonctionnel et communiquent au moyen d’interfaces et de protocoles définis : **HTTP/REST, TCP et, lorsque le broker est disponible, JMS**.

> **Périmètre fonctionnel actuel :** le diagnostic IA est spécialisé dans l’olivier. La chaîne IoT repose sur quatre capteurs virtuels associés à chaque parcelle. Les mesures générées sont simulées et servent à illustrer le processus de collecte et d’analyse ; elles ne proviennent pas de capteurs physiques.

---

## 🎯 2. Objectifs

Gharsa vise à réunir, au sein d’une même plateforme, les outils nécessaires au suivi des parcelles et à l’interprétation de leurs conditions agricoles.

| Objectif | Description |
|---|---|
| Centraliser le suivi agricole | Regrouper les informations relatives aux parcelles dans un espace de consultation et de gestion unique. |
| Surveiller les conditions environnementales | Consulter les mesures de l’humidité du sol, de la température du sol, de l’humidité de l’air et de la luminosité. |
| Détecter les situations à risque | Évaluer les mesures à l’aide de règles configurables et générer des alertes en fonction des seuils définis. |
| Faciliter l’interprétation des données | Présenter l’état des parcelles et les recommandations associées aux mesures enregistrées. |
| Assister le diagnostic visuel | Analyser une image de feuille ou de branche d’olivier à l’aide du spécialiste IA correspondant. |
| Intégrer le contexte météorologique | Consulter les conditions météorologiques actuelles et les prévisions à sept jours pour chaque parcelle géolocalisée. |
| Illustrer une architecture distribuée | Faire collaborer plusieurs services indépendants au moyen de communications REST, TCP et JMS. |

---

## ✨ 3. Fonctionnalités principales

<details open>
<summary><strong>🌾 Gestion de l’exploitation agricole</strong></summary>

La plateforme propose un espace utilisateur permettant de gérer les informations relatives à l’exploitation et à ses parcelles.

Fonctionnalités disponibles :

- Création d’un compte et authentification.
- Gestion de la session au moyen d’un jeton d’authentification.
- Consultation et gestion des parcelles appartenant à l’utilisateur connecté.
- Enregistrement des caractéristiques d’une parcelle :
  - Nom.
  - Coordonnées géographiques.
  - Superficie.
  - Type de culture.
  - Type de sol.
  - Date de plantation.
  - Stade de croissance.
- Création automatique des quatre capteurs associés à une parcelle lors de son enregistrement.

</details>

<details open>
<summary><strong>📡 Surveillance IoT et simulation des capteurs</strong></summary>

Chaque parcelle est associée à quatre capteurs virtuels représentant différentes variables environnementales.

| Type technique | Mesure surveillée | Unité |
|---|---|---|
| `SOIL_MOISTURE` | Humidité du sol | % |
| `SOIL_TEMPERATURE` | Température du sol | °C |
| `AIR_HUMIDITY` | Humidité de l’air | % |
| `LIGHT_INTENSITY` | Intensité lumineuse | lux |

Un simulateur Java génère périodiquement des valeurs qui évoluent dans le temps. Il propose quatre modes de fonctionnement :

- `NORMAL` : génération de valeurs correspondant à des conditions normales simulées.
- `WARNING` : génération de valeurs représentant des situations d’avertissement.
- `CRITICAL` : génération de valeurs correspondant à des situations critiques.
- `RANDOM` : alternance contrôlée entre les régimes normaux, d’avertissement et critiques.

Les mesures générées sont transmises au backend à travers une connexion TCP. Elles sont ensuite validées, enregistrées dans SQLite et transmises au mécanisme d’analyse agricole.

</details>

<details open>
<summary><strong>📊 Analyse agricole et gestion des alertes</strong></summary>

Le moteur d’analyse traite les mesures reçues afin d’évaluer les conditions de chaque parcelle et de détecter les situations nécessitant une attention particulière.

Ses principales responsabilités sont :

- Évaluation des mesures à partir des règles définies dans `backend/src/main/resources/analysis-rules.json`.
- Classification de l’état d’une parcelle selon quatre niveaux :
  - `HEALTHY`
  - `WARNING`
  - `CRITICAL`
  - `INSUFFICIENT_DATA`
- Vérification de la fraîcheur des mesures. Les données absentes ou trop anciennes peuvent entraîner un état `INSUFFICIENT_DATA`.
- Création et mise à jour des alertes en fonction des résultats de l’analyse.
- Consultation des alertes ouvertes et fermées, ainsi que de leur historique.
- Présentation de recommandations associées aux mesures qui nécessitent une attention particulière.

Les seuils d’évaluation sont centralisés dans un fichier JSON. Cette organisation facilite leur consultation, leur maintenance et leur ajustement sans disperser les règles dans le code source.

</details>

<details open>
<summary><strong>🍃 Diagnostic IA spécialisé de l’olivier</strong></summary>

Gharsa intègre un service d’intelligence artificielle destiné à assister le diagnostic visuel des feuilles et des branches d’olivier.

Le parcours de diagnostic se déroule en trois étapes :

1. L’utilisateur sélectionne une parcelle d’oliviers.
2. Il choisit le spécialiste correspondant à l’organe à analyser : **Feuille (Leaf)** ou **Branche (Branch)**.
3. Il importe une image et lance l’analyse.

Le backend vérifie les droits d’accès à la parcelle, puis transmet l’image au service FastAPI en fonction du spécialiste sélectionné.

Le service IA exécute le modèle correspondant et retourne notamment :

- La classe prédite.
- Le spécialiste utilisé.
- Le score de confiance associé à la prédiction.

**Modèles intégrés**

| Spécialiste | Fichier du checkpoint | Nombre de classes |
|---|---|---:|
| Feuille (Leaf) | `leaf_specialist_best.pth` | 6 |
| Branche (Branch) | `branch_specialist_best.pth` | 4 |

**Classes du spécialiste Feuille**

- `Fumagina`
- `Healthy_Leaf`
- `Mite_Damage`
- `Nutritional_Deficiency`
- `Peacock_Spot`
- `Virosis`

**Classes du spécialiste Branche**

- `Black_Scale`
- `Fumagina`
- `Healthy_Branch`
- `Knot_Disease`

Les deux checkpoints utilisent l’architecture :

`convnextv2_tiny.fcmae_ft_in22k_in1k_384`

Configuration commune des modèles :

- Taille d’entrée : **384 × 384 pixels**.
- Prétraitement des images au format RGB.
- Normalisation selon les paramètres ImageNet.
- Vérification des métadonnées et de l’ordre des classes avant le chargement des poids.

**Formats d’image acceptés :** JPEG, PNG et WebP.

**Taille maximale autorisée :** 10 Mo par image.

Le service retourne le score de confiance de la classe prédite. Dans sa version actuelle, sa réponse ne contient pas une distribution détaillée des probabilités pour chacune des classes.

</details>

<details open>
<summary><strong>🌤️ Service météorologique</strong></summary>

La plateforme intègre un service météo qui permet de consulter les informations météorologiques correspondant à la localisation de chaque parcelle.

Fonctionnalités disponibles :

- Récupération des données météorologiques à partir de la latitude et de la longitude de la parcelle.
- Affichage des conditions actuelles :
  - Température.
  - Température ressentie.
  - Humidité relative.
  - Précipitations.
  - Code météo.
  - Vitesse du vent.
- Consultation des prévisions quotidiennes sur sept jours.
- Récupération des données auprès de l’API [Open-Meteo](https://open-meteo.com/).

Une parcelle doit disposer de coordonnées géographiques valides pour permettre la récupération d’une prévision météorologique localisée.

</details>

<details open>
<summary><strong>👤 Espace utilisateur</strong></summary>

Chaque utilisateur dispose d’un espace personnel permettant d’accéder aux informations liées à son compte et à son exploitation.

Fonctionnalités disponibles :

- Inscription et connexion.
- Accès aux données propres à l’utilisateur connecté.
- Consultation du profil.
- Déconnexion et suppression de la session locale.

</details>

---

## 🏗️ 4. Architecture générale

Gharsa repose sur une **architecture modulaire et distribuée**. Elle associe une interface web, un backend central et plusieurs composants spécialisés qui assurent chacun une responsabilité précise.

Cette organisation permet de séparer les fonctionnalités, de structurer les échanges entre les composants et de faciliter leur évolution indépendante.

### 4.1. Vue d’ensemble du système

Le schéma suivant présente les principaux composants de Gharsa et leurs interactions.

```text
                         UTILISATEUR
                              |
                              v
                 FRONTEND WEB (HTML/CSS/JS)
                              |
                       HTTP / JSON (REST)
                              |
                              v
                 BACKEND JAVA / JAVALIN
                         Port 7070
                              |
             +----------------+----------------+
             |                |                |
             v                v                v
        BASE SQLITE      SERVEUR TCP      SERVICE IA
             |           Port 9090        FASTAPI
             |                ^           Port 8000
             |                |                |
             |          SIMULATEUR             +---- Modèle Leaf
             |             IoT                 |
             |                                 +---- Modèle Branch
             |
             +----------------+----------------+
                              |
                 +------------+------------+
                 |                         |
                 v                         v
          SERVICE MÉTÉO              MESSAGERIE JMS
          OPEN-METEO                 ACTIVEMQ ARTEMIS
                                     (optionnel)
```

**Illustrations des chaînes de traitement**

Les schémas détaillés des principaux flux fonctionnels sont disponibles dans le dossier `frontend/frontend/assets/` :

**Chaîne de traitement IoT**

![Chaîne de traitement IoT](frontend/frontend/assets/Chaîne-IoT.png)

**Chaîne de traitement du diagnostic IA**

![Chaîne de traitement IA](frontend/frontend/assets/Chaîne-IA.png)

**Chaîne de traitement météorologique**

![Chaîne de traitement météo](frontend/frontend/assets/Chaîne-météo.png)

### 4.2. Rôle des composants

Chaque composant intervient dans une partie spécifique du fonctionnement de la plateforme.

| Composant | Responsabilité principale | Technologie |
|---|---|---|
| Frontend | Interface utilisateur, navigation, formulaires et visualisation des résultats | HTML, CSS, JavaScript |
| Backend | Authentification, règles métier, gestion des parcelles, API et orchestration des services | Java 17, Javalin |
| Base de données | Persistance locale des utilisateurs, parcelles, capteurs, mesures, alertes et diagnostics | SQLite |
| Serveur TCP | Réception des messages transmis par les capteurs virtuels | Java Sockets |
| Simulateur IoT | Génération périodique des mesures des quatre capteurs | Java, Maven |
| Service IA | Chargement des checkpoints et exécution de l’inférence sur les images | Python, FastAPI, PyTorch, timm |
| Messagerie | Publication et consommation des événements de mesure et d’alerte | JMS, ActiveMQ Artemis, JNDI |
| Service météo | Récupération des informations météorologiques selon les coordonnées des parcelles | Open-Meteo |

### 4.3. Protocoles et mécanismes de communication

Les composants communiquent au moyen de protocoles adaptés à leurs responsabilités.

| Communication | Protocole / mécanisme | Rôle |
|---|---|---|
| Navigateur → Backend | HTTP/REST, JSON | Transmission des requêtes utilisateur et récupération des données |
| Simulateur IoT → Backend | TCP | Transmission des mesures des capteurs virtuels |
| Backend → Service IA | HTTP, multipart/form-data | Envoi des images pour le diagnostic |
| Backend ↔ ActiveMQ Artemis | JMS / JNDI | Échange asynchrone d’événements, lorsque le broker est disponible |
| Backend ↔ SQLite | JDBC | Lecture et écriture des données persistantes |
| Backend → Open-Meteo | HTTP | Récupération des données météorologiques |

**Principes de communication :**

- **Navigateur → Backend :** les échanges s’effectuent au moyen de requêtes HTTP/REST transportant des données JSON. Les routes protégées utilisent un jeton Bearer.
- **Simulateur → Backend :** le simulateur établit une connexion TCP locale sur le port `9090`. Les mesures sont transmises sous forme de messages JSON, avec un message par ligne.
- **Backend → Service IA :** le backend envoie une requête HTTP multipart contenant l’image à analyser.
- **Backend ↔ Artemis :** la communication repose sur JMS et sur la découverte des ressources par JNDI, lorsque le broker est configuré et actif.
- **Backend → SQLite :** les opérations de persistance sont effectuées localement à travers JDBC.
- **Backend → Open-Meteo :** le backend envoie une requête HTTP construite à partir des coordonnées géographiques de la parcelle.

---

## 🔄 5. Parcours et flux de données

Cette section décrit le cheminement des informations depuis leur source jusqu’à leur traitement et leur affichage dans l’interface.

### 5.1. Chaîne IoT : mesure → analyse → alerte

![Chaîne de traitement IoT](frontend/frontend/assets/Chaîne-IoT.png)

Le processus de surveillance IoT commence par la génération des mesures par le simulateur. Ces données sont transmises au backend à travers le serveur TCP, puis exploitées par le moteur d’analyse agricole.

**Déroulement du flux :**

1. Le simulateur Java génère périodiquement les valeurs des quatre capteurs virtuels associés à une parcelle.
2. Il établit une connexion TCP avec le serveur du backend sur le port `9090`.
3. Les mesures sont transmises sous forme de messages JSON.
4. Le backend reçoit les messages et vérifie leur validité.
5. Les mesures validées sont enregistrées dans la base SQLite.
6. Le moteur d’analyse évalue les mesures à partir des seuils définis dans `analysis-rules.json`.
7. L’état de la parcelle est déterminé : `HEALTHY`, `WARNING`, `CRITICAL` ou `INSUFFICIENT_DATA`.
8. Les alertes sont créées ou mises à jour selon les résultats de l’analyse.
9. Les mesures, les états et les alertes peuvent ensuite être consultés depuis l’interface web.

Lorsque JMS est configuré et que le broker ActiveMQ Artemis est disponible, les événements de mesure et d’alerte peuvent également être transmis par l’intermédiaire de la messagerie.

### 5.2. Chaîne IA : image → diagnostic → résultat

![Chaîne de traitement du diagnostic IA](frontend/frontend/assets/Chaîne-IA.png)

Le diagnostic IA permet à l’utilisateur de soumettre une image afin d’obtenir une prédiction réalisée par le spécialiste correspondant à l’organe sélectionné.

**Déroulement du flux :**

1. L’utilisateur sélectionne une parcelle d’oliviers dans l’interface.
2. Il choisit le spécialiste à utiliser :
   - `Leaf` pour une image de feuille.
   - `Branch` pour une image de branche.
3. Il importe une image au format JPEG, PNG ou WebP.
4. Le frontend transmet l’image au backend à travers une requête HTTP.
5. Le backend vérifie l’accès de l’utilisateur à la parcelle sélectionnée.
6. Le backend transmet l’image au service FastAPI au moyen d’une requête multipart.
7. FastAPI sélectionne le modèle correspondant au spécialiste demandé.
8. Le modèle effectue le prétraitement de l’image et l’inférence.
9. Le service retourne la classe prédite, le spécialiste utilisé et le score de confiance.
10. Le résultat est récupéré par le backend puis présenté dans l’interface web.

Les deux spécialistes fonctionnent indépendamment : le modèle Leaf est utilisé pour les feuilles et le modèle Branch pour les branches.

### 5.3. Chaîne météo : localisation → récupération → affichage

![Chaîne de traitement des données météorologiques](frontend/frontend/assets/Chaîne-météo.png)

Le service météorologique utilise les coordonnées géographiques d’une parcelle pour récupérer les informations correspondant à sa localisation.

**Déroulement du flux :**

1. L’utilisateur consulte la page météo d’une parcelle.
2. Le frontend récupère les informations de localisation associées à cette parcelle.
3. La latitude et la longitude sont transmises au backend dans une requête HTTP.
4. Le backend interroge l’API Open-Meteo à partir de ces coordonnées.
5. L’API retourne les conditions météorologiques et les prévisions disponibles.
6. Le backend récupère et traite la réponse du service externe.
7. Les informations météorologiques sont transmises à l’interface web.
8. L’utilisateur consulte les conditions actuelles et les prévisions quotidiennes sur sept jours.

Une localisation valide est nécessaire pour obtenir des données météorologiques correspondant à la parcelle sélectionnée.

### 5.4. Synthèse des flux de données

| Flux | Source | Destination | Résultat |
|---|---|---|---|
| Surveillance IoT | Simulateur Java | Backend TCP | Transmission des mesures |
| Persistance | Backend Java | SQLite | Enregistrement des mesures et des données métier |
| Analyse agricole | Moteur d’analyse | Base de données et gestion des alertes | État de la parcelle et alertes |
| Messagerie | Backend Java | ActiveMQ Artemis | Publication et consommation d’événements JMS |
| Diagnostic IA | Interface et backend | Service FastAPI | Classe prédite et score de confiance |
| Météo | Backend Java | API Open-Meteo | Conditions actuelles et prévisions |
| Restitution | Backend Java | Frontend web | Affichage des résultats à l’utilisateur |

---

## 🧰 6. Technologies

Gharsa s’appuie sur plusieurs technologies complémentaires, choisies en fonction des responsabilités de chaque module.

### Frontend

- HTML5
- CSS3
- JavaScript (Vanilla)
- Interface responsive
- `fetch` et `FormData` pour les échanges avec l’API

### Backend et persistance

- Java 17
- Maven
- Javalin 6.7.0
- Jackson 2.18.2
- SQLite JDBC 3.47.1.0
- jBCrypt 0.4
- java-jwt 4.4.0

### IoT et systèmes distribués

- Java Sockets / TCP
- JMS
- Apache ActiveMQ Artemis 2.57.0
- JNDI
- Événements JSON

### Intelligence artificielle

- Python 3.11 ou supérieur
- FastAPI 0.115.6
- Uvicorn 0.34.0
- PyTorch 2.5.1
- Torchvision 0.20.1
- timm 1.0.12
- Pillow 11.1.0
- Checkpoints `.pth` spécialisés pour les feuilles et les branches d’olivier

### Service externe

- Open-Meteo Forecast API

---

## 📁 7. Structure du dépôt

Le dépôt Gharsa est organisé en plusieurs répertoires correspondant aux différents modules fonctionnels, aux ressources et à la documentation du projet.

```text
Gharsa/
│
├── ai-service/
│   ├── app.py
│   ├── requirements.txt
│   └── models/
│       ├── branch_specialist_best.pth
│       ├── leaf_specialist_best.pth
│       └── README.md
│
├── backend/
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/gharsa/
│           │   ├── analysis/       # Règles, analyse et publication d'alertes
│           │   ├── config/         # Base de données et filtre d'authentification
│           │   ├── controller/     # Contrôleurs REST
│           │   ├── messaging/      # Producteurs et abonnés JMS
│           │   ├── model/          # Modèles métier
│           │   ├── repository/     # Accès aux données
│           │   ├── service/        # Services métier
│           │   └── tcp/            # Réception TCP
│           └── resources/
│               ├── analysis-rules.json
│               ├── jndi.properties
│               └── schema.sql
│
├── context/                        # Organisation, backlog et rapport technique
├── database/                       # Dossier réservé aux éléments de base de données
├── docs/                           # Exemples JSON et documentation des données
│
├── frontend/
│   └── frontend/
│       ├── assets/
│       ├── css/
│       ├── js/
│       ├── index.html
│       ├── dashboard.html
│       ├── parcels.html
│       ├── sensors.html
│       ├── weather.html
│       ├── alerts.html
│       ├── ai-diagnosis.html
│       └── profile.html
│
├── messaging/                      # Dossier réservé aux éléments de messagerie
├── sensor-nodes/
│   ├── pom.xml
│   └── src/main/java/gharsa/sensors/
│       └── SensorSimulator.java
│
├── uploads/                        # Images importées pour les diagnostics
│
├── demarrer.bat
├── start-ai.ps1
├── stop-gharsa.ps1
├── INSTALLATION_AND_USER_GUIDE.md
└── README.md
```

> **Remarque sur l'organisation :** les répertoires `database/` et `messaging/` existent dans le dépôt. Les implémentations principales correspondantes se trouvent respectivement dans `backend/` et dans le module Java de messagerie du backend.

---

## ⚙️ 8. Modules en détail

### 8.1. Frontend — interface web

Le frontend est une application web statique construite à partir de HTML, CSS et JavaScript. Son organisation repose sur plusieurs pages dédiées aux différentes fonctionnalités de la plateforme.

| Page | Fonctionnalité |
|---|---|
| `index.html` | Inscription et connexion |
| `dashboard.html` | Vue synthétique de l’exploitation |
| `parcels.html` | Gestion des parcelles |
| `sensors.html` | Consultation des capteurs et des mesures |
| `weather.html` | Consultation des conditions et des prévisions météo |
| `alerts.html` | Consultation et suivi des alertes |
| `ai-diagnosis.html` | Importation d’image et diagnostic spécialisé |
| `profile.html` | Consultation des informations du compte |

Le fichier `js/api.js` centralise les communications avec le backend. Il prend notamment en charge :

- Les appels aux différentes routes de l’API.
- La gestion du jeton de session.
- Les fonctions d’accès aux ressources de la plateforme.

Cette centralisation permet de conserver une organisation cohérente des échanges entre l’interface et les services backend.

### 8.2. Backend — API et logique métier

Le backend est développé en Java avec le framework Javalin. Il constitue le point central de coordination entre les fonctionnalités de la plateforme et les services externes ou spécialisés.

Au démarrage, il assure notamment :

- L'initialisation de la base de données SQLite.
- L'enregistrement des contrôleurs REST.
- Le démarrage du serveur TCP.
- L'initialisation des composants de messagerie.
- L'activation du moteur d'analyse agricole.

Le code source est réparti en packages, chacun ayant une responsabilité précise :

| Package | Responsabilité |
|---|---|
| `controller` | Exposition des routes HTTP et traitement des requêtes REST |
| `service` | Orchestration des opérations et de la logique métier |
| `repository` | Accès aux données stockées dans SQLite |
| `model` | Définition des structures et objets métier |
| `config` | Configuration de l'application, de la base et de l'authentification |
| `tcp` | Réception et traitement des mesures transmises par TCP |
| `messaging` | Gestion des producteurs et des abonnés JMS |
| `analysis` | Évaluation des mesures et gestion des alertes |

### 8.3. Base de données

La persistance des données métier est assurée par **SQLite**. Cette base embarquée permet de stocker localement les informations nécessaires au fonctionnement de la plateforme, sans nécessiter un serveur de base de données indépendant.

L'initialisation du schéma est effectuée à partir du fichier :

`backend/src/main/resources/schema.sql`

Le fichier de base de données est créé localement à l'emplacement suivant :

`backend/data/gharsa.db`

Les principales entités persistées comprennent :

- Utilisateurs.
- Parcelles.
- Capteurs.
- Mesures.
- Alertes.
- États de condition des capteurs.
- Images importées.
- Résultats de diagnostic.

Aucun serveur de base de données séparé n'est nécessaire pour l'exécution locale de Gharsa.

### 8.4. Moteur d'analyse agricole

Le moteur d'analyse exploite les mesures reçues afin de déterminer l'état des parcelles et de générer les alertes correspondantes.

Les seuils utilisés sont centralisés dans le fichier :

`backend/src/main/resources/analysis-rules.json`

Les valeurs actuellement définies dans la configuration sont les suivantes :

| Capteur | Seuil d’avertissement bas / haut | Seuil critique bas / haut |
|---|---:|---:|
| Humidité du sol | 30 % / 75 % | 20 % / 85 % |
| Température du sol | 8 °C / 32 °C | 3 °C / 38 °C |
| Humidité de l’air | 30 % / 85 % | 20 % / 95 % |
| Luminosité | — / 110 000 lux | — / 130 000 lux |

À partir de ces règles, le moteur associe aux mesures un niveau d'état, un message et, lorsque cela est nécessaire, une recommandation.

> **Important :** ces valeurs correspondent aux seuils actuellement configurés dans le projet. Elles constituent des règles de démonstration et doivent être validées et adaptées au contexte agronomique réel avant toute utilisation opérationnelle.

### 8.5. Messagerie et événements

Le backend intègre une couche de communication asynchrone basée sur **JMS**, avec **Apache ActiveMQ Artemis** comme broker et **JNDI** pour la découverte des ressources.

Les destinations JMS configurées sont les suivantes :

| Destination | Rôle |
|---|---|
| `topic/sensor-events` | Diffusion des événements liés aux mesures des capteurs |
| `topic/agri-alerts` | Diffusion des événements liés aux alertes agricoles |

Le fichier de configuration JNDI est situé dans :

`backend/src/main/resources/jndi.properties`

Le broker Artemis constitue un composant optionnel pour l'exécution locale de base. La réception TCP, la persistance des mesures et le mécanisme d'analyse locale de repli sont prévus dans le code.

Pour démontrer le transport asynchrone des événements JMS et le fonctionnement des abonnés, le broker doit toutefois être démarré et correctement configuré.

### 8.6. Service IA

Le service d'intelligence artificielle est développé avec FastAPI. Il prend en charge le chargement et l'exécution des deux modèles spécialisés :

- Le spécialiste `Leaf`, destiné à l'analyse des feuilles.
- Le spécialiste `Branch`, destiné à l'analyse des branches.

Les deux modèles sont chargés au démarrage du service. Avant leur utilisation, chaque checkpoint fait l'objet de vérifications portant notamment sur :

- L'architecture du modèle.
- La taille d'entrée des images.
- La liste ordonnée des classes attendues.

Les modèles sont chargés sur le processeur à l'aide de :

`map_location="cpu"`

Par conséquent, une machine équipée d'un GPU n'est pas obligatoire pour exécuter l'inférence avec cette configuration. Les performances restent néanmoins dépendantes des capacités du processeur et de la mémoire disponible.

---

## 🔌 9. API REST

Le backend expose une API REST permettant au frontend de communiquer avec les fonctionnalités de la plateforme.

**URL de base locale :**

```text
http://localhost:7070/api/v1
```

Les routes métier sont protégées par un mécanisme d'authentification, à l'exception des routes explicitement publiques, notamment le contrôle de disponibilité et les opérations d'authentification.

Les routes protégées attendent un jeton JWT transmis dans l'en-tête HTTP suivant :

```http
Authorization: Bearer <JWT>
```

### Authentification

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/auth/register` | Création d'un compte utilisateur |
| `POST` | `/auth/login` | Authentification et connexion |
| `GET` | `/me` | Récupération des informations de l'utilisateur connecté |

### Gestion des parcelles

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots` | Lister les parcelles de l'utilisateur connecté |
| `POST` | `/plots` | Créer une nouvelle parcelle |
| `GET` | `/plots/{id}` | Consulter les informations d'une parcelle |
| `PUT` | `/plots/{id}` | Modifier une parcelle |
| `DELETE` | `/plots/{id}` | Supprimer une parcelle |

### Capteurs et mesures

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots/{id}/sensors` | Lister les capteurs associés à une parcelle |
| `GET` | `/plots/{id}/readings` | Consulter les mesures récentes |
| `GET` | `/plots/{id}/readings/history` | Consulter l'historique paginé des mesures |

### Analyse, alertes et recommandations

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots/{id}/analysis` | Obtenir l'analyse de l'état d'une parcelle |
| `GET` | `/plots/{id}/alerts` | Lister les alertes associées à une parcelle |
| `GET` | `/plots/{id}/alerts/history` | Consulter l'historique filtré et paginé des alertes |
| `PATCH` | `/plots/{id}/alerts/{alertId}` | Modifier le statut d'une alerte |
| `GET` | `/plots/{id}/recommendations` | Obtenir les recommandations associées à une parcelle |

Les statuts d'alerte acceptés sont :

- `OPEN`
- `CLOSED`

Les niveaux utilisés par le moteur d'analyse comprennent :

- `WARNING`
- `CRITICAL`

### Diagnostic IA

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/plots/{id}/diagnosis/{specialist}` | Diagnostiquer une image avec le spécialiste `leaf` ou `branch` |

Le corps de la requête est transmis au format `multipart/form-data` et contient un champ fichier nommé `image`.

### Météo et santé

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/weather?latitude={lat}&longitude={lon}` | Récupérer les données météorologiques |
| `GET` | `/health` | Vérifier la disponibilité du backend |

**Contrôle de disponibilité du service IA :**

```http
GET http://localhost:8000/health
```

### Exemple de message TCP

Le simulateur IoT transmet une mesure au serveur TCP sous la forme d'un message JSON par ligne.

Exemple :

```json
{
  "plotId": 3,
  "sensorType": "SOIL_MOISTURE",
  "value": 54.7,
  "unit": "%",
  "timestamp": "2026-12-06T10:15:00"
}
```

Après réception et traitement du message, le serveur TCP renvoie une ligne d'accusé de réception au simulateur.

---

## 💻 10. Installation et lancement sur un seul ordinateur

Le déploiement local de référence de Gharsa est prévu pour **Windows 10/11**.

Les commandes présentées dans cette section supposent que les terminaux PowerShell sont ouverts à la racine du projet, sauf indication contraire.

### 10.1. Prérequis

Avant de démarrer l'application, les outils suivants doivent être installés :

| Outil | Version / remarque |
|---|---|
| Windows | Windows 10 ou Windows 11 |
| JDK | Version 17 ou supérieure |
| Maven | Version 3.9 ou supérieure |
| Python | Version 3.11 ou supérieure |
| ActiveMQ Artemis | Version 2.57+ si la démonstration JMS est souhaitée |
| Navigateur web | Version récente de Chrome, Edge ou Firefox |
| Connexion Internet | Nécessaire pour l'installation initiale des dépendances et l'accès au service météo |

Il est recommandé de prévoir suffisamment d'espace disque pour l'environnement Python, les dépendances PyTorch et les deux checkpoints des modèles IA.

Une machine disposant d'au moins **8 Go de RAM** est recommandée pour l'exécution de l'inférence sur CPU.

### 10.2. Vérifier les outils installés

Ouvrir PowerShell et exécuter les commandes suivantes :

```powershell
java -version
mvn -version
py --version
```

Ces commandes permettent de vérifier la disponibilité du JDK, de Maven et de Python.

### 10.3. Installer les dépendances Java

Depuis la racine du projet, exécuter :

```powershell
cd backend
mvn dependency:go-offline

cd ..\sensor-nodes
mvn dependency:go-offline

cd ..
```

Cette étape permet de télécharger les dépendances nécessaires aux modules Java du backend et du simulateur IoT.

### 10.4. Installer le service IA

La première étape consiste à créer un environnement virtuel Python dans le répertoire `ai-service` :

```powershell
py -3 -m venv ai-service\.venv
```

Installer ensuite les dépendances :

```powershell
.\ai-service\.venv\Scripts\python.exe -m pip install --upgrade pip

.\ai-service\.venv\Scripts\python.exe -m pip install -r ai-service\requirements.txt
```

Vérifier la présence des deux checkpoints dans le répertoire `ai-service/models/` :

```text
ai-service/models/leaf_specialist_best.pth
ai-service/models/branch_specialist_best.pth
```

**Attention :** les noms de ces fichiers sont utilisés par la configuration du service IA. Il ne faut donc pas les renommer.

### 10.5. Configurer et démarrer ActiveMQ Artemis (optionnel)

Cette étape est nécessaire uniquement si l'objectif est de tester la communication asynchrone JMS.

Elle n'est pas indispensable au fonctionnement local de base de la collecte TCP et du mécanisme d'analyse de repli.

Créer et configurer une instance ActiveMQ Artemis dont l'accepteur écoute à l'adresse suivante :

```text
tcp://localhost:61616
```

Les destinations JNDI attendues sont définies dans le fichier :

`backend/src/main/resources/jndi.properties`

Définir les identifiants du broker dans le terminal qui sera utilisé pour lancer le backend :

```powershell
$env:GHARSA_BROKER_USER = "admin"
$env:GHARSA_BROKER_PASSWORD = "VOTRE_MOT_DE_PASSE"
```

Démarrer ensuite le broker avec le chemin correspondant à l'installation locale. Exemple :

```powershell
C:\artemis\gharsa-broker\bin\artemis run
```

> Le chemin présenté est uniquement un exemple. Il doit être adapté à l'emplacement réel de l'instance ActiveMQ Artemis sur la machine.

### 10.6. Démarrer le service IA

Ouvrir un nouveau terminal PowerShell à la racine du projet et exécuter :

```powershell
.\start-ai.ps1
```

Le service FastAPI écoute à l'adresse suivante :

```text
http://localhost:8000
```

Pour vérifier son état, exécuter :

```powershell
Invoke-RestMethod http://localhost:8000/health
```

Les deux modèles doivent apparaître avec le statut `loaded`.

### 10.7. Démarrer le backend Java

Ouvrir un autre terminal PowerShell, puis exécuter :

```powershell
cd backend
mvn compile exec:java
```

Le backend expose son API REST à l'adresse :

```text
http://localhost:7070
```

Le serveur TCP destiné à recevoir les mesures du simulateur écoute sur le port :

```text
9090
```

Pour vérifier la disponibilité du backend, exécuter :

```powershell
Invoke-RestMethod http://localhost:7070/api/v1/health
```

**Réponse attendue :**

```json
{
  "status": "ok",
  "service": "gharsa-backend"
}
```

### 10.8. Démarrer le frontend

Ouvrir un nouveau terminal PowerShell et exécuter :

```powershell
cd frontend\frontend
py -m http.server 5500
```

Le frontend est alors accessible à l'adresse suivante :

```text
http://localhost:5500/index.html
```

> Il est recommandé d'utiliser un serveur HTTP local plutôt que d'ouvrir directement les fichiers HTML avec le protocole `file://`. Cette méthode permet notamment de faciliter les requêtes vers l'API backend.

### 10.9. Créer une parcelle et lancer le simulateur IoT

Une fois le frontend et le backend opérationnels :

1. Ouvrir l'application dans le navigateur.
2. Créer un compte ou se connecter avec un compte existant.
3. Accéder à la section **Mes parcelles**.
4. Créer une nouvelle parcelle.
5. Relever l'identifiant numérique attribué à cette parcelle.
6. Ouvrir un nouveau terminal PowerShell.
7. Démarrer le simulateur en utilisant l'identifiant de la parcelle créée.

Commande :

```powershell
cd sensor-nodes
mvn compile exec:java "-Dexec.args=1 5 60"
```

Dans cet exemple, `1` représente l'identifiant de la parcelle. Il doit être remplacé par l'identifiant réel obtenu dans l'application.

**Format des arguments :**

```text
<plotId> <intervalleSecondes> <vitesse> [mode]
```

**Exemple avec le mode WARNING :**

```powershell
mvn compile exec:java "-Dexec.args=3 5 60 WARNING"
```

Cette commande lance la simulation pour la parcelle `3`, avec :

- Un intervalle de génération de cinq secondes.
- Une vitesse de simulation de ×60.
- Le mode de fonctionnement `WARNING`.

Les modes disponibles sont :

- `NORMAL`
- `WARNING`
- `CRITICAL`
- `RANDOM`

Pour arrêter le simulateur, utiliser `Ctrl+C` dans son terminal.

### 10.10. Ordre de démarrage recommandé

Pour garantir le bon fonctionnement des différents composants, il est recommandé de respecter l'ordre de démarrage suivant :

```text
1. ActiveMQ Artemis (optionnel, pour JMS)
2. Service IA FastAPI         : localhost:8000
3. Backend Java               : localhost:7070 + TCP 9090
4. Frontend HTTP              : localhost:5500
5. Simulateur IoT             : après la création d'une parcelle
```

Chaque composant doit être lancé dans son propre terminal.

---

## 🔐 11. Configuration

Le backend et le frontend utilisent plusieurs paramètres configurables afin d'adapter le fonctionnement de l'application à l'environnement local.

### Variables d'environnement du backend

| Variable | Valeur par défaut / utilisation |
|---|---|
| `GHARSA_AI_URL` | `http://localhost:8000` — adresse du service IA |
| `GHARSA_JWT_SECRET` | Secret utilisé pour la signature des jetons JWT ; une valeur locale robuste doit être définie |
| `GHARSA_BROKER_USER` | Identifiant de connexion au broker Artemis |
| `GHARSA_BROKER_PASSWORD` | Mot de passe de connexion au broker Artemis |
| `GHARSA_UPLOAD_DIR` | `uploads` — répertoire de stockage des images |
| `GHARSA_AI_MAX_IMAGE_BYTES` | `10485760` — limite par défaut de 10 Mo côté IA |
| `GHARSA_API_BASE_URL` | Variable JavaScript globale facultative permettant de remplacer l'URL de l'API utilisée par le frontend |

### Exemple de configuration PowerShell

Les variables peuvent être définies dans le terminal avant le démarrage du processus concerné :

```powershell
$env:GHARSA_AI_URL = "http://localhost:8000"

$env:GHARSA_JWT_SECRET = "REMPLACER_PAR_UN_SECRET_LOCAL_LONG"

$env:GHARSA_BROKER_USER = "admin"

$env:GHARSA_BROKER_PASSWORD = "VOTRE_MOT_DE_PASSE"
```

Ces variables sont propres à l'environnement du terminal dans lequel elles sont définies. Elles doivent donc être disponibles dans le terminal qui lance le processus concerné.

> **Sécurité :** ne jamais publier de véritables mots de passe, clés ou secrets dans le dépôt Git.

### Configuration de l'API frontend

Par défaut, le frontend utilise l'URL suivante pour communiquer avec le backend :

```text
http://localhost:7070/api/v1
```

La variable `GHARSA_API_BASE_URL` peut être utilisée, lorsqu'elle est prise en charge par la configuration JavaScript du projet, pour remplacer cette adresse.

---

## ✅ 12. Vérification du fonctionnement

Après le démarrage des services, plusieurs contrôles permettent de vérifier leur disponibilité et le bon fonctionnement des principaux parcours de l'application.

### Contrôles de disponibilité

| Composant | URL / port | Vérification attendue |
|---|---|---|
| Frontend | `http://localhost:5500` | La page de connexion s'affiche correctement |
| Backend REST | `http://localhost:7070/api/v1/health` | Réponse JSON contenant `status: ok` |
| Réception TCP | `localhost:9090` | Le simulateur établit une connexion et reçoit un accusé de réception |
| Service IA | `http://localhost:8000/health` | Les spécialistes `leaf` et `branch` apparaissent avec le statut `loaded` |
| Artemis | `localhost:61616` | Le broker accepte les connexions lorsque JMS est activé |

### Scénarios fonctionnels à vérifier

La checklist suivante permet de valider les principaux parcours fonctionnels après installation :

- [ ] Créer un compte utilisateur et se connecter.
- [ ] Créer une parcelle et vérifier son apparition dans la liste.
- [ ] Vérifier la création des quatre capteurs associés à la parcelle.
- [ ] Démarrer le simulateur en utilisant l'identifiant de cette parcelle.
- [ ] Vérifier la réception et l'affichage des mesures.
- [ ] Vérifier l'évolution de l'état de la parcelle.
- [ ] Vérifier la création et la consultation des alertes.
- [ ] Consulter les recommandations associées aux mesures.
- [ ] Consulter les informations météorologiques d'une parcelle disposant de coordonnées valides.
- [ ] Lancer un diagnostic Leaf à partir d'une image adaptée.
- [ ] Lancer un diagnostic Branch à partir d'une image adaptée.
- [ ] Vérifier la persistance des résultats après le rechargement de la page.
- [ ] Si Artemis est activé, vérifier la publication et la consommation des événements JMS.

> Cette liste constitue une checklist de validation fonctionnelle pour l'installation locale. Elle ne représente pas, à elle seule, un rapport de tests automatisés.

---

## 🛠️ 13. Dépannage

Le tableau suivant présente les problèmes susceptibles d'être rencontrés lors de l'installation ou de l'exécution de Gharsa, leurs causes possibles et les vérifications à effectuer.

| Symptôme | Cause possible | Vérification / solution |
|---|---|---|
| Le frontend ne parvient pas à contacter le backend | Backend arrêté ou URL de l'API incorrecte | Vérifier que le backend fonctionne sur le port `7070` et contrôler `GHARSA_API_BASE_URL`. |
| Le port `7070` est déjà utilisé | Une ancienne instance Java est toujours active | Identifier le processus avec `Get-NetTCPConnection -LocalPort 7070`, puis arrêter l'instance précédente si nécessaire. |
| Le port `9090` est déjà utilisé | Un ancien serveur TCP est encore actif | Arrêter l'ancienne instance du backend avant de relancer le service. |
| Le service IA apparaît avec le statut `degraded` | Un checkpoint est absent ou ne correspond pas aux métadonnées attendues | Vérifier la présence des deux fichiers `.pth` et consulter les logs de FastAPI. |
| Le diagnostic retourne une erreur `415` | Le format de l'image n'est pas accepté | Utiliser une image au format JPEG, PNG ou WebP. |
| Le diagnostic retourne une erreur `413` | La taille de l'image dépasse la limite autorisée | Réduire la taille du fichier pour respecter la limite de 10 Mo. |
| Le diagnostic retourne une erreur `422` | La parcelle sélectionnée n'est pas reconnue comme une parcelle d'oliviers | Vérifier le type de culture renseigné dans les informations de la parcelle. |
| Aucune mesure n'apparaît dans l'interface | Simulateur arrêté, identifiant de parcelle incorrect ou backend indisponible | Vérifier le `plotId`, le port `9090` et les logs du simulateur. |
| Les alertes ne sont pas diffusées par JMS | Broker arrêté, identifiants absents ou ressources JNDI inaccessibles | Vérifier Artemis, le port `61616` et les variables d'environnement du broker. Le mécanisme d'analyse locale de repli peut rester disponible sans JMS. |
| Les informations météo ne s'affichent pas | Coordonnées absentes ou invalides, ou service externe indisponible | Vérifier la latitude, la longitude et la connexion Internet. |
| Une erreur SQLite apparaît | Répertoire inaccessible ou fichier de base verrouillé | Arrêter le backend et vérifier les droits d'accès au répertoire `backend/data`. |

### Arrêt des services

Pour arrêter proprement les composants de l'application :

- Arrêter le simulateur IoT, le backend Java et FastAPI avec `Ctrl+C` dans leurs terminaux respectifs.
- Le script `stop-gharsa.ps1` peut être utilisé pour arrêter les processus Java/Python correspondant aux motifs Gharsa.
- Le broker ActiveMQ Artemis doit être arrêté séparément.

### Sauvegarde des données

Avant toute réinitialisation ou mise à jour du projet, il est recommandé de sauvegarder les données locales qui doivent être conservées.

Les éléments importants à sauvegarder sont :

```text
backend/data/gharsa.db
uploads/
```

Ne pas supprimer ces fichiers et répertoires si les données locales ou les images importées doivent être conservées.

---

## 🛡️ 14. Données, sécurité et limites

Cette section présente les principaux mécanismes de sécurité, les modalités de stockage des données et les limites du périmètre fonctionnel actuel de Gharsa.

### Sécurité et isolation des utilisateurs

La plateforme met en œuvre plusieurs mécanismes destinés à protéger les comptes et les données des utilisateurs :

- Les mots de passe sont hachés côté backend à l'aide de BCrypt.
- L'accès aux routes métier repose sur des jetons JWT.
- Les opérations relatives aux parcelles vérifient leur appartenance à l'utilisateur connecté.
- Le navigateur communique avec le backend Java ; les appels au service IA sont effectués côté backend.
- Les secrets du broker et le secret JWT doivent être configurés localement et ne doivent pas être versionnés dans le dépôt.

### Données et stockage

Les informations nécessaires au fonctionnement de la plateforme sont réparties entre la base de données locale et le répertoire de stockage des images.

- Les données métier sont conservées dans SQLite.
- Les images utilisées pour les diagnostics sont enregistrées dans le dossier `uploads/`.
- Les résultats de diagnostic sont associés à l'image, à la parcelle et à l'utilisateur.
- Les prévisions météorologiques sont récupérées auprès d'un service externe et nécessitent une connexion Internet.

### Limites du périmètre actuel

Le périmètre actuel de Gharsa présente plusieurs limites qu'il convient de prendre en compte :

- **Simulation IoT :** les capteurs utilisés sont virtuels. Cette version ne revendique pas de connexion à du matériel physique.
- **Périmètre du diagnostic IA :** le diagnostic est limité aux spécialistes Leaf et Branch dédiés à l'olivier.
- **Entraînement des modèles :** les checkpoints fournis sont intégrés au service et contrôlés au chargement. Le dépôt ne revendique pas leur entraînement.
- **Résultats de prédiction :** le score de confiance affiché correspond à la classe prédite. L'API actuelle ne retourne pas les probabilités individuelles de toutes les classes.
- **Seuils agricoles :** les seuils configurés sont des règles définies dans le cadre du projet. Ils doivent être validés par des spécialistes avant toute utilisation pour une décision agronomique réelle.
- **Messagerie JMS :** le broker ActiveMQ Artemis est nécessaire pour démontrer le fonctionnement de la messagerie JMS. Le backend dispose toutefois d'un mécanisme d'analyse locale de repli.
- **Déploiement :** l'application est documentée pour une exécution locale sur un ordinateur Windows. Un déploiement sur plusieurs machines ou en environnement de production nécessite une configuration complémentaire portant notamment sur le réseau, les secrets, CORS, les sauvegardes, la supervision et le renforcement de la sécurité.

---

## 👩‍💻 15. Équipe et organisation

Gharsa est développé dans le cadre d'un **projet académique réalisé par une équipe de deux étudiantes**. L'organisation du travail s'inspire de la méthodologie Scrum, avec une répartition des tâches et un découpage du développement en sprints.

Les responsabilités ont été structurées autour de deux axes techniques complémentaires, tout en conservant un travail commun sur l'intégration et la validation du système.

| Axe de travail | Périmètre de responsabilité |
|---|---|
| Interface, IA et intégration | Développement du frontend, conception de l'expérience utilisateur, service FastAPI, intégration des spécialistes IA, service météo et intégration des modules |
| Backend et systèmes distribués | API Java, authentification, SQLite, gestion des parcelles et des capteurs, communication TCP, simulateur IoT, JMS et moteur d'analyse |
| Travail commun | Définition des contrats d'API, intégration des composants, validation des parcours complets, documentation et préparation de la démonstration |

Le travail commun porte notamment sur la validation de deux parcours fonctionnels de bout en bout :

1. **Mesure → Persistance → Analyse → Alerte → Consultation dans l'interface.**
2. **Image → Sélection du spécialiste → Inférence IA → Sauvegarde → Affichage du résultat.**

---

<div align="center">

### 🌱 GHARSA

**La technologie au service de vos terres.**

*Projet académique — Plateforme AgriTech de suivi agricole et de diagnostic de l’olivier.*

</div>
