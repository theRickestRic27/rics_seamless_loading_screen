# Prepares the test client (and a plain Fabric test server) for rics_seamless_loading_screen.
# Game libraries, assets, JDK and the dedicated-server runtime are shared read-only with the rics_litematica_cannon test env.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File test-env\setup.ps1
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
$root = Split-Path (Split-Path $here -Parent) -Parent
$cannon = Join-Path $root 'rics_litematica_cannon'
$shared = "$cannon\test-env\client"
$deps = "$cannon\rics_litematica_cannon\build\dependencies"
$jdk = "$cannon\rics_litematica_cannon\build\jdk\jdk-25.0.5.1+2"
$proj = Join-Path (Split-Path $here -Parent) 'rics_seamless_loading_screen'
$client = "$here\client"
$server = "$here\server"
Set-Content "$here\jdk-path.txt" $jdk

# Client: own game dir, shared libs/assets.
New-Item -ItemType Directory -Force "$client\mods", "$client\agent", "$client\saves" | Out-Null
Copy-Item "$shared\asset-index.txt", "$shared\main-class.txt" $client -Force
Remove-Item "$client\mods\*.jar" -ErrorAction SilentlyContinue
Copy-Item "$deps\fabric-api.jar" "$client\mods\fabric-api.jar" -Force
Copy-Item "$deps\modmenu.jar" "$client\mods\modmenu.jar" -Force
$common = Join-Path $root 'releases\rics-common-lib-0.1.0-fabric-26.3.jar'
if (-not (Test-Path $common)) { throw "Missing $common (Ric's Common Lib required)" }
Copy-Item $common "$client\mods\rics-common-lib.jar" -Force
$jar = Get-ChildItem "$proj\build\libs" -Filter 'rics-seamless-loading-screen-*-fabric-26.3.jar' | Where-Object Name -notmatch 'sources' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
Copy-Item $jar.FullName "$client\mods\rics-seamless-loading-screen.jar" -Force
if (-not (Test-Path "$client\saves\sp-test")) { Copy-Item "$shared\saves\sp-test" "$client\saves\sp-test" -Recurse }
Remove-Item "$client\saves\sp-test\session.lock" -ErrorAction SilentlyContinue
if (-not (Test-Path "$client\options.txt")) {
    @('onboardAccessibility:false', 'soundCategory_master:0.0', 'musicVolume:0.0', 'skipMultiplayerWarning:true', 'tutorialStep:none',
      'renderDistance:6', 'simulationDistance:6') | Set-Content "$client\options.txt"
}

# Test agent.
$agentOut = "$client\agent-build"
Remove-Item $agentOut -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory $agentOut | Out-Null
$src = Get-ChildItem "$here\agent\src" -Recurse -Filter *.java | ForEach-Object FullName
& "$jdk\bin\javac.exe" -proc:none --release 25 -cp "$deps\client.jar;$deps\libs\*" -d $agentOut $src
if ($LASTEXITCODE) { throw 'agent compile failed' }
& "$jdk\bin\jar.exe" --create --file "$client\mods\rics-seamless-testagent.jar" -C $agentOut . -C "$here\agent" fabric.mod.json
if ($LASTEXITCODE) { throw 'agent jar failed' }

# Server: Fabric launcher, libraries and server jar copied from the cannon test server; only Fabric API installed.
$cs = "$cannon\test-env\server"
New-Item -ItemType Directory -Force "$server\mods" | Out-Null
if (-not (Test-Path "$server\fabric-server-launch.jar")) {
    Copy-Item "$cs\fabric-server-launch.jar" $server
    if (Test-Path "$cs\fabric-server-launcher.properties") { Copy-Item "$cs\fabric-server-launcher.properties" $server }
    Copy-Item "$cs\libraries" "$server\libraries" -Recurse
    Copy-Item "$cs\versions" "$server\versions" -Recurse
}
Copy-Item "$deps\fabric-api.jar" "$server\mods\fabric-api.jar" -Force
Set-Content "$server\eula.txt" 'eula=true'
if (-not (Test-Path "$server\server.properties")) {
    @('online-mode=false', 'level-seed=1', 'generate-structures=false', 'spawn-protection=0', 'view-distance=6',
      'simulation-distance=6', 'pause-when-empty-seconds=-1', 'server-port=25597', 'motd=rics_seamless_loading_screen test',
      'level-type=minecraft\:flat') | Set-Content "$server\server.properties"
}
Write-Output "Client mods: $((Get-ChildItem "$client\mods").Name -join ', ')"
