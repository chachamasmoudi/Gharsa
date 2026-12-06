$names = @('java','python','python3')
foreach ($name in $names) {
  Get-CimInstance Win32_Process -Filter "Name='$name.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'gharsa|SensorSimulator|uvicorn|javalin|exec-maven' } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
}
Write-Host 'Gharsa project processes stopped. The Artemis broker is not stopped by this script.'
