param([ValidateSet('setup','up','down','test','logs')][string]$Action='up')
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$environmentFile=Join-Path $PSScriptRoot '.env.seven'
if(-not(Test-Path -LiteralPath $environmentFile)){
    $content=[IO.File]::ReadAllText((Join-Path $PSScriptRoot '.env.example'))
    $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        foreach($key in @('IDENTITY_DB_PASSWORD','CATALOG_DB_PASSWORD','CART_DB_PASSWORD','ORDER_DB_PASSWORD','INVENTORY_DB_PASSWORD','PROMOTION_DB_PASSWORD','REVIEW_DB_PASSWORD','JWT_SECRET','INTERNAL_SECRET','ADMIN_PASSWORD')){
            $bytes=New-Object byte[] 32
            $rng.GetBytes($bytes)
            $value=([BitConverter]::ToString($bytes)).Replace('-','').ToLowerInvariant()
            $content=[regex]::Replace($content,"(?m)^$key=.*$","$key=$value")
        }
    } finally {$rng.Dispose()}
    [IO.File]::WriteAllText($environmentFile,$content)
    Write-Output 'Created .env.seven with local passwords. Read ADMIN_EMAIL and ADMIN_PASSWORD there to sign in.'
}
switch($Action){
 'setup' {Write-Output '.env.seven is ready.'}
 'up' {docker compose --env-file .env.seven --profile web up -d --build; exit $LASTEXITCODE}
 'down' {docker compose --env-file .env.seven --profile web down; exit $LASTEXITCODE}
 'logs' {docker compose --env-file .env.seven --profile web logs --tail 100; exit $LASTEXITCODE}
 'test' {python -B backend/scripts/seven_smoke.py --env .env.seven; exit $LASTEXITCODE}
}
