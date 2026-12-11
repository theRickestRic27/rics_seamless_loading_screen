# Starts the hidden test client (Fabric API, Mod Menu, rics_seamless_loading_screen, test agent). It stays on the title screen;
# drive it with test-env\agent.ps1 ('sp sp-test', 'mp 0', ...). Libraries and assets are shared with the rics_litematica_cannon test client.
# Launch detached:
#   Start-Process powershell -WindowStyle Hidden -ArgumentList '-NoProfile','-ExecutionPolicy','Bypass','-File','<this file>'
param([string]$User = 'Tester', [switch]$Show)
$here = $PSScriptRoot
$client = "$here\client"
$shared = Join-Path (Split-Path $here -Parent | Split-Path -Parent) 'rics_litematica_cannon\test-env\client'
$jdk = (Get-Content "$here\jdk-path.txt" -Raw).Trim()
$index = (Get-Content "$client\asset-index.txt" -Raw).Trim()
$main = (Get-Content "$client\main-class.txt" -Raw).Trim()
Remove-Item "$client\agent\agent.log", "$client\agent\cmd.txt" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$client\natives\java", "$client\natives\jna", "$client\natives\lwjgl", "$client\natives\netty" | Out-Null
$uuid = [guid]::new((([Security.Cryptography.MD5]::Create().ComputeHash([Text.Encoding]::UTF8.GetBytes("OfflinePlayer:$User"))))).ToString()
$jvmArgs = @(
    '-Xmx3G', '-XX:StackShadowPages=32', '--enable-native-access=ALL-UNNAMED', '--add-exports', 'java.base/jdk.internal.misc=ALL-UNNAMED',
    "-Djava.library.path=$client\natives\java", "-Djna.tmpdir=$client\natives\jna", "-Dorg.lwjgl.system.SharedLibraryExtractPath=$client\natives\lwjgl",
    "-Dio.netty.native.workdir=$client\natives\netty",
    '-cp', "$shared\libs\*", $main,
    '--username', $User, '--version', '26.3', '--gameDir', $client, '--assetsDir', "$shared\assets", '--assetIndex', $index,
    '--uuid', $uuid, '--accessToken', '0', '--clientId', '0', '--xuid', '0', '--versionType', 'release',
    '--width', '1280', '--height', '720'
)
Add-Type -Namespace Win -Name User32 -MemberDefinition '[DllImport("user32.dll")] public static extern bool ShowWindow(System.IntPtr h, int cmd);'
$p = Start-Process "$jdk\bin\java.exe" -ArgumentList $jvmArgs -PassThru -WindowStyle Hidden -RedirectStandardOutput "$client\client.log" -RedirectStandardError "$client\client.err.log"
Set-Content "$client\client.pid" $p.Id
$hidden = $false
while (-not $p.HasExited) {
    if (-not $hidden -and -not $Show) {
        $p.Refresh()
        if ($p.MainWindowHandle -ne [IntPtr]::Zero) { [Win.User32]::ShowWindow($p.MainWindowHandle, 0) | Out-Null; $hidden = $true }
    }
    Start-Sleep -Milliseconds 200
}
