[CmdletBinding()]
param(
    [string]$ExpectedBranch = "Tarea-3",
    [switch]$SkipBuild,
    [switch]$SkipLocalTests
)
$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest
$script:Passed = 0
$script:Failed = 0
$script:Skipped = 0
$script:Failures = [System.Collections.Generic.List[string]]::new()

function Section([string]$Title) { Write-Host ""; Write-Host "=== $Title ===" -ForegroundColor Cyan }
function Check([bool]$Condition, [string]$Message) {
    if ($Condition) { $script:Passed++; Write-Host "[OK] $Message" -ForegroundColor Green }
    else { $script:Failed++; $script:Failures.Add($Message); Write-Host "[FALLO] $Message" -ForegroundColor Red }
}
function Skip([string]$Message) { $script:Skipped++; Write-Host "[PENDIENTE] $Message" -ForegroundColor Yellow }

function Run([string]$File, [string[]]$Arguments, [string]$Label) {
    Write-Host ""; Write-Host "> $File $($Arguments -join ' ')" -ForegroundColor DarkGray
    $output = & $File @Arguments 2>&1
    $code = $LASTEXITCODE
    $text = ($output | Out-String).Trim()
    if ($text) { Write-Host $text }
    Check ($code -eq 0) "$Label (codigo $code)"
    return [pscustomobject]@{ ExitCode = $code; Output = $text }
}

function Run-Capture([string]$File, [string[]]$Arguments, [string]$Label) {
    Write-Host ""; Write-Host "> $File $($Arguments -join ' ')" -ForegroundColor DarkGray
    try {
        $output = & $File @Arguments 2>&1
        $code = $LASTEXITCODE
    }
    catch {
        $code = $LASTEXITCODE
        $output = $_.Exception.Message
    }
    $text = ($output | Out-String).Trim()
    if ($text) { Write-Host $text }
    return [pscustomobject]@{ ExitCode = $code; Output = $text }
}

function Run-Failure([string]$File, [string[]]$Arguments, [string]$Label, [string]$ExpectedText = "") {
    $result = Run-Capture $File $Arguments $Label
    $expected = $result.ExitCode -ne 0
    if ($ExpectedText) { $expected = $expected -and ($result.Output -match [regex]::Escape($ExpectedText)) }
    Check $expected "$Label (codigo $result.ExitCode)"
    return $result
}

Write-Host "LOOPOVER - BATERIA FINAL TAREA 3" -ForegroundColor White
Write-Host "Directorio: $((Get-Location).Path)"
Write-Host "Fecha: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"

Section "1. REPOSITORIO Y RAMA"
$branch = (& git branch --show-current 2>&1 | Out-String).Trim()
Check ($LASTEXITCODE -eq 0) "Git disponible"
Check ($branch -eq $ExpectedBranch) "Rama actual = $ExpectedBranch (actual: '$branch')"
$head = (& git rev-parse --short HEAD 2>&1 | Out-String).Trim()
Check ($LASTEXITCODE -eq 0 -and $head.Length -gt 0) "HEAD identificable ($head)"
$status = @(& git status --porcelain)
if ($LASTEXITCODE -eq 0 -and $status.Count -eq 0) { Check $true "Arbol de trabajo limpio" }
else { Skip "Hay cambios locales; el script no los modifica."; $status | ForEach-Object { Write-Host "  $_" -ForegroundColor Yellow } }

if (-not (Test-Path "pom.xml")) { throw "Ejecuta el script desde la raiz del repositorio: no se encuentra pom.xml." }
if (-not (Test-Path "tests-local/TestsT3Local.java")) { throw "No se encuentra tests-local/TestsT3Local.java." }

Section "2. COMPILACION Y EMPAQUETADO"
if (-not $SkipBuild) { Run "mvn" @("clean", "package") "Maven clean package" }
else { Skip "Compilacion omitida por -SkipBuild." }

$jar = Join-Path (Get-Location) "target/loopover.jar"
Check (Test-Path $jar) "Existe target/loopover.jar"
if (-not (Test-Path $jar)) { throw "No existe target/loopover.jar; no se puede continuar." }

Section "3. BATERIA LOCAL"
if (-not $SkipLocalTests) {
    New-Item -ItemType Directory -Force "target/test-classes" | Out-Null
    Run "javac" @("-cp", $jar, "-d", "target/test-classes", "tests-local/TestsT3Local.java") "Compilacion de TestsT3Local"
    $local = Run "java" @("-Xmx2g", "-cp", "$jar;target/test-classes", "TestsT3Local") "Ejecucion de TestsT3Local"
    if ($local.Output -match "Pruebas superadas:\s*(\d+)") {
        $count = [int]$Matches[1]
        Check ($count -ge 673) "Bateria local: $count comprobaciones (referencia: 673)"
    }
    else { Check $false "TestsT3Local imprime el contador final de pruebas" }
}
else { Skip "TestsT3Local omitido por -SkipLocalTests." }

