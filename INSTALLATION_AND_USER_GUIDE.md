# Gharsa — Installation and user guide

## 1. Prerequisites

The supported deployment is one Windows 10/11 computer. Install JDK 17 or newer, Maven 3.9+, Python 3.11 or newer, Git (optional), and Apache ActiveMQ Artemis 2.57+ if JMS demonstrations are required. Reserve at least 4 GB of disk space for the Python/PyTorch environment and model checkpoints, and use a machine with at least 8 GB RAM for CPU inference. Internet access is required for first-time dependency installation and Open-Meteo requests.

The application uses Java/Javalin, SQLite (embedded by the Java dependency), TCP on `127.0.0.1:9090`, the REST API on `localhost:7070`, FastAPI on `localhost:8000`, and Artemis on `localhost:61616`.

## 2. Installation

Open PowerShell in the project root:

```powershell
cd C:\path\to\Gharsa\backend
mvn -version
mvn dependency:go-offline
cd ..\sensor-nodes
mvn dependency:go-offline
cd ..

py -3 -m venv ai-service\.venv
.\ai-service\.venv\Scripts\python.exe -m pip install --upgrade pip
.\ai-service\.venv\Scripts\python.exe -m pip install -r ai-service\requirements.txt
```

The two checkpoints must remain in `ai-service\models\`: `leaf_specialist_best.pth` and `branch_specialist_best.pth`. The AI service validates their architecture, image size, and exact class metadata before exposing prediction endpoints.

For JMS, create a local Artemis broker and ensure its acceptor listens on `tcp://localhost:61616`. The broker username and password are supplied only through environment variables; do not commit credentials.

## 3. Configuration

The Java backend reads these optional environment variables:

```powershell
$env:GHARSA_JWT_SECRET = 'replace-with-a-long-local-secret'
$env:GHARSA_AI_URL = 'http://localhost:8000'
$env:GHARSA_BROKER_USER = 'admin'
$env:GHARSA_BROKER_PASSWORD = 'local-broker-password'
```

The SQLite file is created at `backend\data\gharsa.db`. It is initialized from `backend\src\main\resources\schema.sql`; no database server is required. The frontend defaults to `http://localhost:7070/api/v1`. To use another backend, define `window.GHARSA_API_BASE_URL` before loading `js/api.js`.

## 4. Startup

Start services in this order:

1. Start Artemis, if JMS and distributed alert delivery are being demonstrated:
   `C:\artemis\gharsa-broker\bin\artemis run`
2. Start FastAPI in another PowerShell window:
   `cd C:\path\to\Gharsa; .\start-ai.ps1`
3. Start the Java backend:
   `cd C:\path\to\Gharsa\backend; mvn compile exec:java`
4. Serve the static frontend from another window, for example:
   `cd C:\path\to\Gharsa\frontend\frontend; py -m http.server 5500`
5. Open `http://localhost:5500/index.html`.
6. After creating a plot, start its simulator:
   `cd C:\path\to\Gharsa\sensor-nodes; mvn compile exec:java -Dexec.args="1 5 60"`

Verify `http://localhost:7070/api/v1/health` returns JSON with `status: ok` and `http://localhost:8000/health` reports both models as `loaded`. Without a broker password, TCP readings are still stored and analyzed locally; JMS publication is logged as disabled. With a broker, the same events are also published to `topic/sensor-events` and alerts to `topic/agri-alerts`.

## 5. Application usage

Register and log in. In **Mes parcelles**, create a plot with a name, crop, soil, and optional coordinates. Exactly four fixed sensors are created atomically: soil moisture, soil temperature, air humidity, and light intensity. Use **Capteurs** to inspect sensors and readings. Use **Dashboard** and **Alertes** to review the latest analysis and open/closed alerts. Use **Météo** for a seven-day Open-Meteo forecast for a geolocated plot.

For **Diagnostic IA**, choose a plot whose crop contains `oliv`/`olivier`, choose Leaf or Branch, upload a JPEG/PNG/WebP image up to 10 MB, and start the diagnosis. Java verifies ownership and crop type, then calls only the selected FastAPI specialist. The returned class and actual softmax confidence are shown. Leaf classes are `Fumagina`, `Healthy_Leaf`, `Mite_Damage`, `Nutritional_Deficiency`, `Peacock_Spot`, and `Virosis`. Branch classes are `Black_Scale`, `Fumagina`, `Healthy_Branch`, and `Knot_Disease`.

The simulator sends one JSON object per line over TCP. Its values follow controlled day/night and drying cycles rather than being identical random values. Use `Ctrl+C` in its window to stop it.

## 6. Shutdown

Press `Ctrl+C` in the simulator, backend, FastAPI, and Artemis windows. Alternatively run `.\stop-gharsa.ps1` from the project root to stop project-owned Java/Python processes; stop Artemis separately. Copy `backend\data\gharsa.db` and `uploads\` before upgrading if the local data must be preserved.

## 7. Troubleshooting

- **Port 7070 or 9090 is busy:** stop the previous Java process or identify it with `Get-NetTCPConnection -LocalPort 7070,9090`.
- **AI health is degraded:** activate `ai-service\.venv`, run `pip install -r ai-service\requirements.txt`, and verify both `.pth` files are present. CPU inference can be slow.
- **AI returns 422:** the selected plot is not an olive plot; update its crop type.
- **AI returns 415/413:** use JPEG, PNG, or WebP and keep the file below 10 MB.
- **No readings:** start the backend first, create the plot, then pass its numeric ID to the simulator. Check that TCP `9090` is listening.
- **No JMS alerts:** set `GHARSA_BROKER_USER` and `GHARSA_BROKER_PASSWORD`, start Artemis, and verify port `61616`. Core local analysis remains available without JMS.
- **Database errors:** stop the backend, confirm `backend\data` is writable, and retry. Never delete `gharsa.db` unless a clean local database is intended.
- **Frontend cannot connect:** use the documented static server URL and confirm the Java health endpoint. Do not open pages with a `file://` URL when browser restrictions prevent requests.
