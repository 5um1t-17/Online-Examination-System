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
$env:CATALINA_HOME = $env:TOMCAT_HOME
$appPort = if ($env:APP_PORT) { $env:APP_PORT } else { "8080" }
if ($appPort -notmatch '^\d{1,5}$' -or [int]$appPort -lt 1 -or [int]$appPort -gt 65535) {
    throw "APP_PORT in .env must be a port number from 1 to 65535."
}
if (-not $env:EXAM_ADMIN_PASSWORD -or $env:EXAM_ADMIN_PASSWORD -eq "change-this-to-a-strong-password") {
    throw "Set EXAM_ADMIN_PASSWORD in .env before starting the app."
}
if ($env:MAVEN_HOME -and (Test-Path -LiteralPath (Join-Path $env:MAVEN_HOME "bin/mvn.cmd"))) {
    $env:Path = (Join-Path $env:MAVEN_HOME "bin") + ";" + $env:Path
}
if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME "bin/java.exe"))) {
    $env:Path = (Join-Path $env:JAVA_HOME "bin") + ";" + $env:Path
}

Set-Location $projectRoot
mvn clean package
if ($LASTEXITCODE -ne 0) { throw "Maven build failed with exit code $LASTEXITCODE." }

$war = Join-Path $projectRoot "target/online-exam-system.war"
$webapps = Join-Path $env:TOMCAT_HOME "webapps"
$deployedApp = Join-Path $webapps "online-exam-system"
$compiledApp = Join-Path (Join-Path $env:TOMCAT_HOME "work/Catalina/localhost") "online-exam-system"
if (Test-Path -LiteralPath $deployedApp) {
    $resolvedWebapps = [System.IO.Path]::GetFullPath($webapps).TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
    $resolvedDeployedApp = [System.IO.Path]::GetFullPath($deployedApp)
    if (-not $resolvedDeployedApp.StartsWith($resolvedWebapps, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to remove a deployment folder outside Tomcat's webapps directory."
    }
    Remove-Item -LiteralPath $resolvedDeployedApp -Recurse -Force
}
if (Test-Path -LiteralPath $compiledApp) {
    $resolvedWork = [System.IO.Path]::GetFullPath((Join-Path $env:TOMCAT_HOME "work/Catalina/localhost")).TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
    $resolvedCompiledApp = [System.IO.Path]::GetFullPath($compiledApp)
    if (-not $resolvedCompiledApp.StartsWith($resolvedWork, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to remove a JSP cache folder outside Tomcat's work directory."
    }
    Remove-Item -LiteralPath $resolvedCompiledApp -Recurse -Force
}
Copy-Item -LiteralPath $war -Destination $webapps -Force
$serverXml = Join-Path $env:TOMCAT_HOME "conf/server.xml"
$serverConfig = [System.IO.File]::ReadAllText($serverXml)
$connectorPattern = '(<Connector\s+port=")\d+(" protocol="HTTP/1\.1")'
if (-not [regex]::IsMatch($serverConfig, $connectorPattern)) { throw "Could not find Tomcat's HTTP connector in server.xml." }
$updatedConfig = [regex]::Replace($serverConfig, $connectorPattern, ('${1}' + $appPort + '${2}'), 1)
if ($updatedConfig -ne $serverConfig) { [System.IO.File]::WriteAllText($serverXml, $updatedConfig, [System.Text.UTF8Encoding]::new($false)) }
Write-Host "Starting ExamDesk at http://localhost:$appPort/online-exam-system/"
& (Join-Path $env:TOMCAT_HOME "bin/catalina.bat") run
