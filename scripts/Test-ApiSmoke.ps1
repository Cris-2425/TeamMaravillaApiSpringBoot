param(
    [Parameter(Mandatory = $true)][string]$BaseUrl,
    [Parameter(Mandatory = $true)][switch]$DisposableDeployment,
    [switch]$CheckPersistence
)
# Run ONLY against a disposable Compose deployment, never an existing production DB.
# A generated test user remains (there is intentionally no delete-user endpoint).
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
if (-not $DisposableDeployment) { throw 'Use an isolated disposable deployment.' }
$BaseUrl = $BaseUrl.TrimEnd('/')
function Send-Api([string]$Method, [string]$Path, $Body = $null, [string]$Token = '') {
    $arguments = @{ Method = $Method; Uri = "$BaseUrl$Path"; UseBasicParsing = $true }
    if ($Token) { $arguments.Headers = @{ Authorization = "Bearer $Token" } }
    if ($null -ne $Body) {
        $arguments.ContentType = 'application/json; charset=utf-8'
        $arguments.Body = [Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 10))
    }
    return Invoke-WebRequest @arguments
}
function Expect-Status([int]$Expected, [scriptblock]$Action) {
    try { $status = [int](& $Action).StatusCode }
    catch {
        if ($null -eq $_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
    }
    if ($status -ne $Expected) { throw "Expected HTTP $Expected, received $status" }
}
function Wait-Api {
    for ($i = 0; $i -lt 60; $i++) {
        try {
            Expect-Status 401 { Send-Api GET '/api/auth/me' }
            return
        } catch { Start-Sleep -Seconds 2 }
    }
    throw 'API did not start within 120 seconds'
}
Wait-Api
Expect-Status 401 { Send-Api GET '/api/auth/me' }
Expect-Status 401 { Send-Api GET '/api/auth/me' $null 'invalid' }
$name = 'smoke_' + [guid]::NewGuid().ToString('N').Substring(0, 18)
$password = 'Smoke-' + [guid]::NewGuid().ToString('N')
Expect-Status 201 { Send-Api POST '/api/auth/register' @{username=$name;email="$name@example.com";password=$password} }
$login = (Send-Api POST '/api/auth/login' @{username=$name;password=$password}).Content | ConvertFrom-Json
$token = $login.accessToken
$me = (Send-Api GET '/api/auth/me' $null $token).Content | ConvertFrom-Json
if ($me.id -ne $login.user.id) { throw 'Wrong user identity' }
$products = (Send-Api GET '/api/products' $null $token).Content | ConvertFrom-Json
$recipes = (Send-Api GET '/api/recipes' $null $token).Content | ConvertFrom-Json
if ($products.Count -ne 88 -or $recipes.Count -ne 5) { throw 'Unexpected seed catalog counts' }
$recipeId = $recipes[0].id
$productId = $products[0].id
Expect-Status 200 { Send-Api GET "/api/recipes/$recipeId" $null $token }
$id = [guid]::NewGuid().ToString()
Expect-Status 201 { Send-Api POST '/api/lists' @{id=$id;name='Prueba Docker';background='FONDO1'} $token }
Expect-Status 200 { Send-Api GET '/api/lists' $null $token }
Expect-Status 200 { Send-Api PUT "/api/lists/$id" @{name='Prueba actualizada';background='FONDO2'} $token }
Expect-Status 200 { Send-Api PUT "/api/lists/$id/items/$productId" @{quantity=2;checked=$true} $token }
Expect-Status 200 { Send-Api PUT "/api/lists/$id/items/$productId" @{quantity=2;checked=$true} $token }
$list = (Send-Api GET "/api/lists/$id" $null $token).Content | ConvertFrom-Json
if ($list.items.Count -ne 1 -or $list.items[0].quantity -ne 2) { throw 'Item idempotence failed' }
Expect-Status 204 { Send-Api PUT "/api/favorites/$recipeId" $null $token }
Expect-Status 204 { Send-Api PUT "/api/favorites/$recipeId" $null $token }
$favorites = (Send-Api GET '/api/favorites' $null $token).Content | ConvertFrom-Json
if ($favorites.recipeIds.Count -ne 1) { throw 'Favorite idempotence failed' }
Expect-Status 200 { Send-Api GET '/v3/api-docs' }
Expect-Status 200 { Send-Api GET '/swagger-ui/index.html' }
if ($CheckPersistence) {
    # Uses the project and files explicitly supplied through COMPOSE_PROJECT_NAME/COMPOSE_FILE.
    if ($env:COMPOSE_PROJECT_NAME -notmatch '^tm-smoke-[a-f0-9]{12}$') {
        throw 'Persistence check requires a unique tm-smoke-<12 hex> project (see GUIA).'
    }
    docker compose up -d --force-recreate
    if ($LASTEXITCODE -ne 0) { throw 'Container recreation failed' }
    Wait-Api
    $login = (Send-Api POST '/api/auth/login' @{username=$name;password=$password}).Content | ConvertFrom-Json
    $token = $login.accessToken
    $list = (Send-Api GET "/api/lists/$id" $null $token).Content | ConvertFrom-Json
    if ($list.items.Count -ne 1 -or $list.name -ne 'Prueba actualizada') { throw 'List persistence failed' }
    $favorites = (Send-Api GET '/api/favorites' $null $token).Content | ConvertFrom-Json
    if ($favorites.recipeIds -notcontains $recipeId) { throw 'Favorite persistence failed' }
}
Expect-Status 204 { Send-Api DELETE "/api/lists/$id/items/$productId" $null $token }
Expect-Status 204 { Send-Api DELETE "/api/lists/$id" $null $token }
Expect-Status 404 { Send-Api GET "/api/lists/$id" $null $token }
Expect-Status 204 { Send-Api DELETE "/api/favorites/$recipeId" $null $token }
Write-Host 'Smoke checks passed. No password, JWT or JWT secret printed.'
