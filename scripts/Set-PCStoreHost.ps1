# Maps only pcstore.vn to this Windows computer; leaves other names unchanged.
$ErrorActionPreference = 'Stop'
try {
    $principal = New-Object Security.Principal.WindowsPrincipal([Security.Principal.WindowsIdentity]::GetCurrent())
    if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
        throw 'Hay bam chuot phai Cai_Dat_PCStore.bat va chon Run as administrator.'
    }
    $hostsPath = Join-Path $env:SystemRoot 'System32\drivers\etc\hosts'
    $alreadyMapped = $false
    foreach ($line in (Get-Content -LiteralPath $hostsPath)) {
        $content = ($line -split '#', 2)[0].Trim()
        if (-not $content) { continue }
        $parts = $content -split '\s+'
        if ($parts.Count -gt 1 -and $parts[1..($parts.Count - 1)] -contains 'pcstore.vn') {
            if ($parts[0] -ne '127.0.0.1') {
                throw 'pcstore.vn da duoc gan IP khac trong hosts. Hay kiem tra dong nay truoc khi cai lai.'
            }
            $alreadyMapped = $true
        }
    }
    if (-not $alreadyMapped) {
        $backup = $hostsPath + '.pcstore-' + [Guid]::NewGuid().ToString('N') + '.bak'
        Copy-Item -LiteralPath $hostsPath -Destination $backup
        Add-Content -LiteralPath $hostsPath -Encoding ASCII -Value "`r`n127.0.0.1`tpcstore.vn # PCStore local website"
        Write-Host ('Da sao luu hosts: ' + $backup)
    }
    & ipconfig.exe /flushdns
    Write-Host 'Da thiet lap http://pcstore.vn:8080 . Chay web roi mo dia chi nay.'
    exit 0
} catch {
    Write-Host ('KHONG THE CAI DAT: ' + $_.Exception.Message) -ForegroundColor Red
    exit 1
}
