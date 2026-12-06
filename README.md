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
- [2. Fonctionnalités principales](#-2-fonctionnalités-principales)
- [3. Architecture générale](#-3-architecture-générale)
- [4. Parcours et flux de données](#-4-parcours-et-flux-de-données)
- [5. Technologies](#-5-technologies)
- [6. Structure du dépôt](#-6-structure-du-dépôt)
- [7. Modules en détail](#-7-modules-en-détail)
- [8. API REST](#-8-api-rest)
- [9. Installation et lancement](#-9-installation-et-lancement-sur-un-seul-ordinateur)
- [10. Configuration](#-10-configuration)
- [11. Vérification du fonctionnement](#-11-vérification-du-fonctionnement)
- [12. Dépannage](#-12-dépannage)
- [13. Données, sécurité et limites](#-13-données-sécurité-et-limites)
- [14. Équipe et organisation](#-14-équipe-et-organisation)

---

## 🌱 1. Présentation

**Gharsa** est une plateforme AgriTech dédiée au suivi et à l’accompagnement des exploitations agricoles. Son périmètre actuel est orienté vers la surveillance des parcelles d’oliviers et le diagnostic visuel de leurs feuilles et de leurs branches.

Elle réunit, au sein d’une même solution, les outils nécessaires pour :

- centraliser le suivi des parcelles dans un espace unique de consultation et de gestion ;
- surveiller les conditions environnementales (sol, air, luminosité) ;
- détecter les situations à risque à l’aide de règles configurables et générer des alertes ;
- assister le diagnostic visuel des oliviers grâce à l’intelligence artificielle ;
- intégrer le contexte météorologique de chaque parcelle géolocalisée ;
- illustrer une architecture distribuée dont les composants communiquent en **HTTP/REST, TCP et JMS**.

L’application est conçue pour fonctionner localement sur **un seul ordinateur Windows**. Ses composants restent indépendants sur le plan fonctionnel.

> **Périmètre :** les mesures proviennent de capteurs virtuels et servent à illustrer la collecte et l’analyse. Le diagnostic IA est spécialisé dans l’olivier. Les limites complètes sont détaillées en [section 13](#-13-données-sécurité-et-limites).

---

## ✨ 2. Fonctionnalités principales

<details open>
<summary><strong>🌾 Gestion de l’exploitation agricole</strong></summary>

- Création d’un compte, authentification et gestion de la session par jeton.
- Consultation et gestion des parcelles de l’utilisateur connecté.
- Enregistrement des caractéristiques d’une parcelle : nom, coordonnées géographiques, superficie, type de culture, type de sol, date de plantation et stade de croissance.
- Création automatique des quatre capteurs associés à une parcelle lors de son enregistrement.
- Espace personnel : consultation du profil, déconnexion et suppression de la session locale.

</details>

<details open>
<summary><strong>📡 Surveillance IoT et simulation des capteurs</strong></summary>

Chaque parcelle est associée à quatre capteurs virtuels.

| Type technique | Mesure surveillée | Unité |
|---|---|---|
| `SOIL_MOISTURE` | Humidité du sol | % |
| `SOIL_TEMPERATURE` | Température du sol | °C |
| `AIR_HUMIDITY` | Humidité de l’air | % |
| `LIGHT_INTENSITY` | Intensité lumineuse | lux |

Un simulateur Java génère périodiquement des valeurs qui évoluent dans le temps. Il propose quatre modes :

- `NORMAL` : conditions normales simulées.
- `WARNING` : situations d’avertissement.
- `CRITICAL` : situations critiques.
- `RANDOM` : alternance contrôlée entre les trois régimes.

</details>

<details open>
<summary><strong>📊 Analyse agricole et gestion des alertes</strong></summary>

- Évaluation des mesures à partir de règles configurables.
- Classification de l’état d’une parcelle : `HEALTHY`, `WARNING`, `CRITICAL` ou `INSUFFICIENT_DATA`.
- Vérification de la fraîcheur des mesures : des données absentes ou trop anciennes entraînent l’état `INSUFFICIENT_DATA`.
- Création et mise à jour des alertes selon les résultats de l’analyse.
- Consultation des alertes ouvertes et fermées, ainsi que de leur historique.
- Recommandations associées aux mesures qui nécessitent une attention particulière.

</details>

<details open>
<summary><strong>🍃 Diagnostic IA spécialisé de l’olivier</strong></summary>

L’utilisateur sélectionne une parcelle d’oliviers, choisit le spécialiste correspondant à l’organe à analyser (**Feuille** ou **Branche**), importe une image et lance l’analyse. Le service retourne la classe prédite, le spécialiste utilisé et le score de confiance de la prédiction.

| Spécialiste | Fichier du checkpoint | Classes |
|---|---|---:|
| Feuille (Leaf) | `leaf_specialist_best.pth` | 6 |
| Branche (Branch) | `branch_specialist_best.pth` | 4 |

**Classes du spécialiste Feuille :** `Fumagina`, `Healthy_Leaf`, `Mite_Damage`, `Nutritional_Deficiency`, `Peacock_Spot`, `Virosis`.

**Classes du spécialiste Branche :** `Black_Scale`, `Fumagina`, `Healthy_Branch`, `Knot_Disease`.

**Formats acceptés :** JPEG, PNG et WebP, jusqu’à 10 Mo par image.

</details>

<details open>
<summary><strong>🌤️ Service météorologique</strong></summary>

À partir de la latitude et de la longitude d’une parcelle, la plateforme récupère auprès de l’API [Open-Meteo](https://open-meteo.com/) :

- les conditions actuelles : température, température ressentie, humidité relative, précipitations, code météo et vitesse du vent ;
- les prévisions quotidiennes sur sept jours.

Une parcelle doit disposer de coordonnées géographiques valides.

</details>

---

## 🏗️ 3. Architecture générale

Gharsa repose sur une **architecture modulaire et distribuée** : une interface web, un backend central et plusieurs composants spécialisés, chacun avec une responsabilité précise.

### 3.1. Vue d’ensemble du système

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

### 3.2. Rôle des composants

| Composant | Responsabilité principale | Technologie |
|---|---|---|
| Frontend | Interface utilisateur, navigation, formulaires et visualisation des résultats | HTML, CSS, JavaScript |
| Backend | Authentification, règles métier, gestion des parcelles, API et orchestration des services | Java 17, Javalin |
| Base de données | Persistance locale des utilisateurs, parcelles, capteurs, mesures, alertes et diagnostics | SQLite |
| Serveur TCP | Réception des messages transmis par les capteurs virtuels | Java Sockets |
| Simulateur IoT | Génération périodique des mesures des quatre capteurs | Java, Maven |
| Service IA | Chargement des checkpoints et inférence sur les images | Python, FastAPI, PyTorch, timm |
| Messagerie | Publication et consommation des événements de mesure et d’alerte | JMS, ActiveMQ Artemis, JNDI |
| Service météo | Informations météorologiques selon les coordonnées des parcelles | Open-Meteo |

### 3.3. Protocoles de communication

| Communication | Protocole / mécanisme | Détail |
|---|---|---|
| Navigateur → Backend | HTTP/REST, JSON | Les routes protégées utilisent un jeton Bearer |
| Simulateur IoT → Backend | TCP (port `9090`) | Un message JSON par ligne, avec accusé de réception |
| Backend → Service IA | HTTP, multipart/form-data | Envoi de l’image à diagnostiquer |
| Backend ↔ ActiveMQ Artemis | JMS / JNDI | Échange asynchrone, lorsque le broker est disponible |
| Backend ↔ SQLite | JDBC | Lecture et écriture des données locales |
| Backend → Open-Meteo | HTTP | Requête construite à partir des coordonnées de la parcelle |

---

## 🔄 4. Parcours et flux de données

### 4.1. Chaîne IoT : mesure → analyse → alerte

![Chaîne de traitement IoT](frontend/frontend/assets/Chaîne-IoT.png)

1. Le simulateur génère les valeurs des quatre capteurs d’une parcelle et les transmet en TCP au backend (port `9090`).
2. Le backend vérifie la validité des messages et enregistre les mesures dans SQLite.
3. Le moteur d’analyse évalue les mesures selon les seuils de `analysis-rules.json` et détermine l’état de la parcelle.
4. Les alertes sont créées ou mises à jour, puis consultables dans l’interface web.

Lorsque le broker ActiveMQ Artemis est disponible, les événements de mesure et d’alerte sont aussi transmis par JMS.

### 4.2. Chaîne IA : image → diagnostic → résultat

![Chaîne de traitement du diagnostic IA](frontend/frontend/assets/Chaîne-IA.png)

1. Le frontend transmet l’image, la parcelle et le spécialiste choisi (`leaf` ou `branch`) au backend.
2. Le backend vérifie l’accès de l’utilisateur à la parcelle, puis envoie l’image au service FastAPI en multipart.
3. FastAPI sélectionne le modèle correspondant, prétraite l’image et réalise l’inférence.
4. Le résultat (classe prédite, spécialiste, confiance) remonte au backend, qui le sauvegarde, puis s’affiche dans l’interface.

Les deux spécialistes fonctionnent indépendamment l’un de l’autre.

### 4.3. Chaîne météo : localisation → récupération → affichage

![Chaîne de traitement des données météorologiques](frontend/frontend/assets/Chaîne-météo.png)

1. Le frontend récupère la latitude et la longitude de la parcelle et les transmet au backend.
2. Le backend interroge l’API Open-Meteo, traite la réponse et la renvoie au frontend.
3. L’utilisateur consulte les conditions actuelles et les prévisions sur sept jours.

---

## 🧰 5. Technologies

**Frontend**

- HTML5, CSS3, JavaScript (Vanilla), interface responsive
- `fetch` et `FormData` pour les échanges avec l’API

**Backend et persistance**

- Java 17, Maven, Javalin 6.7.0
- Jackson 2.18.2, SQLite JDBC 3.47.1.0
- jBCrypt 0.4, java-jwt 4.4.0

**IoT et systèmes distribués**

- Java Sockets / TCP
- JMS, Apache ActiveMQ Artemis 2.57.0, JNDI
- Événements JSON

**Intelligence artificielle**

- Python 3.11 ou supérieur
- FastAPI 0.115.6, Uvicorn 0.34.0
- PyTorch 2.5.1, Torchvision 0.20.1, timm 1.0.12, Pillow 11.1.0
- Checkpoints `.pth` spécialisés pour les feuilles et les branches d’olivier

**Service externe**

- Open-Meteo Forecast API

---

## 📁 6. Structure du dépôt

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

> **Remarque :** les répertoires `database/` et `messaging/` existent dans le dépôt, mais leurs implémentations principales se trouvent dans `backend/`.

---

## ⚙️ 7. Modules en détail

### 7.1. Frontend — interface web

Application web statique en HTML, CSS et JavaScript, organisée en pages dédiées.

| Page | Fonctionnalité |
|---|---|
| `index.html` | Inscription et connexion |
| `dashboard.html` | Vue synthétique de l’exploitation |
| `parcels.html` | Gestion des parcelles |
| `sensors.html` | Consultation des capteurs et des mesures |
| `weather.html` | Conditions et prévisions météo |
| `alerts.html` | Consultation et suivi des alertes |
| `ai-diagnosis.html` | Importation d’image et diagnostic spécialisé |
| `profile.html` | Informations du compte |

Le fichier `js/api.js` centralise les appels à l’API, la gestion du jeton de session et l’accès aux ressources du backend.

### 7.2. Backend — API et logique métier

Développé en Java avec Javalin, le backend coordonne les fonctionnalités et les services spécialisés. Au démarrage, il initialise la base SQLite, enregistre les contrôleurs REST, démarre le serveur TCP, initialise la messagerie et active le moteur d’analyse.

| Package | Responsabilité |
|---|---|
| `controller` | Exposition des routes HTTP et traitement des requêtes REST |
| `service` | Orchestration des opérations et logique métier |
| `repository` | Accès aux données stockées dans SQLite |
| `model` | Structures et objets métier |
| `config` | Configuration de l'application, de la base et de l'authentification |
| `tcp` | Réception et traitement des mesures transmises par TCP |
| `messaging` | Producteurs et abonnés JMS |
| `analysis` | Évaluation des mesures et gestion des alertes |

### 7.3. Base de données

**SQLite** est une base embarquée : aucun serveur de base de données séparé n’est nécessaire.

- Schéma : `backend/src/main/resources/schema.sql`
- Fichier local : `backend/data/gharsa.db`
- Entités persistées : utilisateurs, parcelles, capteurs, mesures, alertes, états de condition des capteurs, images importées et résultats de diagnostic.

### 7.4. Moteur d'analyse agricole

Les seuils sont centralisés dans `backend/src/main/resources/analysis-rules.json`. Ils permettent d’ajuster les règles sans modifier le code source.

| Capteur | Seuil d’avertissement bas / haut | Seuil critique bas / haut |
|---|---:|---:|
| Humidité du sol | 30 % / 75 % | 20 % / 85 % |
| Température du sol | 8 °C / 32 °C | 3 °C / 38 °C |
| Humidité de l’air | 30 % / 85 % | 20 % / 95 % |
| Luminosité | — / 110 000 lux | — / 130 000 lux |

À partir de ces règles, le moteur associe aux mesures un niveau d'état, un message et, si nécessaire, une recommandation.

### 7.5. Messagerie et événements

Le backend intègre une communication asynchrone basée sur **JMS**, avec **Apache ActiveMQ Artemis** comme broker et **JNDI** pour la découverte des ressources (configuration : `backend/src/main/resources/jndi.properties`).

| Destination | Rôle |
|---|---|
| `topic/sensor-events` | Événements liés aux mesures des capteurs |
| `topic/agri-alerts` | Événements liés aux alertes agricoles |

Le broker est **optionnel** pour l’exécution locale de base : la réception TCP, la persistance et l’analyse locale de repli fonctionnent sans lui. Il doit en revanche être démarré pour démontrer le transport JMS et les abonnés.

### 7.6. Service IA

Développé avec FastAPI, le service charge les deux spécialistes au démarrage. Chaque checkpoint est vérifié avant utilisation (architecture, taille d’entrée, ordre des classes attendues).

- Architecture des deux modèles : `convnextv2_tiny.fcmae_ft_in22k_in1k_384`.
- Entrée : images RGB de **384 × 384 pixels**, normalisées selon les paramètres ImageNet.
- Chargement sur CPU (`map_location="cpu"`) : un GPU n’est pas obligatoire, mais les performances dépendent du processeur et de la mémoire.
- Réponse : la confiance de la classe prédite, sans distribution détaillée des probabilités par classe.

---

## 🔌 8. API REST

**URL de base locale :** `http://localhost:7070/api/v1`

Les routes métier sont protégées par un jeton JWT transmis dans l'en-tête `Authorization: Bearer <JWT>`, à l'exception des routes publiques (authentification et contrôle de disponibilité).

### Authentification

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/auth/register` | Création d'un compte utilisateur |
| `POST` | `/auth/login` | Authentification et connexion |
| `GET` | `/me` | Informations de l'utilisateur connecté |

### Gestion des parcelles

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots` | Lister les parcelles de l'utilisateur connecté |
| `POST` | `/plots` | Créer une nouvelle parcelle |
| `GET` | `/plots/{id}` | Consulter une parcelle |
| `PUT` | `/plots/{id}` | Modifier une parcelle |
| `DELETE` | `/plots/{id}` | Supprimer une parcelle |

### Capteurs et mesures

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots/{id}/sensors` | Lister les capteurs d'une parcelle |
| `GET` | `/plots/{id}/readings` | Consulter les mesures récentes |
| `GET` | `/plots/{id}/readings/history` | Historique paginé des mesures |

### Analyse, alertes et recommandations

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots/{id}/analysis` | Analyse de l'état d'une parcelle |
| `GET` | `/plots/{id}/alerts` | Alertes d'une parcelle |
| `GET` | `/plots/{id}/alerts/history` | Historique filtré et paginé des alertes |
| `PATCH` | `/plots/{id}/alerts/{alertId}` | Modifier le statut d'une alerte |
| `GET` | `/plots/{id}/recommendations` | Recommandations associées à une parcelle |

Statuts d'alerte acceptés : `OPEN`, `CLOSED`. Niveaux produits par le moteur d'analyse : `WARNING`, `CRITICAL`.

### Diagnostic IA

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/plots/{id}/diagnosis/{specialist}` | Diagnostiquer une image avec le spécialiste `leaf` ou `branch` |

Le corps de la requête est en `multipart/form-data` et contient un champ fichier nommé `image`.

### Météo et santé

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/weather?latitude={lat}&longitude={lon}` | Données météorologiques |
| `GET` | `/health` | Disponibilité du backend |

La disponibilité du service IA se contrôle avec `GET http://localhost:8000/health`.

### Exemple de message TCP

Le simulateur transmet une mesure sous la forme d'un message JSON par ligne. Le serveur TCP renvoie une ligne d'accusé de réception.

```json
{
  "plotId": 3,
  "sensorType": "SOIL_MOISTURE",
  "value": 54.7,
  "unit": "%",
  "timestamp": "2026-12-06T10:15:00"
}
```

---

## 💻 9. Installation et lancement sur un seul ordinateur

Le déploiement local de référence est prévu pour **Windows 10/11**. Les commandes supposent que les terminaux PowerShell sont ouverts à la racine du projet, sauf indication contraire.

### 9.1. Prérequis

| Outil | Version / remarque |
|---|---|
| Windows | Windows 10 ou Windows 11 |
| JDK | Version 17 ou supérieure |
| Maven | Version 3.9 ou supérieure |
| Python | Version 3.11 ou supérieure |
| ActiveMQ Artemis | Version 2.57+ si la démonstration JMS est souhaitée |
| Navigateur web | Version récente de Chrome, Edge ou Firefox |
| Connexion Internet | Installation des dépendances et accès au service météo |

Prévoir suffisamment d'espace disque pour l'environnement Python, PyTorch et les deux checkpoints, ainsi qu'au moins **8 Go de RAM** pour l'inférence sur CPU.

Pour vérifier les outils installés :

```powershell
java -version
mvn -version
py --version
```

### 9.2. Installer les dépendances Java

```powershell
cd backend
mvn dependency:go-offline

cd ..\sensor-nodes
mvn dependency:go-offline

cd ..
```

### 9.3. Installer le service IA

Créer l'environnement virtuel, puis installer les dépendances :

```powershell
py -3 -m venv ai-service\.venv

.\ai-service\.venv\Scripts\python.exe -m pip install --upgrade pip
.\ai-service\.venv\Scripts\python.exe -m pip install -r ai-service\requirements.txt
```

Vérifier la présence des deux checkpoints dans `ai-service/models/` :

```text
ai-service/models/leaf_specialist_best.pth
ai-service/models/branch_specialist_best.pth
```

**Attention :** ces noms de fichiers sont utilisés par le service IA et ne doivent pas être modifiés.

### 9.4. Configurer et démarrer ActiveMQ Artemis (optionnel)

Cette étape n'est nécessaire que pour tester la communication asynchrone JMS.

Créer une instance Artemis dont l'accepteur écoute sur `tcp://localhost:61616`, puis définir les identifiants du broker dans le terminal qui lancera le backend (voir [section 10](#-10-configuration)) :

```powershell
$env:GHARSA_BROKER_USER = "admin"
$env:GHARSA_BROKER_PASSWORD = "VOTRE_MOT_DE_PASSE"
```

Démarrer le broker (adapter le chemin à l'installation locale) :

```powershell
C:\artemis\gharsa-broker\bin\artemis run
```

### 9.5. Démarrer le service IA

```powershell
.\start-ai.ps1
```

Le service FastAPI écoute sur `http://localhost:8000`.

### 9.6. Démarrer le backend Java

```powershell
cd backend
mvn compile exec:java
```

Le backend expose l'API REST sur `http://localhost:7070` et le serveur TCP sur le port `9090`.

### 9.7. Démarrer le frontend

```powershell
cd frontend\frontend
py -m http.server 5500
```

Le frontend est accessible sur `http://localhost:5500/index.html`.

> Utiliser un serveur HTTP local plutôt que le protocole `file://` facilite les requêtes vers l'API backend.

### 9.8. Créer une parcelle et lancer le simulateur IoT

1. Ouvrir l'application, créer un compte ou se connecter.
2. Accéder à **Mes parcelles** et créer une parcelle.
3. Relever l'identifiant numérique attribué à la parcelle.
4. Dans un nouveau terminal, démarrer le simulateur avec cet identifiant :

```powershell
cd sensor-nodes
mvn compile exec:java "-Dexec.args=1 5 60"
```

**Format des arguments :**

```text
<plotId> <intervalleSecondes> <vitesse> [mode]
```

Exemple avec le mode `WARNING` : la commande suivante simule la parcelle `3`, avec un intervalle de 5 secondes et une vitesse de ×60.

```powershell
mvn compile exec:java "-Dexec.args=3 5 60 WARNING"
```

Modes disponibles : `NORMAL`, `WARNING`, `CRITICAL`, `RANDOM`. Pour arrêter le simulateur, utiliser `Ctrl+C`.

### 9.9. Ordre de démarrage recommandé

```text
1. ActiveMQ Artemis (optionnel, pour JMS)
2. Service IA FastAPI         : localhost:8000
3. Backend Java               : localhost:7070 + TCP 9090
4. Frontend HTTP              : localhost:5500
5. Simulateur IoT             : après la création d'une parcelle
```

Chaque composant doit être lancé dans son propre terminal. Les contrôles de bon démarrage sont listés en [section 11](#-11-vérification-du-fonctionnement).

---

## 🔐 10. Configuration

### Variables d'environnement du backend

| Variable | Valeur par défaut / utilisation |
|---|---|
| `GHARSA_AI_URL` | `http://localhost:8000` — adresse du service IA |
| `GHARSA_JWT_SECRET` | Secret de signature des jetons JWT ; définir une valeur locale robuste |
| `GHARSA_BROKER_USER` | Identifiant de connexion au broker Artemis |
| `GHARSA_BROKER_PASSWORD` | Mot de passe de connexion au broker Artemis |
| `GHARSA_UPLOAD_DIR` | `uploads` — répertoire de stockage des images |
| `GHARSA_AI_MAX_IMAGE_BYTES` | `10485760` — limite par défaut de 10 Mo côté IA |
| `GHARSA_API_BASE_URL` | Variable JavaScript globale facultative remplaçant l'URL de l'API utilisée par le frontend (par défaut `http://localhost:7070/api/v1`) |

### Exemple PowerShell

Les variables sont propres au terminal où elles sont définies : elles doivent l'être dans le terminal qui lance le processus concerné.

```powershell
$env:GHARSA_AI_URL = "http://localhost:8000"
$env:GHARSA_JWT_SECRET = "REMPLACER_PAR_UN_SECRET_LOCAL_LONG"
$env:GHARSA_BROKER_USER = "admin"
$env:GHARSA_BROKER_PASSWORD = "VOTRE_MOT_DE_PASSE"
```

> **Sécurité :** ne jamais publier de véritables mots de passe, clés ou secrets dans le dépôt Git.

---

## ✅ 11. Vérification du fonctionnement

### Contrôles de disponibilité

| Composant | URL / port | Vérification attendue |
|---|---|---|
| Frontend | `http://localhost:5500` | La page de connexion s'affiche |
| Backend REST | `http://localhost:7070/api/v1/health` | Réponse `{"status": "ok", "service": "gharsa-backend"}` |
| Réception TCP | `localhost:9090` | Le simulateur se connecte et reçoit un accusé de réception |
| Service IA | `http://localhost:8000/health` | Les spécialistes `leaf` et `branch` ont le statut `loaded` |
| Artemis | `localhost:61616` | Le broker accepte les connexions lorsque JMS est activé |

Les contrôles HTTP peuvent se faire avec PowerShell :

```powershell
Invoke-RestMethod http://localhost:8000/health
Invoke-RestMethod http://localhost:7070/api/v1/health
```

### Scénarios fonctionnels à vérifier

- [ ] Créer un compte utilisateur et se connecter.
- [ ] Créer une parcelle et vérifier son apparition dans la liste.
- [ ] Vérifier la création des quatre capteurs associés.
- [ ] Démarrer le simulateur avec l'identifiant de cette parcelle.
- [ ] Vérifier la réception et l'affichage des mesures.
- [ ] Vérifier l'évolution de l'état de la parcelle.
- [ ] Vérifier la création et la consultation des alertes.
- [ ] Consulter les recommandations associées aux mesures.
- [ ] Consulter la météo d'une parcelle disposant de coordonnées valides.
- [ ] Lancer un diagnostic Leaf, puis un diagnostic Branch, à partir d'images adaptées.
- [ ] Vérifier la persistance des résultats après le rechargement de la page.
- [ ] Si Artemis est activé, vérifier la publication et la consommation des événements JMS.

> Cette liste est une checklist de validation fonctionnelle. Elle ne représente pas un rapport de tests automatisés.

---

## 🛠️ 12. Dépannage

| Symptôme | Cause possible | Vérification / solution |
|---|---|---|
| Le frontend ne contacte pas le backend | Backend arrêté ou URL de l'API incorrecte | Vérifier que le backend fonctionne sur le port `7070` et contrôler `GHARSA_API_BASE_URL`. |
| Le port `7070` est déjà utilisé | Une ancienne instance Java est active | Identifier le processus avec `Get-NetTCPConnection -LocalPort 7070`, puis l'arrêter. |
| Le port `9090` est déjà utilisé | Un ancien serveur TCP est actif | Arrêter l'ancienne instance du backend avant de relancer. |
| Le service IA est en statut `degraded` | Un checkpoint est absent ou ne correspond pas aux métadonnées attendues | Vérifier la présence des deux fichiers `.pth` et consulter les logs de FastAPI. |
| Diagnostic : erreur `415` | Format d'image non accepté | Utiliser une image JPEG, PNG ou WebP. |
| Diagnostic : erreur `413` | Image trop volumineuse | Réduire le fichier sous la limite de 10 Mo. |
| Diagnostic : erreur `422` | La parcelle n'est pas reconnue comme une parcelle d'oliviers | Vérifier le type de culture de la parcelle. |
| Aucune mesure dans l'interface | Simulateur arrêté, `plotId` incorrect ou backend indisponible | Vérifier le `plotId`, le port `9090` et les logs du simulateur. |
| Alertes non diffusées par JMS | Broker arrêté, identifiants absents ou ressources JNDI inaccessibles | Vérifier Artemis, le port `61616` et les variables du broker. L'analyse locale de repli reste disponible sans JMS. |
| Météo non affichée | Coordonnées absentes ou invalides, ou service externe indisponible | Vérifier la latitude, la longitude et la connexion Internet. |
| Erreur SQLite | Répertoire inaccessible ou base verrouillée | Arrêter le backend et vérifier les droits sur `backend/data`. |

### Arrêt des services

- Arrêter le simulateur, le backend Java et FastAPI avec `Ctrl+C` dans leurs terminaux.
- Le script `stop-gharsa.ps1` arrête les processus Java/Python correspondant aux motifs Gharsa.
- Le broker ActiveMQ Artemis doit être arrêté séparément.

### Sauvegarde des données

Avant toute réinitialisation ou mise à jour, sauvegarder les données à conserver :

```text
backend/data/gharsa.db
uploads/
```

---

## 🛡️ 13. Données, sécurité et limites

### Sécurité et isolation des utilisateurs

- Les mots de passe sont hachés côté backend avec BCrypt.
- L'accès aux routes métier repose sur des jetons JWT.
- Les opérations sur les parcelles vérifient leur appartenance à l'utilisateur connecté.
- Le navigateur ne communique qu'avec le backend Java : les appels au service IA sont faits côté backend.
- Le secret JWT et les secrets du broker doivent être configurés localement et ne jamais être versionnés.

### Données et stockage

- Les données métier sont conservées dans SQLite.
- Les images de diagnostic sont enregistrées dans `uploads/`, et les résultats sont associés à l'image, à la parcelle et à l'utilisateur.
- Les prévisions météo sont récupérées auprès d'un service externe et nécessitent une connexion Internet.

### Limites du périmètre actuel

- **Simulation IoT :** les capteurs sont virtuels. Cette version ne revendique pas de connexion à du matériel physique.
- **Périmètre du diagnostic IA :** limité aux spécialistes Leaf et Branch dédiés à l'olivier. Les checkpoints sont intégrés et contrôlés au chargement ; le dépôt ne revendique pas leur entraînement.
- **Résultats de prédiction :** le score de confiance porte sur la classe prédite uniquement.
- **Seuils agricoles :** ce sont des règles de démonstration définies dans le cadre du projet. Elles doivent être validées par des spécialistes avant toute décision agronomique réelle.
- **Messagerie JMS :** le broker Artemis est nécessaire pour démontrer JMS ; un mécanisme d'analyse locale de repli existe sans lui.
- **Déploiement :** l'application est documentée pour une exécution locale sur Windows. Un déploiement multi-machines ou en production nécessite une configuration complémentaire (réseau, secrets, CORS, sauvegardes, supervision, renforcement de la sécurité).

---

## 👩‍💻 14. Équipe et organisation

Gharsa est un **projet académique réalisé par une équipe de deux étudiantes**. L'organisation du travail s'inspire de la méthodologie Scrum, avec une répartition des tâches et un découpage en sprints.

| Axe de travail | Périmètre de responsabilité |
|---|---|
| Interface, IA et intégration | Frontend, expérience utilisateur, service FastAPI, spécialistes IA, service météo et intégration des modules |
| Backend et systèmes distribués | API Java, authentification, SQLite, parcelles et capteurs, communication TCP, simulateur IoT, JMS et moteur d'analyse |
| Travail commun | Contrats d'API, intégration des composants, validation des parcours complets, documentation et préparation de la démonstration |

Le travail commun porte notamment sur la validation de deux parcours de bout en bout :

1. **Mesure → Persistance → Analyse → Alerte → Consultation dans l'interface.**
2. **Image → Sélection du spécialiste → Inférence IA → Sauvegarde → Affichage du résultat.**

---

<div align="center">

### 🌱 GHARSA

**La technologie au service de vos terres.**

*Projet académique — Plateforme AgriTech de suivi agricole et de diagnostic de l’olivier.*

</div>
