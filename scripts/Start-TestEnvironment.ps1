param([switch]$DatabaseOnly)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$settingsDirectory = Join-Path $HOME '.ambulance-management'
$settingsFile = Join-Path $settingsDirectory 'test-local.properties'
$composeFile = Join-Path $repo 'compose.test.yaml'
$backend = Join-Path $repo 'backend_ambulance/AmbulanceManagement'

function New-TestSecret([int]$Size) {
    $bytes = New-Object byte[] $Size
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) }
    finally { $random.Dispose() }
    return [Convert]::ToBase64String($bytes)
}

if (-not (Test-Path -LiteralPath $settingsFile)) {
    New-Item -ItemType Directory -Path $settingsDirectory -Force | Out-Null
    @(
        ('TEST_DB_PASSWORD=' + (New-TestSecret 32))
        ('TEST_JWT_SECRET=' + (New-TestSecret 64))
    ) | Set-Content -LiteralPath $settingsFile -Encoding Ascii
}

# Use the same credentials for Compose and Spring, even if a shell variable shadows the file.
$savedPassword = $env:TEST_DB_PASSWORD
$savedJwt = $env:TEST_JWT_SECRET
try {
    Remove-Item Env:TEST_DB_PASSWORD,Env:TEST_JWT_SECRET -ErrorAction SilentlyContinue
    docker compose --env-file $settingsFile --file $composeFile up -d --wait
    if ($LASTEXITCODE -ne 0) { throw 'Test PostgreSQL did not start.' }

    if (-not $DatabaseOnly) {
        Push-Location $backend
        try {
            & .\gradlew.bat bootRun '--args=--spring.profiles.active=test,test-data'
            if ($LASTEXITCODE -ne 0) { throw 'Test Spring application did not start or exited with an error.' }
        } finally { Pop-Location }
    }
} finally {
    $env:TEST_DB_PASSWORD = $savedPassword
    $env:TEST_JWT_SECRET = $savedJwt
}
