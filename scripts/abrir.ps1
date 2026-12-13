# Abre a estante no navegador e, se o site ainda não estiver no ar, inicia antes. É o que o atalho executa.
$url = 'http://localhost:8080'
$installDir = Join-Path $env:LOCALAPPDATA 'Tsundoku'
$log = Join-Path $installDir 'tsundoku.log'

function Test-Site {
    try { (Invoke-WebRequest "$url/login" -UseBasicParsing -TimeoutSec 3).Content -match 'Tsundoku' }
    catch { $false }
}

if (-not (Test-Site)) {
    $java = if ($env:JAVA_HOME) { "$env:JAVA_HOME\bin\javaw.exe" } else { 'javaw.exe' }
    $arguments = "-jar `"$installDir\tsundoku.jar`" --logging.file.name=`"$log`""
    $site = Start-Process $java $arguments -WorkingDirectory $installDir -PassThru

    $limit = (Get-Date).AddSeconds(60)
    while (-not (Test-Site)) {
        if ($site.HasExited -or (Get-Date) -gt $limit) {
            Add-Type -AssemblyName System.Windows.Forms
            $message = "O Tsundoku não iniciou. Confira se o PostgreSQL está rodando e veja o motivo em:`n$log"
            [System.Windows.Forms.MessageBox]::Show($message, 'Tsundoku') | Out-Null
            exit 1
        }
        Start-Sleep -Milliseconds 300
    }
}

Start-Process $url
