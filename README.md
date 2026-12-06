<div align="center">

<img src="frontend/frontend/assets/gharsa-logo.png" alt="Gharsa" width="210">

# GHARSA
### Plateforme intelligente de suivi agricole et de diagnostic de l’olivier

**L’IoT, l’intelligence artificielle et les systèmes distribués au service de l’agriculture.**

<br>

![Java](https://img.shields.io/badge/Java-17+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.11+-3776AB?style=for-the-badge&logo=python&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-0.115-009688?style=for-the-badge&logo=fastapi&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-Embedded-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![License](https://img.shields.io/badge/License-Academic%20Project-78A33B?style=for-the-badge)

<br>

*Une seule interface pour suivre les parcelles, observer les conditions agricoles, détecter les situations à risque et assister le diagnostic visuel des oliviers.*

</div>

---

## Sommaire

- [1. Présentation](#-1-présentation)
- [2. Objectifs](#-2-objectifs)
- [3. Fonctionnalités](#-3-fonctionnalités-principales)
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

**Gharsa** est une plateforme AgriTech conçue pour accompagner le suivi d’une exploitation agricole, avec un premier périmètre fonctionnel centré sur les parcelles d’oliviers.

La plateforme rassemble plusieurs composants complémentaires :

- une interface web pour consulter et gérer les parcelles ;
- un backend Java exposant les services métier à travers une API REST ;
- une chaîne IoT simulée qui transmet les mesures de quatre types de capteurs ;
- un moteur d’analyse qui évalue les mesures, détermine l’état d’une parcelle et gère les alertes ;
- un service d’intelligence artificielle qui réalise un diagnostic visuel spécialisé des feuilles et des branches d’olivier ;
- un service météo qui récupère les prévisions à partir des coordonnées géographiques d’une parcelle.

L’application est conçue pour être exécutée localement sur **un seul ordinateur Windows**. Les différents composants communiquent entre eux à travers des interfaces définies : HTTP/REST, TCP et, lorsque le broker est disponible, JMS.

> **Périmètre actuel :** le diagnostic IA fourni dans cette version est spécialisé dans l’olivier. La simulation IoT utilise quatre capteurs virtuels par parcelle. Les mesures simulées servent à démontrer la chaîne de collecte et d’analyse ; elles ne proviennent pas de capteurs physiques.

---

## 🎯 2. Objectifs

| Objectif | Description |
|---|---|
| Centraliser le suivi | Regrouper les informations des parcelles dans un espace unique. |
| Observer les conditions | Consulter les mesures de l’humidité du sol, de la température du sol, de l’humidité de l’air et de la luminosité. |
| Détecter les situations à risque | Évaluer les mesures à l’aide de règles configurables et produire des alertes. |
| Faciliter l’interprétation | Présenter des états et des recommandations associés aux mesures. |
| Assister le diagnostic visuel | Analyser une image de feuille ou de branche d’olivier avec le spécialiste correspondant. |
| Ajouter le contexte météorologique | Consulter les conditions actuelles et les prévisions à sept jours pour une parcelle géolocalisée. |
| Illustrer une architecture distribuée | Faire communiquer plusieurs services indépendants au moyen de REST, TCP et JMS. |

---

## ✨ 3. Fonctionnalités principales

<details open>
<summary><strong>🌾 Gestion de l’exploitation</strong></summary>

- Création de compte et connexion.
- Authentification par jeton.
- Consultation et gestion des parcelles de l’utilisateur.
- Enregistrement des informations d’une parcelle : nom, coordonnées, superficie, culture, sol, date de plantation et stade de croissance.
- Création des quatre capteurs associés lors de la création d’une parcelle.

</details>

<details open>
<summary><strong>📡 Surveillance IoT et simulation des capteurs</strong></summary>

Chaque parcelle dispose de quatre capteurs virtuels :

| Type technique | Mesure | Unité |
|---|---|---|
| `SOIL_MOISTURE` | Humidité du sol | % |
| `SOIL_TEMPERATURE` | Température du sol | °C |
| `AIR_HUMIDITY` | Humidité de l’air | % |
| `LIGHT_INTENSITY` | Intensité lumineuse | lux |

Le simulateur génère des valeurs qui évoluent dans le temps. Il propose quatre modes :

- `NORMAL` : évolution dans des plages normales simulées ;
- `WARNING` : génération de valeurs correspondant à des situations d’avertissement ;
- `CRITICAL` : génération de valeurs correspondant à des situations critiques ;
- `RANDOM` : alternance contrôlée de régimes normaux, d’avertissement et critiques.

Les mesures sont envoyées au backend par TCP, puis enregistrées dans SQLite et transmises à la chaîne d’analyse.

</details>

<details open>
<summary><strong>📊 Analyse agricole et alertes</strong></summary>

- Évaluation des mesures à partir des règles définies dans `backend/src/main/resources/analysis-rules.json`.
- Classification de l’état d’une parcelle : `HEALTHY`, `WARNING`, `CRITICAL` ou `INSUFFICIENT_DATA`.
- Prise en compte de la fraîcheur des mesures ; l’analyse considère les données comme insuffisantes lorsqu’elles sont absentes ou trop anciennes.
- Création et mise à jour des alertes.
- Consultation des alertes ouvertes et fermées, ainsi que de leur historique.
- Consultation de recommandations associées aux mesures qui nécessitent une attention particulière.

Les seuils sont centralisés dans un fichier JSON afin de faciliter leur consultation et leur ajustement.

</details>

<details open>
<summary><strong>🍃 Diagnostic IA de l’olivier</strong></summary>

Le diagnostic s’effectue en trois étapes :

1. L’utilisateur sélectionne une parcelle d’oliviers.
2. Il choisit le spécialiste correspondant à l’organe à analyser : **Feuille (Leaf)** ou **Branche (Branch)**.
3. Il importe une image et lance l’analyse.

Le backend vérifie l’accès à la parcelle et transmet l’image au spécialiste sélectionné dans le service FastAPI. Le résultat comprend la classe prédite, le spécialiste utilisé et le score de confiance associé à la prédiction.

**Modèles intégrés :**

| Spécialiste | Fichier du checkpoint | Nombre de classes |
|---|---|---:|
| Feuille | `leaf_specialist_best.pth` | 6 |
| Branche | `branch_specialist_best.pth` | 4 |

**Classes du spécialiste Feuille :**

- `Fumagina`
- `Healthy_Leaf`
- `Mite_Damage`
- `Nutritional_Deficiency`
- `Peacock_Spot`
- `Virosis`

**Classes du spécialiste Branche :**

- `Black_Scale`
- `Fumagina`
- `Healthy_Branch`
- `Knot_Disease`

Les deux checkpoints sont configurés avec l’architecture `convnextv2_tiny.fcmae_ft_in22k_in1k_384`, une taille d’entrée de 384 × 384 pixels et un prétraitement RGB avec normalisation ImageNet. Le service vérifie les métadonnées et l’ordre des classes avant de charger les poids.

**Formats acceptés :** JPEG, PNG et WebP.  
**Taille maximale :** 10 Mo par image.

Le service renvoie la confiance de la classe prédite. Il ne fournit pas, dans sa réponse actuelle, une distribution de probabilités détaillée pour chacune des classes.

</details>

<details open>
<summary><strong>🌤️ Météo</strong></summary>

- Récupération des données météo à partir de la latitude et de la longitude de la parcelle.
- Affichage des conditions actuelles : température, température ressentie, humidité relative, précipitations, code météo et vitesse du vent.
- Prévisions quotidiennes sur sept jours.
- Données récupérées auprès de l’API [Open-Meteo](https://open-meteo.com/).

Une parcelle doit disposer de coordonnées géographiques valides pour demander une prévision localisée.

</details>

<details open>
<summary><strong>👤 Espace utilisateur</strong></summary>

- Inscription et connexion.
- Accès aux données propres à l’utilisateur.
- Consultation du profil.
- Déconnexion et suppression de la session locale.

</details>

---

## 🏗️ 4. Architecture générale

Gharsa adopte une architecture modulaire composée d’une interface web, d’un backend central et de services spécialisés.


### Vue d’ensemble

#### 1. Chaîne météorologique
![Chaîne météorologique](frontend/frontend/assets/Chaîne-météo.png)

#### 2. Chaîne IoT
![Chaîne IoT](frontend/frontend/assets/Chaîne-IoT.png)

#### 3. Chaîne Intelligence Artificielle
![Chaîne IA](frontend/frontend/assets/Chaîne-IA.png)

**Vue d’ensemble du système**

<table>
<tr><td align="center" bgcolor="#F1F4EE">
</td></tr>
</table>

text
Utilisateur
    |
    v
Frontend Web (HTML, CSS, JavaScript)
    |  HTTP / JSON (REST)
    v
Backend Java / Javalin (port 7070) <------> Base SQLite
    |                                      (utilisateurs, parcelles,
    |                                       capteurs, mesures, alertes,
    |                                       diagnostics)
    |
    +---- TCP (port 9090) <---- Simulateur IoT Java
    |
    +---- HTTP / multipart ----> Service IA FastAPI (port 8000)
    |                                |
    |                                +---- Modèle Leaf
    |                                +---- Modèle Branch
    |
    +---- HTTP -----------------> API météo Open-Meteo
    |
    +---- JMS / JNDI <----------> ActiveMQ Artemis
                                 (si le broker est actif)
```

### Rôle des composants

| Composant | Responsabilité | Technologie |
|---|---|---|
| Frontend | Interface utilisateur, navigation, formulaires et visualisation des résultats | HTML, CSS, JavaScript |
| Backend | Authentification, règles métier, gestion des parcelles, API et orchestration des services | Java 17, Javalin |
| Base de données | Persistance locale des utilisateurs, parcelles, capteurs, mesures, alertes et diagnostics | SQLite |
| Serveur TCP | Réception des messages envoyés par les capteurs virtuels | Java Sockets |
| Simulateur IoT | Production périodique des mesures des quatre capteurs | Java, Maven |
| Service IA | Chargement des checkpoints et inférence sur les images | Python, FastAPI, PyTorch, timm |
| Messagerie | Publication et consommation des événements de mesure et d’alerte | JMS, ActiveMQ Artemis, JNDI |
| Service météo | Récupération des données météo selon les coordonnées | Open-Meteo |

### Principes de communication

- **Navigateur → Backend :** requêtes HTTP/REST avec données JSON ; les routes protégées utilisent un jeton Bearer.
- **Simulateur → Backend :** connexion TCP locale sur le port `9090`, avec un message JSON par ligne.
- **Backend → Service IA :** requête HTTP multipart contenant l’image.
- **Backend ↔ Artemis :** communication JMS avec découverte des ressources par JNDI, lorsque le broker est configuré et actif.
- **Backend → SQLite :** accès local via JDBC.
- **Backend → Open-Meteo :** requête HTTP à partir des coordonnées de la parcelle.

---

## 🔄 5. Parcours et flux de données

### 5.1. Chaîne IoT : mesure → analyse → alerte

![Chaîne de traitement IoT](frontend/frontend/assets/Cha%C3%AEne-IoT.png)

Le simulateur transmet les mesures au serveur TCP du backend. Les données sont validées et enregistrées dans SQLite, puis exploitées par le moteur d’analyse afin de mettre à jour l’état des parcelles et les alertes. Lorsque JMS est configuré et disponible, les événements peuvent également être transmis via ActiveMQ Artemis.

### 5.2. Chaîne IA : image → diagnostic → résultat

<table>
<tr><td align="center" bgcolor="#F1F4EE">
<img src="frontend/frontend/assets/Cha%C3%AEne-IA.png" alt="Chaîne de traitement du diagnostic IA" width="100%">
</td></tr>
</table>

L’utilisateur sélectionne la parcelle et le spécialiste correspondant à l’organe à analyser (feuille ou branche), puis importe une image. Le backend transmet l’image au service FastAPI, qui exécute le modèle spécialisé et retourne la classe prédite ainsi que le score de confiance. Le résultat est ensuite présenté dans l’interface.

### 5.3. Chaîne météo

<table>
<tr><td align="center" bgcolor="#F1F4EE">
<img src="frontend/frontend/assets/Cha%C3%AEne-m%C3%A9t%C3%A9o.png" alt="Chaîne de traitement des données météorologiques" width="100%">
</td></tr>
</table>

Les coordonnées géographiques de chaque parcelle permettent de récupérer les informations météorologiques correspondantes via le service météo utilisé par l’application. Les données obtenues sont ensuite affichées dans l’interface.


### 5.3. Chaîne météo

```text
Parcelle
   |
   v
Latitude et longitude
   |
   v
Backend Java
   |
   | Requête HTTP
   v
API Open-Meteo
   |
   | Données météo et prévisions
   v
Backend Java
   |
   v
Interface météo
```

---

## 🧰 6. Technologies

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

> Les répertoires `database/` et `messaging/` existent dans le dépôt ; les implémentations principales correspondantes se trouvent respectivement dans `backend/` et dans le module Java de messagerie du backend.

---

## ⚙️ 8. Modules en détail

### 8.1. Frontend — interface web

Le frontend est une application web statique organisée autour de pages HTML, de feuilles de style CSS et de scripts JavaScript.

| Page | Fonction |
|---|---|
| `index.html` | Inscription et connexion |
| `dashboard.html` | Vue synthétique de l’exploitation |
| `parcels.html` | Gestion des parcelles |
| `sensors.html` | Consultation des capteurs et mesures |
| `weather.html` | Conditions et prévisions météo |
| `alerts.html` | Consultation et suivi des alertes |
| `ai-diagnosis.html` | Importation d’image et diagnostic spécialisé |
| `profile.html` | Informations du compte |

Le module `js/api.js` centralise les appels au backend, la gestion du jeton de session et les fonctions d’accès aux ressources.

### 8.2. Backend — API et logique métier

Le backend est construit autour de Javalin. Il initialise la base SQLite, enregistre les contrôleurs REST et démarre le serveur TCP ainsi que les composants de messagerie et d’analyse.

Les responsabilités sont réparties par package :

- `controller` : exposition des routes HTTP ;
- `service` : orchestration des opérations métier ;
- `repository` : accès à la base SQLite ;
- `model` : structures métier ;
- `config` : configuration et authentification ;
- `tcp` : réception des mesures ;
- `messaging` : événements JMS ;
- `analysis` : évaluation des mesures et gestion des alertes.

### 8.3. Base de données

La base utilisée est SQLite. Elle est initialisée à partir de :

`backend/src/main/resources/schema.sql`

Le fichier de base est créé localement dans :

`backend/data/gharsa.db`

Les principales entités persistées comprennent :

- utilisateurs ;
- parcelles ;
- capteurs ;
- mesures ;
- alertes ;
- états de condition des capteurs ;
- images importées ;
- résultats de diagnostic.

Aucun serveur de base de données séparé n’est nécessaire.

### 8.4. Moteur d’analyse agricole

Les seuils sont définis dans `analysis-rules.json`. Le moteur évalue les mesures reçues et associe un niveau, un message et une recommandation.

| Capteur | Seuil d’avertissement bas / haut | Seuil critique bas / haut |
|---|---:|---:|
| Humidité du sol | 30 % / 75 % | 20 % / 85 % |
| Température du sol | 8 °C / 32 °C | 3 °C / 38 °C |
| Humidité de l’air | 30 % / 85 % | 20 % / 95 % |
| Luminosité | — / 110 000 lux | — / 130 000 lux |

Ces valeurs sont les seuils actuellement définis dans le fichier de configuration du projet. Elles constituent des règles de démonstration et doivent être validées et adaptées au contexte agronomique réel avant tout usage opérationnel.

### 8.5. Messagerie et événements

Le backend utilise les ressources JMS configurées par JNDI :

| Destination | Rôle |
|---|---|
| `topic/sensor-events` | Diffusion des événements de mesures |
| `topic/agri-alerts` | Diffusion des événements d’alerte |

Configuration JNDI : `backend/src/main/resources/jndi.properties`.

Le broker Artemis est un composant optionnel pour l’exécution locale de base : la réception TCP, la persistance et le mécanisme d’analyse locale de repli sont prévus dans le code. Pour démontrer le transport asynchrone JMS et les abonnés, le broker doit être démarré et configuré.

### 8.6. Service IA

Le service FastAPI charge les deux spécialistes au démarrage. Chaque checkpoint est contrôlé par rapport aux métadonnées attendues : architecture, taille d’image et liste ordonnée des classes.

Les modèles sont chargés sur CPU (`map_location="cpu"`). Une machine disposant d’un GPU n’est donc pas obligatoire pour l’inférence dans cette configuration, mais les performances dépendent du processeur et de la mémoire disponibles.

---

## 🔌 9. API REST

Base URL locale :

```text
http://localhost:7070/api/v1
```

Les routes métier sont protégées par authentification, sauf les routes explicitement publiques comme le health check et les opérations d’authentification. Les routes protégées attendent :

```http
Authorization: Bearer <JWT>
```

### Authentification

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/auth/register` | Création d’un compte |
| `POST` | `/auth/login` | Connexion |
| `GET` | `/me` | Informations de l’utilisateur connecté |

### Parcelles

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots` | Lister les parcelles de l’utilisateur |
| `POST` | `/plots` | Créer une parcelle |
| `GET` | `/plots/{id}` | Consulter une parcelle |
| `PUT` | `/plots/{id}` | Modifier une parcelle |
| `DELETE` | `/plots/{id}` | Supprimer une parcelle |

### Capteurs et mesures

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots/{id}/sensors` | Lister les capteurs d’une parcelle |
| `GET` | `/plots/{id}/readings` | Consulter les mesures récentes |
| `GET` | `/plots/{id}/readings/history` | Consulter l’historique paginé |

### Analyse, alertes et recommandations

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/plots/{id}/analysis` | Obtenir l’analyse de la parcelle |
| `GET` | `/plots/{id}/alerts` | Lister les alertes |
| `GET` | `/plots/{id}/alerts/history` | Consulter l’historique filtré et paginé |
| `PATCH` | `/plots/{id}/alerts/{alertId}` | Modifier le statut d’une alerte |
| `GET` | `/plots/{id}/recommendations` | Obtenir les recommandations |

Les statuts d’alerte acceptés sont `OPEN` et `CLOSED`. Les niveaux utilisés par l’analyse comprennent `WARNING` et `CRITICAL`.

### Diagnostic IA

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/plots/{id}/diagnosis/{specialist}` | Diagnostiquer une image pour `leaf` ou `branch` |

Le corps de la requête est un formulaire `multipart/form-data` avec un champ fichier nommé `image`.

### Météo et santé

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/weather?latitude={lat}&longitude={lon}` | Récupérer les données météo |
| `GET` | `/health` | Vérifier la disponibilité du backend |

Santé du service IA :

```text
GET http://localhost:8000/health
```

### Exemple de message TCP

Le simulateur envoie une mesure JSON par ligne au serveur TCP :

```json
{
  "plotId": 3,
  "sensorType": "SOIL_MOISTURE",
  "value": 54.7,
  "unit": "%",
  "timestamp": "2026-12-06T10:15:00"
}
```

Le serveur répond par une ligne d’accusé de réception JSON.

---

## 💻 10. Installation et lancement sur un seul ordinateur

Le déploiement local de référence utilise **Windows 10/11**. Les commandes ci-dessous supposent que les terminaux sont ouverts à la racine du projet.

### 10.1. Prérequis

Installer :

| Outil | Version / remarque |
|---|---|
| Windows | Windows 10 ou 11 |
| JDK | 17 ou supérieur |
| Maven | 3.9 ou supérieur |
| Python | 3.11 ou supérieur |
| ActiveMQ Artemis | 2.57+ si la démonstration JMS est souhaitée |
| Navigateur | Version récente de Chrome, Edge ou Firefox |
| Connexion Internet | Installation initiale des dépendances et accès météo |

Prévoir de l’espace disque pour l’environnement Python, PyTorch et les deux checkpoints. Une machine avec au moins 8 Go de RAM est recommandée pour l’inférence CPU.

### 10.2. Vérifier les outils

Dans PowerShell :

```powershell
java -version
mvn -version
py --version
```

### 10.3. Installer les dépendances Java

Depuis la racine du projet :

```powershell
cd backend
mvn dependency:go-offline

cd ..\sensor-nodes
mvn dependency:go-offline

cd ..
```

### 10.4. Installer le service IA

Créer l’environnement virtuel :

```powershell
py -3 -m venv ai-service\.venv
```

Installer les dépendances :

```powershell
.\ai-service\.venv\Scripts\python.exe -m pip install --upgrade pip
.\ai-service\.venv\Scripts\python.exe -m pip install -r ai-service\requirements.txt
```

Vérifier la présence des deux fichiers :

```text
ai-service/models/leaf_specialist_best.pth
ai-service/models/branch_specialist_best.pth
```

Ne pas renommer ces fichiers : leurs noms sont utilisés par la configuration du service IA.

### 10.5. Configurer et démarrer ActiveMQ Artemis (optionnel)

Cette étape est nécessaire pour tester la diffusion JMS. Elle n’est pas indispensable au fonctionnement local de base de la collecte TCP et de l’analyse de repli.

Créer/configurer une instance Artemis dont l’accepteur écoute sur :

```text
tcp://localhost:61616
```

Les destinations JNDI attendues sont définies dans :

`backend/src/main/resources/jndi.properties`

Définir les identifiants du broker dans le terminal qui lancera le backend :

```powershell
$env:GHARSA_BROKER_USER = "admin"
$env:GHARSA_BROKER_PASSWORD = "VOTRE_MOT_DE_PASSE"
```

Démarrer le broker avec le chemin correspondant à votre installation, par exemple :

```powershell
C:\artemis\gharsa-broker\bin\artemis run
```

Le chemin ci-dessus est un exemple local : adaptez-le à l’emplacement réel de votre instance Artemis.

### 10.6. Démarrer le service IA

Ouvrir un nouveau terminal à la racine du projet :

```powershell
.\start-ai.ps1
```

Le service écoute sur :

```text
http://localhost:8000
```

Vérifier :

```powershell
Invoke-RestMethod http://localhost:8000/health
```

Les deux modèles doivent apparaître avec le statut `loaded`.

### 10.7. Démarrer le backend Java

Ouvrir un autre terminal :

```powershell
cd backend
mvn compile exec:java
```

Le backend expose l’API REST sur :

```text
http://localhost:7070
```

Le serveur TCP écoute sur le port `9090`.

Vérifier :

```powershell
Invoke-RestMethod http://localhost:7070/api/v1/health
```

Réponse attendue :

```json
{
  "status": "ok",
  "service": "gharsa-backend"
}
```

### 10.8. Démarrer le frontend

Ouvrir un autre terminal :

```powershell
cd frontend\frontend
py -m http.server 5500
```

Ouvrir ensuite :

```text
http://localhost:5500/index.html
```

> Utiliser un serveur HTTP local plutôt que d’ouvrir directement le fichier HTML avec `file://`, afin de permettre les requêtes vers l’API.

### 10.9. Créer une parcelle et lancer le simulateur

1. Créer un compte ou se connecter.
2. Ouvrir **Mes parcelles**.
3. Créer une parcelle et relever son identifiant numérique.
4. Ouvrir un nouveau terminal :

```powershell
cd sensor-nodes
mvn compile exec:java "-Dexec.args=1 5 60"
```

Remplacer `1` par l’identifiant réel de la parcelle créée.

Format des arguments :

```text
<plotId> <intervalleSecondes> <vitesse> [mode]
```

Exemple :

```powershell
mvn compile exec:java "-Dexec.args=3 5 60 WARNING"
```

Cela lance la simulation de la parcelle `3`, avec une mesure toutes les cinq secondes, une vitesse de simulation ×60 et le mode `WARNING`.

Modes disponibles : `NORMAL`, `WARNING`, `CRITICAL`, `RANDOM`.

Arrêter le simulateur avec `Ctrl+C`.

### 10.10. Ordre de démarrage recommandé

```text
1. ActiveMQ Artemis (optionnel, pour JMS)
2. Service IA FastAPI        : localhost:8000
3. Backend Java              : localhost:7070 + TCP 9090
4. Frontend HTTP             : localhost:5500
5. Simulateur IoT             : après création d'une parcelle
```

Chaque service doit être lancé dans son propre terminal.

---

## 🔐 11. Configuration

Le backend accepte les variables d’environnement suivantes :

| Variable | Valeur par défaut / usage |
|---|---|
| `GHARSA_AI_URL` | `http://localhost:8000` — adresse du service IA |
| `GHARSA_JWT_SECRET` | Secret de signature JWT ; définir une valeur locale robuste |
| `GHARSA_BROKER_USER` | Identifiant du broker Artemis |
| `GHARSA_BROKER_PASSWORD` | Mot de passe du broker Artemis |
| `GHARSA_UPLOAD_DIR` | `uploads` — répertoire de stockage des images |
| `GHARSA_AI_MAX_IMAGE_BYTES` | `10485760` — limite par défaut de 10 Mo côté IA |
| `GHARSA_API_BASE_URL` | Variable JavaScript globale facultative pour remplacer l’URL de l’API frontend |

Exemple PowerShell :

```powershell
$env:GHARSA_AI_URL = "http://localhost:8000"
$env:GHARSA_JWT_SECRET = "REMPLACER_PAR_UN_SECRET_LOCAL_LONG"
$env:GHARSA_BROKER_USER = "admin"
$env:GHARSA_BROKER_PASSWORD = "VOTRE_MOT_DE_PASSE"
```

Ces variables doivent être définies dans le terminal avant le démarrage du processus concerné. Ne jamais publier de véritables mots de passe ou secrets dans le dépôt.

Le frontend utilise par défaut :

```text
http://localhost:7070/api/v1
```

---

## ✅ 12. Vérification du fonctionnement

### Contrôles de disponibilité

| Composant | URL / port | Vérification |
|---|---|---|
| Frontend | `http://localhost:5500` | La page de connexion s’affiche |
| Backend REST | `http://localhost:7070/api/v1/health` | JSON avec `status: ok` |
| Réception TCP | `localhost:9090` | Le simulateur se connecte et reçoit un accusé |
| Service IA | `http://localhost:8000/health` | Les spécialistes `leaf` et `branch` sont `loaded` |
| Artemis | `localhost:61616` | Connexion du broker disponible si JMS est activé |

### Scénarios fonctionnels à vérifier

- [ ] Créer un compte et se connecter.
- [ ] Créer une parcelle et vérifier son apparition dans la liste.
- [ ] Vérifier la création des quatre capteurs associés.
- [ ] Démarrer le simulateur avec l’identifiant de cette parcelle.
- [ ] Vérifier la réception et l’affichage des mesures.
- [ ] Vérifier l’évolution de l’état de la parcelle.
- [ ] Vérifier la création et la consultation des alertes.
- [ ] Consulter les recommandations.
- [ ] Consulter la météo d’une parcelle ayant des coordonnées valides.
- [ ] Lancer un diagnostic Leaf sur une image adaptée.
- [ ] Lancer un diagnostic Branch sur une image adaptée.
- [ ] Vérifier la persistance des résultats après rechargement.
- [ ] Si Artemis est activé, vérifier la publication et la consommation des événements JMS.

Cette liste est une checklist de validation pour l’installation locale ; elle ne constitue pas, à elle seule, un rapport de tests automatisés.

---

## 🛠️ 13. Dépannage

| Symptôme | Cause possible | Vérification / solution |
|---|---|---|
| Le frontend ne contacte pas le backend | Backend arrêté ou mauvaise URL API | Vérifier le port `7070` et `GHARSA_API_BASE_URL`. |
| Le port `7070` est déjà utilisé | Une ancienne instance Java fonctionne encore | Identifier le processus avec `Get-NetTCPConnection -LocalPort 7070`. |
| Le port `9090` est déjà utilisé | Ancien serveur TCP actif | Arrêter l’instance précédente avant de relancer le backend. |
| Le service IA est `degraded` | Un checkpoint manque ou ne correspond pas aux métadonnées attendues | Vérifier les deux fichiers `.pth` et les logs de FastAPI. |
| Le diagnostic retourne `415` | Format d’image non accepté | Utiliser JPEG, PNG ou WebP. |
| Le diagnostic retourne `413` | Image supérieure à 10 Mo | Réduire la taille du fichier. |
| Le diagnostic retourne `422` | La parcelle sélectionnée n’est pas reconnue comme une parcelle d’oliviers | Vérifier le type de culture de la parcelle. |
| Aucune mesure n’apparaît | Simulateur arrêté, mauvais identifiant de parcelle ou backend indisponible | Vérifier le `plotId`, le port `9090` et les logs du simulateur. |
| Les alertes ne sont pas diffusées par JMS | Broker arrêté, identifiants absents ou JNDI inaccessible | Vérifier Artemis, le port `61616` et les variables du broker. L’analyse locale de repli peut rester disponible sans JMS. |
| La météo ne s’affiche pas | Coordonnées absentes/invalides ou service externe indisponible | Vérifier latitude, longitude et accès Internet. |
| Erreur SQLite | Répertoire non accessible ou base verrouillée | Arrêter le backend et vérifier les droits sur `backend/data`. |

### Arrêt des services

- Arrêter le simulateur, le backend et FastAPI avec `Ctrl+C` dans leurs terminaux respectifs.
- Le script `stop-gharsa.ps1` peut arrêter les processus Java/Python correspondant aux motifs Gharsa.
- Le broker Artemis doit être arrêté séparément.

Avant toute réinitialisation ou mise à jour, sauvegarder si nécessaire :

```text
backend/data/gharsa.db
uploads/
```

Ne pas supprimer ces éléments si les données locales doivent être conservées.

---

## 🛡️ 14. Données, sécurité et limites

### Sécurité et isolation

- Les mots de passe sont hachés côté backend avec BCrypt.
- L’accès aux routes métier repose sur des jetons JWT.
- Les opérations sur les parcelles vérifient leur appartenance à l’utilisateur connecté.
- Le navigateur communique avec le backend Java ; l’appel au service IA est effectué côté backend.
- Les secrets du broker et le secret JWT doivent être configurés localement et ne doivent pas être versionnés.

### Données et stockage

- Les données métier sont conservées dans SQLite.
- Les images de diagnostic sont enregistrées dans le dossier `uploads/`.
- Les résultats de diagnostic sont associés à l’image, à la parcelle et à l’utilisateur.
- Les prévisions météo proviennent d’un service externe et nécessitent une connexion Internet.

### Limites du périmètre actuel

- Les capteurs sont virtuels : aucune connexion à du matériel physique n’est revendiquée dans cette version.
- Le diagnostic IA est limité aux spécialistes feuille et branche de l’olivier.
- Les checkpoints fournis sont intégrés et contrôlés au chargement ; ce dépôt ne revendique pas leur entraînement.
- La confiance affichée correspond à la classe prédite ; l’API actuelle ne retourne pas les probabilités individuelles de toutes les classes.
- Les seuils agricoles sont des règles configurées dans le projet et doivent être validés par des spécialistes avant toute décision agronomique réelle.
- Le broker Artemis est requis pour la démonstration de la messagerie JMS, mais le backend possède un chemin d’analyse locale de repli.
- L’application est documentée pour une exécution locale sur un ordinateur Windows ; le déploiement multi-machine ou en production nécessite une configuration supplémentaire (réseau, secrets, CORS, sauvegardes, supervision et durcissement de sécurité).

---

## 👩‍💻 15. Équipe et organisation

Gharsa est développé dans le cadre d’un projet académique par une équipe de deux étudiantes, avec une organisation inspirée de Scrum et un découpage du travail en sprints.

Les responsabilités ont été organisées autour de deux axes complémentaires :

| Axe | Périmètre |
|---|---|
| Interface, IA et intégration | Frontend, expérience utilisateur, service FastAPI, intégration des spécialistes IA, météo et intégration des modules |
| Backend et systèmes distribués | API Java, authentification, SQLite, gestion des parcelles et capteurs, TCP, simulateur, JMS et moteur d’analyse |
| Travail commun | Contrats d’API, intégration, validation des parcours complets, documentation et préparation de la démonstration |

Le travail commun porte notamment sur deux parcours de bout en bout :

1. **Mesure → persistance → analyse → alerte → consultation dans l’interface.**
2. **Image → sélection du spécialiste → inférence IA → sauvegarde → résultat dans l’interface.**

---

<div align="center">

### GHARSA
**La technologie au service de vos terres.**

*Projet académique — Plateforme AgriTech de suivi agricole et de diagnostic de l’olivier.*

</div>
