# Encerra o site iniciado pelo atalho. Não mexe em outros programas Java.
$jar = Join-Path $env:LOCALAPPDATA 'Tsundoku\tsundoku.jar'

Get-CimInstance Win32_Process -Filter "Name = 'javaw.exe'" |
    Where-Object { $_.CommandLine -and $_.CommandLine.Contains($jar) } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force
        Wait-Process -Id $_.ProcessId -ErrorAction SilentlyContinue
    }
