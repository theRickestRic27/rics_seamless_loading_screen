# Sends console commands to the running test server and prints the new console lines.
# Usage: test-env\send.ps1 'tick query' | test-env\send.ps1 stop
param([int]$Wait = 2, [Parameter(ValueFromRemainingArguments)][string[]]$Commands)
$server = Join-Path $PSScriptRoot 'server'
$log = Join-Path $server 'console.log'
$before = if (Test-Path $log) { @(Get-Content $log -ErrorAction SilentlyContinue).Count } else { 0 }
Add-Content (Join-Path $server 'cmd.txt') $Commands
Start-Sleep $Wait
@(Get-Content $log -ErrorAction SilentlyContinue) | Select-Object -Skip $before
