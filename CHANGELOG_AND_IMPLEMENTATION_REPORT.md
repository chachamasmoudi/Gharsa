# Gharsa — changelog and implementation report

## 1. Initial assessment

The supplied project already contained a coherent Java/Javalin backend, SQLite schema, bcrypt/JWT authentication, plot CRUD, fixed four-sensor creation, TCP receiver, JMS/JNDI integration, configurable threshold analysis, a Java sensor simulator, and a multi-page HTML/CSS/JavaScript frontend. The main gaps were the absent AI service, a placeholder AI page, a hardcoded developer IP in frontend clients, browser-direct weather calls, a missing simulator dependency manifest, and analysis that depended exclusively on an available JMS password.

The technical report explicitly described several target components as proposed rather than complete. The supplied checkpoints confirmed a ConvNeXtV2 Tiny architecture at 384px, with exact class lists embedded in the checkpoint metadata. No training code was included, so no class labels or architecture were invented.

## 2. Features preserved

Authentication and ownership checks, SQLite persistence, fixed sensor creation, prepared JDBC statements, TCP newline-delimited JSON, JMS topic names, JNDI lookup, configurable sensor thresholds, alert de-duplication/state transitions, existing frontend navigation, palette, brand, and page structure were preserved. The project was continued rather than replaced.

## 3. Completed functionality

- Added `ai-service/app.py`, loading only the selected `leaf` or `branch` checkpoint with `timm` ConvNeXtV2 Tiny, ImageNet preprocessing, exact checkpoint classes, and real softmax confidence.
- Added `ai-service/requirements.txt` with pinned FastAPI, PyTorch, torchvision, timm, Pillow, and multipart dependencies.
- Added authenticated Java `AiController`: ownership validation, olive-crop restriction, MIME/size checks, multipart forwarding, timeout, useful error responses, and correct one-specialist routing.
- Replaced the placeholder diagnostic page with specialist selection, olive-plot selection, upload validation, preview, inference state, predicted class, and confidence visualization.
- Replaced the hardcoded `100.78.145.28` frontend address with `localhost` plus an override variable.
- Added a Java `/api/v1/weather` proxy and routed both weather page and dashboard requests through it.
- Preserved JMS publication while also invoking the analysis engine locally after validated TCP ingestion, so the complete sensor-to-analysis workflow remains functional without silently depending on a broker password.
- Added Windows `start-ai.ps1` and `stop-gharsa.ps1` helpers.
- Added the requested installation/user guide and this report.

## 4. Files added

`ai-service/app.py`, `ai-service/requirements.txt`, `backend/src/main/java/gharsa/controller/AiController.java`, `backend/src/main/java/gharsa/controller/WeatherController.java`, `frontend/frontend/js/ai-diagnosis.js`, `start-ai.ps1`, `stop-gharsa.ps1`, `INSTALLATION_AND_USER_GUIDE.md`, and `CHANGELOG_AND_IMPLEMENTATION_REPORT.md`.

## 5. Files modified

`backend/src/main/java/gharsa/App.java` registers the new controllers and local analysis callback. `backend/src/main/java/gharsa/service/ReadingService.java` accepts the local analysis callback after persistence and JMS publication. `frontend/frontend/ai-diagnosis.html` is now functional. `frontend/frontend/js/api.js` is local/multipart-aware; `login.js` no longer uses the developer IP; `weather.js` and `dashboard.js` use the backend weather proxy. `module-pages.css` adds only the form/result styling needed by the new page. `sensor-nodes/pom.xml` now carries a reproducible JSON dependency manifest for simulator-side extension.

## 6. AI model integration details

The leaf checkpoint is mapped to `Fumagina`, `Healthy_Leaf`, `Mite_Damage`, `Nutritional_Deficiency`, `Peacock_Spot`, and `Virosis`. The branch checkpoint is mapped to `Black_Scale`, `Fumagina`, `Healthy_Branch`, and `Knot_Disease`. The service reads and validates `model_name`, `img_size`, and `class_names` from the checkpoint before loading `model_state_dict`. It never runs the other specialist and never manufactures a confidence score. The frontend only exposes diagnosis for an olive plot.

## 7. Sensor and messaging integration

The pre-existing TCP chain validates plot, type, unit, numeric range, timestamp, and active sensor before saving a reading. The simulator generates all four fixed sensor types with controlled environmental/day-night behavior and reconnects after a failure. The backend still publishes `ReadingEvent` through JMS when configured; the analysis subscriber and alert subscriber remain intact. In addition, local analysis runs immediately after persistence, which prevents a missing broker password from turning a valid sensor workflow into a visual-only feature.

## 8. Testing performed

- Python syntax: passed with `python3 -m py_compile ai-service/app.py`.
- JavaScript syntax: passed with `node --check` for every frontend JavaScript file, including the new diagnostic and modified weather/dashboard clients.
- Hardcoded developer IP scan: no remaining match in frontend/backend/sensor-nodes.
- Checkpoint metadata inspection: passed; exact model architecture and class lists were recovered from both `.pth` archives.
- Maven build/test: attempted for backend and sensor-nodes but blocked because Maven is not installed in the execution environment (`mvn: command not found`). Java compiler is also absent, so Java compilation and runtime integration could not honestly be claimed.
- PyTorch/FastAPI model inference: not executed in this environment because `torch` is not installed. The delivered service performs the real load/inference path once the documented requirements are installed.

## 9. Remaining limitations

The Java build and full end-to-end runtime require Windows-side JDK/Maven and, for the full distributed demonstration, an Artemis broker. AI inference is intentionally not mocked; it is therefore unavailable until the Python dependencies are installed. Successful AI uploads and results are persisted in `uploaded_images` and `disease_analyses`; the saved result remains tied to the authenticated plot and user. Weather still depends on Open-Meteo network availability. These limitations are documented rather than presented as successful tests.
