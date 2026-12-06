
## 🏗️ 4. Architecture générale

Gharsa repose sur une architecture modulaire et distribuée dans laquelle plusieurs composants indépendants collaborent pour assurer le suivi agricole, la collecte des données, leur analyse et le diagnostic intelligent des oliviers.

L'architecture s'articule autour d'un backend Java central qui coordonne les échanges entre l'interface web, les services spécialisés, la base de données et les systèmes externes.

### 4.1. Architecture des chaînes fonctionnelles

La plateforme s'organise autour de trois chaînes de traitement complémentaires.

#### 🌤️ A. Chaîne météorologique

Cette chaîne permet de récupérer les conditions météorologiques et les prévisions correspondant à la localisation géographique de chaque parcelle.

<p align="center">
  <img src="frontend/frontend/assets/Chaîne-météo.png" alt="Architecture de la chaîne météorologique" width="100%">
</p>

#### 📡 B. Chaîne IoT et surveillance agricole

Cette chaîne assure la simulation des capteurs, la transmission des mesures par TCP, leur enregistrement et leur exploitation par le moteur d'analyse agricole.

<p align="center">
  <img src="frontend/frontend/assets/Chaîne-IoT.png" alt="Architecture de la chaîne IoT" width="100%">
</p>

#### 🤖 C. Chaîne d'intelligence artificielle

Cette chaîne permet d'effectuer un diagnostic visuel des oliviers à partir d'une image, en utilisant deux modèles spécialisés : Leaf pour les feuilles et Branch pour les branches.

<p align="center">
  <img src="frontend/frontend/assets/Chaîne-IA.png" alt="Architecture de la chaîne d'intelligence artificielle" width="100%">
</p>

### 4.2. Rôle des composants

| Composant | Responsabilité principale | Technologie |
|---|---|---|
| Frontend Web | Interface utilisateur, navigation et visualisation des données | HTML, CSS, JavaScript |
| Backend | Logique métier, authentification, API REST et coordination des services | Java 17, Javalin |
| Base de données | Stockage des utilisateurs, parcelles, capteurs, mesures, alertes et diagnostics | SQLite |
| Serveur TCP | Réception des mesures transmises par le simulateur IoT | Java Sockets |
| Simulateur IoT | Génération périodique des mesures des quatre capteurs virtuels | Java, Maven |
| Service IA | Chargement des modèles et diagnostic des images | Python, FastAPI, PyTorch, timm |
| Système de messagerie | Publication et consommation des événements asynchrones | JMS, ActiveMQ Artemis, JNDI |
| Service météorologique | Récupération des conditions et prévisions météorologiques | Open-Meteo API |

### 4.3. Protocoles et mécanismes de communication

Les différents composants communiquent à travers des mécanismes adaptés à leurs responsabilités :

| Communication | Protocole / Mécanisme | Utilisation |
|---|---|---|
| Frontend ↔ Backend | HTTP / REST / JSON | Échange des données et accès aux fonctionnalités |
| Simulateur IoT → Backend | TCP / Sockets | Transmission des mesures des capteurs |
| Backend → Service IA | HTTP / Multipart | Envoi des images pour le diagnostic |
| Backend ↔ ActiveMQ Artemis | JMS / JNDI | Échange asynchrone des événements |
| Backend ↔ SQLite | JDBC | Persistance et consultation des données |
| Backend → Open-Meteo | HTTP / REST | Récupération des données météorologiques |

**Remarque :** La communication JMS dépend de la disponibilité et de la configuration du broker ActiveMQ Artemis. En son absence, le backend conserve un mécanisme local de traitement des mesures.

---

## 🔄 5. Parcours et flux de données

Cette section présente le fonctionnement des principales chaînes de traitement, depuis la collecte ou l'importation des données jusqu'à leur exploitation et leur affichage dans l'interface utilisateur.

### 5.1. Flux IoT : de la mesure à l'alerte

Le processus de surveillance agricole suit les étapes suivantes :

1. **Simulation :** le simulateur IoT Java génère périodiquement des mesures correspondant aux quatre types de capteurs virtuels.
2. **Transmission :** les mesures sont envoyées au backend à travers une connexion TCP sur le port `9090`.
3. **Validation et persistance :** le backend reçoit les données, les valide et les enregistre dans la base SQLite.
4. **Analyse :** le moteur d'analyse évalue les mesures à partir des seuils configurés dans `analysis-rules.json`.
5. **Gestion des alertes :** le système détermine l'état de la parcelle et crée ou met à jour les alertes correspondantes.
6. **Restitution :** les états, les mesures et les alertes sont consultables depuis le frontend.

Lorsque le broker est disponible, les événements peuvent également être diffusés à travers ActiveMQ Artemis en utilisant JMS.

### 5.2. Flux IA : de l'image au diagnostic

Le diagnostic intelligent repose sur une interaction entre l'utilisateur, le backend Java et le service FastAPI.

1. **Sélection :** l'utilisateur choisit une parcelle d'oliviers.
2. **Identification du spécialiste :** il sélectionne le type d'organe à analyser : `Leaf` ou `Branch`.
3. **Importation :** l'utilisateur importe une image au format accepté.
4. **Transmission :** le frontend transmet l'image au backend via une requête REST.
5. **Traitement :** le backend vérifie les autorisations et transmet l'image au service FastAPI.
6. **Inférence :** le modèle spécialisé effectue le prétraitement et la classification de l'image.
7. **Retour du résultat :** le service IA retourne la classe prédite et son score de confiance.
8. **Sauvegarde et affichage :** le backend enregistre le résultat et le rend disponible dans l'interface.

Les deux spécialistes fonctionnent indépendamment :

- **Leaf Specialist :** classification en 6 classes.
- **Branch Specialist :** classification en 4 classes.

### 5.3. Flux météorologique : de la localisation aux prévisions

Le service météorologique exploite les coordonnées géographiques enregistrées pour chaque parcelle.

1. **Localisation :** récupération de la latitude et de la longitude de la parcelle.
2. **Requête :** le backend Java transmet les coordonnées à l'API Open-Meteo via HTTP.
3. **Récupération :** l'API retourne les conditions météorologiques actuelles et les prévisions disponibles.
4. **Exploitation :** le backend traite les données reçues.
5. **Affichage :** le frontend présente les conditions météorologiques et les prévisions sur sept jours.

### 5.4. Synthèse des flux de données

| Chaîne | Donnée d'entrée | Traitement principal | Résultat |
|---|---|---|---|
| IoT | Mesures des capteurs virtuels | Transmission TCP, stockage et analyse | États agricoles et alertes |
| Intelligence artificielle | Image d'une feuille ou d'une branche | Classification par modèle spécialisé | Diagnostic et score de confiance |
| Météo | Coordonnées géographiques | Requête HTTP vers Open-Meteo | Conditions actuelles et prévisions |

Ces trois chaînes fonctionnelles sont intégrées au sein d'une même plateforme, permettant de centraliser les informations agricoles et de faciliter leur consultation depuis une interface web unique.
