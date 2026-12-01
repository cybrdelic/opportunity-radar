$ErrorActionPreference = "Stop"
$dir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $dir
Write-Host "Starting Opportunity Radar Web Terminal on http://localhost:4321 ..." -ForegroundColor Green
Start-Process "http://localhost:4321"
node server.mjs
