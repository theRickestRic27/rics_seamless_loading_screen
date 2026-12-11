# Sends commands to the test client's agent and prints the new agent log lines.
# Usage: test-env\agent.ps1 [-Wait 3] 'sp sp-test' 'wait 100' 'state'
param([int]$Wait = 3, [Parameter(ValueFromRemainingArguments)][string[]]$Commands)
$dir = Join-Path $PSScriptRoot 'client\agent'
$log = Join-Path $dir 'agent.log'
$before = if (Test-Path $log) { @(Get-Content $log -ErrorAction SilentlyContinue).Count } else { 0 }
Add-Content (Join-Path $dir 'cmd.txt') $Commands
Start-Sleep $Wait
@(Get-Content $log -ErrorAction SilentlyContinue) | Select-Object -Skip $before
