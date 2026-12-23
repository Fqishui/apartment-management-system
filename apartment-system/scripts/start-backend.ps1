# Start backend. Secrets stay in secrets/backend.env, never on the command line.
# Usage: .\scripts\start-backend.ps1           # start
#        .\scripts\start-backend.ps1 -Restart  # stop the process on 8080 first

param(
  [switch]$Restart,
  # -Foreground: block in the current console (use when launched as a background task)
  [switch]$Foreground
)

$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root 'secrets\backend.env'

if (Test-Path $envFile) {
  $count = 0
  Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if (-not $line -or $line.StartsWith('#')) { return }
    $idx = $line.IndexOf('=')
    if ($idx -lt 1) { return }
    $key = $line.Substring(0, $idx).Trim()
    $value = $line.Substring($idx + 1).Trim().Trim('"')
    if (-not $value) { return }
    [Environment]::SetEnvironmentVariable($key, $value, 'Process')
    $count += 1
  }
  Write-Host "Loaded $count keys from secrets/backend.env"
} else {
  Write-Host "secrets/backend.env not found, using default config (alipay = MOCK)"
}

if ($Restart) {
  $conn = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
  if ($conn) {
    $conn | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object {
      Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue
    }
    Start-Sleep -Seconds 2
    Write-Host "Stopped previous process on port 8080"
  }
}

$jar = Join-Path $root 'backend\target\apartment-backend-1.0.0.jar'
if (-not (Test-Path $jar)) {
  Write-Host "Jar not found: $jar. Run 'mvn -DskipTests package' in backend first."
  exit 1
}

# java.cmd wrappers cannot be launched hidden, prefer a real java.exe
$javaExe = 'C:\ServBay\bin\packages\openjdk\current\bin\java.exe'
if (-not (Test-Path $javaExe)) {
  $javaExe = (Get-Command java -ErrorAction SilentlyContinue).Source
}
if (-not $javaExe) {
  Write-Host 'java not found in PATH'
  exit 1
}

$logDir = Join-Path $root 'logs'
if (-not (Test-Path $logDir)) {
  New-Item -ItemType Directory -Path $logDir | Out-Null
}

$argsList = @('-Dfile.encoding=UTF-8', '-jar', $jar)
$propsFile = Join-Path $root 'secrets\application-secrets.properties'
if (Test-Path $propsFile) {
  $propsUrl = ($propsFile -replace '\\', '/')
  $argsList += "--spring.config.additional-location=file:$propsUrl"
  Write-Host 'Using extra config: secrets/application-secrets.properties'
}

if ($Foreground) {
  Write-Host 'Backend running in foreground: http://localhost:8080'
  & $javaExe @argsList
  exit $LASTEXITCODE
}

Start-Process -FilePath $javaExe -ArgumentList $argsList `
  -WorkingDirectory (Join-Path $root 'backend') -WindowStyle Hidden `
  -RedirectStandardOutput (Join-Path $logDir 'backend.out.log') `
  -RedirectStandardError (Join-Path $logDir 'backend.err.log')
Write-Host 'Backend starting: http://localhost:8080 (log: logs/backend.out.log)'
