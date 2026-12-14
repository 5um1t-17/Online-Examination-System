$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $projectRoot ".env"
if (-not (Test-Path -LiteralPath $envFile)) {
    throw "Missing .env. Copy .env.example to .env and fill in your local settings."
}

Get-Content -LiteralPath $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#")) {
        $parts = $line -split "=", 2
        if ($parts.Count -eq 2) {
            $name = $parts[0].Trim()
            $value = $parts[1].Trim()
            if (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'"))) {
                $value = $value.Substring(1, $value.Length - 2)
            }
            [Environment]::SetEnvironmentVariable($name, $value, "Process")
        }
    }
}

if (-not $env:TOMCAT_HOME -or -not (Test-Path -LiteralPath (Join-Path $env:TOMCAT_HOME "bin/catalina.bat"))) {
    throw "Set TOMCAT_HOME in .env to your Tomcat folder."
}
if (-not $env:EXAM_ADMIN_PASSWORD -or $env:EXAM_ADMIN_PASSWORD -eq "change-this-to-a-strong-password") {
    throw "Set EXAM_ADMIN_PASSWORD in .env before starting the app."
}
if ($env:MAVEN_HOME -and (Test-Path -LiteralPath (Join-Path $env:MAVEN_HOME "bin/mvn.cmd"))) {
    $env:Path = (Join-Path $env:MAVEN_HOME "bin") + ";" + $env:Path
}

Set-Location $projectRoot
mvn clean package
if ($LASTEXITCODE -ne 0) { throw "Maven build failed with exit code $LASTEXITCODE." }

$war = Join-Path $projectRoot "target/online-exam-system.war"
$webapps = Join-Path $env:TOMCAT_HOME "webapps"
Copy-Item -LiteralPath $war -Destination $webapps -Force
Write-Host "Starting ExamDesk at http://localhost:8080/online-exam-system/"
& (Join-Path $env:TOMCAT_HOME "bin/catalina.bat") run
