# Gharsa — Backend

Backend Java de la plateforme **Gharsa** (surveillance agricole). Il reçoit les mesures de capteurs par TCP, les diffuse par JMS, analyse l'état des parcelles, génère des alertes et expose une API REST.

## Technologies

| Domaine | Choix |
|---|---|
| Langage / build | Java, Maven |
| API REST | Javalin 6.7.0 (port **7070**) |
| Base de données | SQLite (`gharsa.db`, créée au démarrage) |
| Authentification | bcrypt + JWT |
| Communication répartie | Serveur TCP (port **9090**) |
| Messagerie | JMS avec Apache ActiveMQ Artemis 2.57.0, recherches JNDI |

## Architecture

```
Simulateur de capteurs ──TCP 9090──► SensorTcpServer ──► SQLite (sensor_readings)
                                           │
                                           ▼ publication JMS
                                   topic/sensor-events
                                           │
                                           ▼ abonné
                                   Moteur d'analyse (règles à seuils)
                                      │             │
                              SQLite (alerts)   topic/agri-alerts
                                      │
                                      ▼
                          API REST /api/v1/plots/{id}/...
```

Le moteur n'analyse que les mesures qui passent par JMS : sans broker, il n'y a pas d'alertes.

### Organisation du code (`src/main/java/gharsa`)

- `config` : base de données, filtre d'authentification
- `controller` : routes REST (auth, parcelles, capteurs, analyse)
- `service` : logique métier (authentification, parcelles, mesures, jetons)
- `repository` : accès SQLite
- `tcp` : serveur TCP des capteurs
- `messaging` : producteur et abonnés JMS, ressources JNDI
- `analysis` : règles, moteur d'analyse, publication des alertes

## Prérequis

- JDK et Maven installés
- Un broker Artemis (instance `C:\artemis\gharsa-broker`)

## Configuration

Les identifiants du broker se passent par variables d'environnement. 

```cmd
set "GHARSA_BROKER_USER=admin"
set "GHARSA_BROKER_PASSWORD=<mot_de_passe_du_broker>"
```


## Démarrage

L'ordre compte. Chaque étape se lance dans sa propre fenêtre.

1. **Broker**
   ```cmd
   C:\artemis\gharsa-broker\bin\artemis run
   ```
   Attendre `Server is now active`.

2. **Backend** (à la racine du projet, là où se trouve `pom.xml`)
   ```cmd
   set "GHARSA_BROKER_USER=admin"
   set "GHARSA_BROKER_PASSWORD=<mot_de_passe_du_broker>"
   mvn compile exec:java
   ```
   Lignes attendues :
    - `Abonné JMS actif sur topic/sensor-events`
    - `Abonné JMS actif sur topic/agri-alerts`
    - `Listening on http://localhost:7070/`

3. **Simulateur de capteurs** : 

   Dans une fenêtre séparée, après le lancement du backend :
```
cd sensor-nodes
mvn compile exec:java -Dexec.args="<idParcelle> <intervalleSecondes> <vitesse>"
```

Exemple : `-Dexec.args="2 5 60"` simule la parcelle 2, une mesure toutes les 5 s, temps accéléré ×60.

Il envoie en continu les 4 mesures de chaque parcelle.

## Capteurs et protocole TCP

Quatre capteurs par parcelle : `SOIL_MOISTURE` (%), `SOIL_TEMPERATURE` (°C), `AIR_HUMIDITY` (%), `LIGHT_INTENSITY` (lux).

Le serveur TCP (port 9090) lit une ligne JSON par mesure et répond par une ligne :

```json
{"plotId":3,"sensorType":"SOIL_MOISTURE","value":12.0,"unit":"%"}
```
Réponse : `{"status":"OK"}`, ou `{"status":"ERROR","error":"..."}` .

## Messagerie JMS

| Topic | Contenu | Producteur | Abonné |
|---|---|---|---|
| `topic/sensor-events` | mesure : `plotId`, `sensorType`, `value`, `unit`, `measuredAt` | serveur TCP | moteur d'analyse |
| `topic/agri-alerts` | alerte ouverte (JSON complet) | moteur d'analyse | abonné d'affichage |

Les topics sont résolus par JNDI (`jndi.properties`).

## Moteur d'analyse

Chaque mesure reçue est comparée aux seuils de `src/main/resources/analysis-rules.json`. Trois niveaux : `HEALTHY`, `WARNING`, `CRITICAL`.

| Capteur | Warning | Critique |
|---|---|---|
| Humidité du sol | ≤ 30 ou ≥ 75 | ≤ 20 ou ≥ 85 |
| Température du sol | ≤ 8 ou ≥ 32 | ≤ 3 ou ≥ 38 |
| Humidité de l'air | ≤ 30 ou ≥ 85 | ≤ 20 ou ≥ 95 |
| Luminosité | ≥ 110000 | ≥ 130000 |

Les seuils sont indicatifs et modifiables dans le fichier JSON.

Règles de gestion des alertes :
- une seule alerte ouverte par parcelle et par type de capteur (garanti par un index unique en base) ;
- une mesure au même niveau ne crée pas de doublon ;
- si le niveau change, l'ancienne alerte est fermée et une nouvelle est ouverte ;
- une mesure normale ferme l'alerte ouverte.

## API REST

Base : `http://localhost:7070/api/v1`. Toutes les routes, sauf `health`, `auth/register` et `auth/login`, exigent l'en-tête `Authorization: Bearer <token>`.

| Méthode | Route | Rôle |
|---|---|---|
| GET | `/health` | état du service |
| POST | `/auth/register` | création de compte (`fullName`, `email`, `password`) |
| POST | `/auth/login` | connexion, renvoie le jeton |
| POST | `/plots` | création d'une parcelle (ses 4 capteurs sont créés avec elle) |
| GET | `/plots/{id}/sensors` | capteurs d'une parcelle |
| GET | `/plots/{id}/analysis` | état de la parcelle d'après la dernière mesure de chaque capteur |
| GET | `/plots/{id}/alerts?status=OPEN\|CLOSED` | alertes de la parcelle |
| GET | `/plots/{id}/recommendations` | recommandations pour les capteurs hors norme |

Une parcelle n'est accessible que par son propriétaire (sinon 404).

Exemple de réponse de `/plots/3/analysis` :

```json
{
  "plotId": 3,
  "status": "HEALTHY",
  "evaluatedAt": "2026-12-01T17:25:15",
  "sensors": [
    { "sensorType": "SOIL_MOISTURE", "value": 55.0, "unit": "%",
      "level": "HEALTHY", "message": "Humidité du sol normale",
      "recommendation": "Aucune action requise" }
  ]
}
```

## Test du moteur d'analyse

Arrêter le simulateur, démarrer le broker et le backend, puis dans PowerShell :

```powershell
cd C:\Users\masmo\Desktop\Gharsa\backend
.\test-alerte.ps1 -PlotId <id_parcelle> -Email <email> -Password <mot_de_passe_du_compte>
```

Le script envoie 12 % puis 12 % puis 55 % d'humidité du sol et vérifie : 1 alerte critique, pas de doublon, alerte fermée. La parcelle doit appartenir au compte utilisé.

## Base de données

Tables : `users`, `plots`, `sensors`, `sensor_readings`, `alerts`.

