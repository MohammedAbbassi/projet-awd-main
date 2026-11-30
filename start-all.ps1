$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

function Start-ServiceWindow($title, $folder, $command) {
    $work = Join-Path $root $folder
    $line = "Set-Location '$work'; `$env:JAVA_HOME='$env:JAVA_HOME'; $command"
    Start-Process powershell.exe -ArgumentList @("-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='$title'; $line")
}

# The Maven wrapper is stored at the project root, so subprojects use ..\mvnw.cmd.
Start-ServiceWindow "Eureka Server - 8761" "eureka-server" "..\mvnw.cmd spring-boot:run"
Start-Sleep -Seconds 10
Start-ServiceWindow "Startup Builder Service - 8085" "." ".\mvnw.cmd spring-boot:run"
Start-Sleep -Seconds 5
Start-ServiceWindow "AI Assistant Service - 8087" "ai-assistant-service" "..\mvnw.cmd spring-boot:run"
Start-Sleep -Seconds 5
Start-ServiceWindow "Startup API Gateway - 8080" "api-gateway" "..\mvnw.cmd spring-boot:run"

Write-Host ""
Write-Host "Started Eureka, Startup Builder, AI Assistant and API Gateway in separate windows."
Write-Host "Eureka:          http://localhost:8761"
Write-Host "Gateway:         http://localhost:8080"
Write-Host "Swagger UI:      http://localhost:8080/swagger-ui.html"
Write-Host "Startup Builder: http://localhost:8080/STARTUP-BUILDER/projects"
Write-Host "AI Assistant:    http://localhost:8080/AI-ASSISTANT/ai/conversations"
