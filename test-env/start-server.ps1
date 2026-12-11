# Runs the plain Fabric test server (port 25597) and forwards every line appended to server\cmd.txt to its console.
# Output goes to server\console.log. Launch detached:
#   Start-Process powershell -WindowStyle Hidden -ArgumentList '-NoProfile','-ExecutionPolicy','Bypass','-File','<this file>'
# Stop it with: test-env\send.ps1 stop
$server = Join-Path $PSScriptRoot 'server'
$jdk = (Get-Content (Join-Path $PSScriptRoot 'jdk-path.txt') -Raw).Trim()
$psi = New-Object Diagnostics.ProcessStartInfo
$psi.FileName = 'cmd.exe'
$psi.Arguments = "/c `"`"$jdk\bin\java.exe`" -Xmx2G -jar fabric-server-launch.jar nogui > console.log 2>&1`""
$psi.WorkingDirectory = $server
$psi.RedirectStandardInput = $true
$psi.UseShellExecute = $false
$p = [Diagnostics.Process]::Start($psi)
Set-Content (Join-Path $server 'server.pid') $p.Id
$cmd = Join-Path $server 'cmd.txt'
Remove-Item $cmd -ErrorAction SilentlyContinue
while (-not $p.HasExited) {
    if (Test-Path $cmd) {
        $lines = Get-Content $cmd
        Remove-Item $cmd
        foreach ($l in $lines) { $p.StandardInput.WriteLine($l); $p.StandardInput.Flush(); Start-Sleep -Milliseconds 100 }
    }
    Start-Sleep -Milliseconds 200
}
