param(
    [switch]$Rebuild
)

$ErrorActionPreference = "Stop"
$RootDir = $PSScriptRoot

$JavaHome = if (Test-Path "C:\Program Files\Java\jdk-17\bin\java.exe") {
    "C:\Program Files\Java\jdk-17"
} elseif ($env:JAVA_HOME -and (Test-Path "$($env:JAVA_HOME)\bin\java.exe")) {
    $env:JAVA_HOME
} else {
    throw "JDK 17 introuvable. Installez Java 17 ou definissez JAVA_HOME."
}

$JavaExe = Join-Path $JavaHome "bin\java.exe"
$MvnCmd = (Get-Command mvn -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty Source)
if (-not $MvnCmd) {
    $WrapperMvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-*\*\*\bin\mvn.cmd" -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName
    if ($WrapperMvn) {
        $MvnCmd = $WrapperMvn
    }
}

$Modules = @(
    @{ Name = "eureka-server";     Title = "Eureka Server (8761)";     Port = 8761; Url = "http://localhost:8761/actuator/health" },
    @{ Name = "marketing-service"; Title = "Marketing Service (8088)"; Port = 8088; Url = "http://localhost:8088/actuator/health" },
    @{ Name = "api-gateway";       Title = "API Gateway (8080)";       Port = 8080; Url = "http://localhost:8080/actuator/health" }
)

foreach ($mod in $Modules) {
    $modDir = Join-Path $RootDir $mod.Name
    $jar = Get-ChildItem (Join-Path $modDir "target\*.jar") -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike "*.original" } |
        Select-Object -First 1
    if ($Rebuild -or -not $jar) {
        if (-not $MvnCmd) {
            throw "Maven est introuvable pour compiler $($mod.Name)."
        }
        Write-Host "[BUILD] Compilation de $($mod.Name)..." -ForegroundColor Cyan
        $env:JAVA_HOME = $JavaHome
        & $MvnCmd -f (Join-Path $modDir "pom.xml") -DskipTests package
        if ($LASTEXITCODE -ne 0) {
            throw "Echec du build Maven pour $($mod.Name)"
        }
    }
}

foreach ($mod in $Modules) {
    $modDir = Join-Path $RootDir $mod.Name
    $jar = Get-ChildItem (Join-Path $modDir "target\*.jar") -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike "*.original" } |
        Select-Object -First 1
    if (-not $jar) {
        throw "JAR introuvable pour $($mod.Name) dans $modDir\target"
    }

    Write-Host "[START] Lancement de $($mod.Title)..." -ForegroundColor Green
    $cmdArgs = "/k title $($mod.Title) && `"$JavaExe`" -jar `"$($jar.FullName)`""
    Start-Process -FilePath "cmd.exe" -ArgumentList $cmdArgs -WorkingDirectory $modDir | Out-Null

    $deadline = (Get-Date).AddSeconds(60)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        try {
            $resp = Invoke-RestMethod -Uri $mod.Url -TimeoutSec 2
            if ($resp.status -eq "UP") {
                $ready = $true
                break
            }
        } catch {
            Start-Sleep -Seconds 2
        }
    }
    if ($ready) {
        Write-Host "[READY] $($mod.Title) est UP ($($mod.Url))" -ForegroundColor Green
    } else {
        Write-Host "[WARN] $($mod.Title) met plus de temps a demarrer, verifiez sa fenetre." -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host " Eureka Dashboard   : http://localhost:8761"
Write-Host " Swagger API Gateway: http://localhost:8080/swagger-ui.html"
Write-Host " Swagger Direct     : http://localhost:8088/swagger-ui.html"
Write-Host " API via Gateway    : http://localhost:8080/MARKETING/campaigns"
Write-Host " Console H2         : http://localhost:8088/h2-console (jdbc:h2:file:./data/marketingdb)"
Write-Host "========================================================================" -ForegroundColor Cyan
