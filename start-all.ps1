$ErrorActionPreference = "Stop"

$jdkPath = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"
if (Test-Path $jdkPath) {
    $env:JAVA_HOME = $jdkPath
} elseif (-not $env:JAVA_HOME) {
    throw "JAVA_HOME is not set and JDK 21 was not found at $jdkPath"
}

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$mvn = Join-Path $root "mvnw.cmd"
if (-not (Test-Path $mvn)) {
    $mvn = "C:\Users\Abbassi_Mohammed\tools\apache-maven-3.9.11\bin\mvn.cmd"
}

function Start-ServiceWindow($title, $relFolder) {
    $work = Join-Path $root $relFolder
    $cmd = "`$Host.UI.RawUI.WindowTitle='$title'; Set-Location '$work'; `$env:JAVA_HOME='$($env:JAVA_HOME)'; & '$mvn' spring-boot:run"
    Start-Process powershell.exe -ArgumentList @("-NoExit", "-Command", $cmd)
}

Write-Host "Starting Eureka Discovery Server (5000)..."
Start-ServiceWindow "0. Eureka Server - 5000" "Backend\discovery-server"
Start-Sleep -Seconds 10

$services = @(
    @{ Title = "1. Startup Builder - 8081";   Path = "Backend\startup-service" },
    @{ Title = "2. Identity & Access - 8082"; Path = "Backend\identity-service" },
    @{ Title = "3. Store Manager - 8083";     Path = "Backend\store-service" },
    @{ Title = "4. Order & Inventory - 8084"; Path = "Backend\order-inventory-service" },
    @{ Title = "5. Brand Studio - 8086";      Path = "Backend\brand-service" },
    @{ Title = "6. AI Assistant - 8087";      Path = "Backend\ai-assistant-service" },
    @{ Title = "7. Marketing Studio - 8088";  Path = "Backend\marketing-service" },
    @{ Title = "8. Analytics Service - 8089"; Path = "Backend\analytics-service" }
)

foreach ($svc in $services) {
    Write-Host "Starting $($svc.Title)..."
    Start-ServiceWindow $svc.Title $svc.Path
    Start-Sleep -Seconds 3
}

Write-Host "Starting API Gateway (8085)..."
Start-ServiceWindow "API Gateway - 8085" "Backend\api-gateway"

Write-Host ""
Write-Host "All 10 services launched in separate PowerShell windows."
Write-Host "Eureka Dashboard : http://localhost:5000"
Write-Host "API Gateway      : http://localhost:8085"
Write-Host "Unified Swagger  : http://localhost:8085/swagger-ui.html"
