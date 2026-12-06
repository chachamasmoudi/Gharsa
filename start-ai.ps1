$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Test-Path 'ai-service\.venv\Scripts\python.exe')) {
  py -3 -m venv ai-service\.venv
  & ai-service\.venv\Scripts\python.exe -m pip install --upgrade pip
  & ai-service\.venv\Scripts\python.exe -m pip install -r ai-service\requirements.txt
}
Write-Host 'Starting Gharsa AI on http://localhost:8000 ...'
& ai-service\.venv\Scripts\python.exe -m uvicorn app:app --app-dir ai-service --host 127.0.0.1 --port 8000
