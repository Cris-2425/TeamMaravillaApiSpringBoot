# Runs against a new, isolated MySQL volume. Never uses compose.yaml or the local DB.
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
Push-Location (Split-Path $PSScriptRoot -Parent)
$project = 'tm-tests-' + [guid]::NewGuid().ToString('N').Substring(0, 12)
$names = @('TEST_DB_PASSWORD', 'TEST_ROOT_PASSWORD', 'TEST_JWT_SECRET')
$previous = @{}
function New-RandomSecret {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [Convert]::ToBase64String($bytes)
}
try {
    foreach ($name in $names) {
        $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        [Environment]::SetEnvironmentVariable($name, (New-RandomSecret), 'Process')
    }
    docker compose -p $project -f compose.test.yaml config --quiet
    if ($LASTEXITCODE -ne 0) { throw 'Invalid test Compose configuration' }
    docker compose -p $project -f compose.test.yaml up --build --abort-on-container-exit --exit-code-from tests
    if ($LASTEXITCODE -ne 0) { throw 'Container tests failed. Inspect the output above.' }
}
finally {
    # Only the randomly named project and its disposable test volume are removed.
    docker compose -p $project -f compose.test.yaml down --volumes --remove-orphans
    foreach ($name in $names) {
        [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process')
    }
    Pop-Location
}
