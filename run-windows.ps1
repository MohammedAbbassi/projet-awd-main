# Lance Startup Builder en natif sous Windows (sans Docker ni WSL).
$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

if (-not (Test-Path (Join-Path $root "mvnw.cmd"))) {
    throw "mvnw.cmd est introuvable dans $root"
}

$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) { throw "Java est introuvable dans PATH. Java 21 est requis." }

$rabbit = Get-Service -Name "RabbitMQ" -ErrorAction SilentlyContinue
if (-not $rabbit -or $rabbit.Status -ne "Running") {
    throw "Le service Windows RabbitMQ doit être démarré avant les microservices."
}

Write-Host "1/3 - Démarrage Eureka Server (port 8761)..."
Start-Process -FilePath "cmd.exe" -WorkingDirectory $root -ArgumentList "/k", "mvnw.cmd -f eureka-server\pom.xml spring-boot:run"
Start-Sleep -Seconds 15

Write-Host "2/3 - Démarrage Startup Builder Service (port 8085)..."
Start-Process -FilePath "cmd.exe" -WorkingDirectory $root -ArgumentList "/k", "mvnw.cmd spring-boot:run"
Start-Sleep -Seconds 15

Write-Host "3/3 - Démarrage API Gateway (port 8080)..."
Start-Process -FilePath "cmd.exe" -WorkingDirectory $root -ArgumentList "/k", "mvnw.cmd -f api-gateway\pom.xml spring-boot:run"

Write-Host ""
Write-Host "Applications lancees dans des fenetres CMD separees."
Write-Host "Eureka:       http://localhost:8761"
Write-Host "Service:      http://localhost:8085"
Write-Host "Gateway:      http://localhost:8080"
Write-Host "Swagger:      http://localhost:8085/swagger-ui.html"
Write-Host ""
Write-Host "Docker et WSL ne sont pas utilises par ce script."
