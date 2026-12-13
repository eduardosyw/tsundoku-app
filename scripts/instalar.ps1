# Compila o projeto, guarda uma cópia pronta para uso e cria o atalho "Tsundoku" na área de trabalho.
# Rode de novo sempre que o código ou o application-local.properties mudar.
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot
$installDir = Join-Path $env:LOCALAPPDATA 'Tsundoku'

Push-Location $project
try { & .\mvnw.cmd -q package -DskipTests } finally { Pop-Location }
if ($LASTEXITCODE -ne 0) { throw 'A compilação falhou. O atalho continua com a versão anterior.' }

# A cópia fica fora da pasta target porque o Windows trava o arquivo em uso, e isso impediria novas compilações
& "$PSScriptRoot\parar.ps1"
New-Item -ItemType Directory -Force $installDir | Out-Null
Copy-Item "$project\target\tsundoku-*.jar" "$installDir\tsundoku.jar" -Force

$shortcutPath = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Tsundoku.lnk'
$shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcutPath)
$shortcut.TargetPath = "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe"
$shortcut.Arguments = "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$PSScriptRoot\abrir.ps1`""
$shortcut.WorkingDirectory = $installDir
$shortcut.IconLocation = "$PSScriptRoot\tsundoku.ico"
$shortcut.Description = 'Abre a estante no navegador'
$shortcut.WindowStyle = 7  # minimizada, para a janela do PowerShell não aparecer
$shortcut.Save()

Write-Host "Pronto. Use o atalho: $shortcutPath"