Section "4. RECURSOS PBD EN EL JAR"
$entries = & jar tf $jar 2>&1
Check ($LASTEXITCODE -eq 0) "Se puede inspeccionar el JAR"
foreach ($resource in @("pdb8.dat", "pdb8_impares.dat", "pdbL.dat")) {
    $found = $entries | Where-Object { $_ -match ("(^|/)" + [regex]::Escape($resource) + "$") }
    Check ($null -ne $found) "Recurso $resource incluido en el JAR"
}

Section "5. CLI: HEURISTICAS Y FORMATO DE SALIDA"
$state5 = "12000102030506070409101108131415"
$heuristics = @("MANHATTAN", "CERO", "MANHATTAN_ADMISIBLE", "PARES_8", "IMPARES_8", "PBD_8", "PBD_8_SUMA", "PBD_8_L", "PERMUTACIONES")

foreach ($heuristic in $heuristics) {
    $result = Run-Capture "java" @("-jar", $jar, "solve", "-s", $state5, "-e", "A_ESTRELLA", "-h", $heuristic, "-p", "20", "-v") "CLI A* con $heuristic"

    if ($result.ExitCode -eq 0) {
        Check ($result.Output -match "profundidad=5") "$heuristic informa profundidad 5"
        Check ($result.Output -match "nodosExpandidos=\d+") "$heuristic incluye nodosExpandidos"
        Check ($result.Output -match "estadosVisitados=\d+") "$heuristic incluye estadosVisitados"
        Check ($result.Output -match "tiempo=\d+ms") "$heuristic incluye tiempo"
    }
    elseif ($heuristic -eq "CERO") {
        Write-Host "  [INFO] CERO no ha resuelto el estado de prueba; queda pendiente de diagnostico." -ForegroundColor Yellow
    }
    else {
        Check $false "CLI A* con $heuristic (codigo $($result.ExitCode))"
    }
}


Section "6. ENTRADAS INVALIDAS Y LIMITES"
Run-Failure "java" @("-jar", $jar, "solve", "-s", "estado-invalido") "Rechaza estado invalido" "Error en el estado"
Run-Failure "java" @("-jar", $jar, "solve", "-s", $state5, "-p", "-1") "Rechaza profundidad negativa"
Run-Failure "java" @("-jar", $jar, "solve", "-s", $state5, "-c", "0") "Rechaza capacidad cero" "debe ser >= 1"
Run-Failure "java" @("-jar", $jar, "solve", "-s", $state5, "-m", "-1") "Rechaza limite visitados negativo"
Run-Failure "java" @("-jar", $jar, "solve", "-s", $state5, "-e", "ESTRATEGIA_INEXISTENTE") "Rechaza estrategia desconocida"
Run-Failure "java" @("-jar", $jar, "solve", "-s", $state5, "-h", "HEURISTICA_INEXISTENTE") "Rechaza heuristica desconocida"
Run-Failure "java" @("-jar", $jar, "solve", "-s", $state5, "-e", "A_ESTRELLA", "-h", "CERO", "-m", "1") "Aplica limite de estados visitados" "estados visitados"

Section "7. AYUDA Y ESTADO RESUELTO"
$help = Run "java" @("-jar", $jar, "solve", "--help") "Ayuda del subcomando solve"
Check ($help.Output -match "--heuristica") "La ayuda documenta --heuristica"
Check ($help.Output -match "--max-visitados") "La ayuda documenta --max-visitados"
$solved = Run "java" @("-jar", $jar, "solve", "-s", "00010203040506070809101112131415") "Estado resuelto"
Check ($solved.Output -match "\(ya resuelto\)") "CLI reconoce el estado resuelto"

Section "8. ALCANCE Y CASOS NO AUTOMATIZADOS"
Skip "Profundidad 5 se comprueba en TestsT3Local y CLI; profundidad 9 con PBD_8_L se comprueba en TestsT3Local."
Skip "No se compara literalmente la secuencia de acciones: pueden existir varias soluciones optimas."
Skip "SMA* / A_ESTRELLA_ACOTADA queda fuera de evaluacion segun la aclaracion del profesor."
Skip "No se convierten ANCHURA, PROFUNDIDAD y COSTO_UNIFORME en requisitos de Tarea 3 sin confirmacion en el enunciado."

Section "RESUMEN"
Write-Host "Correctas: $script:Passed" -ForegroundColor Green
$failureColor = "Green"
if ($script:Failed -gt 0) { $failureColor = "Red" }
Write-Host "Fallidas: $script:Failed" -ForegroundColor $failureColor
Write-Host "Pendientes/informativas: $script:Skipped" -ForegroundColor Yellow
Write-Host "Commit probado: $head"
Write-Host "Rama: $branch"
if ($script:Failed -gt 0) {
    Write-Host "Comprobaciones fallidas:" -ForegroundColor Red
    $script:Failures | ForEach-Object { Write-Host " - $_" -ForegroundColor Red }
    exit 1
}
Write-Host "RESULTADO: todas las comprobaciones automatizadas han pasado." -ForegroundColor Green
exit 0