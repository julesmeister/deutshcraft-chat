param(
    [switch]$SkipGradle
)

$ErrorActionPreference = 'Stop'

$root = (
    Resolve-Path (
        Join-Path $PSScriptRoot '..\..'
    )
).Path

Set-Location -LiteralPath $root

$results = New-Object System.Collections.Generic.List[string]
$failures = 0
$warnings = 0

function Record {
    param(
        [string]$Status,
        [string]$Message
    )

    $line = "[$Status] $Message"

    Write-Host $line

    [void]$results.Add($line)

    if ($Status -eq 'FAIL') {
        $script:failures++
    }

    if ($Status -eq 'WARN') {
        $script:warnings++
    }
}

Write-Host ''
Write-Host '========================================' -ForegroundColor Cyan
Write-Host ' DEUTSCHCRAFT HARNESS VERIFICATION' -ForegroundColor Cyan
Write-Host '========================================' -ForegroundColor Cyan

# --------------------------------------------------
# Repository structure
# --------------------------------------------------

Write-Host "`n[1/5] REPOSITORY STRUCTURE" -ForegroundColor Yellow

$required = @(
    'AGENTS.md',
    'harness\contracts\room.md',
    'harness\contracts\sync.md',
    'harness\contracts\mission.md',
    'harness\contracts\authentication.md',
    'harness\contracts\qwen.md',
    'app\build.gradle.kts',
    'gradlew.bat'
)

foreach ($relative in $required) {
    if (Test-Path -LiteralPath (Join-Path $root $relative)) {
        Record 'PASS' $relative
    }
    else {
        Record 'FAIL' "Missing: $relative"
    }
}

# --------------------------------------------------
# Architecture markers
# --------------------------------------------------

Write-Host "`n[2/5] ARCHITECTURE MARKERS" -ForegroundColor Yellow

$checks = @(
    @{
        File = 'app\src\main\java\com\julesmeister\deutschcraft\feature\sync\data\SyncRepositoryImpl.kt'
        Pattern = 'MAXIMUM_CHANGES_PER_UPLOAD'
    },
    @{
        File = 'app\src\main\java\com\julesmeister\deutschcraft\feature\sync\data\SyncRepositoryImpl.kt'
        Pattern = 'PENDING_DELETE'
    },
    @{
        File = 'app\src\main\java\com\julesmeister\deutschcraft\feature\sync\data\SyncRepositoryImpl.kt'
        Pattern = 'getNextCursor'
    },
    @{
        File = 'app\src\main\java\com\julesmeister\deutschcraft\feature\sync\scheduling\SyncScheduler.kt'
        Pattern = 'enqueueUniqueWork'
    },
    @{
        File = 'app\src\main\java\com\julesmeister\deutschcraft\feature\mission\data\LocalFirstMissionRepository.kt'
        Pattern = 'withTransaction'
    },
    @{
        File = 'app\src\main\java\com\julesmeister\deutschcraft\feature\mission\data\LocalFirstMissionRepository.kt'
        Pattern = 'requestImmediateSync'
    }
)

foreach ($check in $checks) {
    $path = Join-Path $root $check.File

    if (-not (Test-Path -LiteralPath $path)) {
        Record 'FAIL' "Missing architecture file: $($check.File)"
        continue
    }

    $found = @(
        Select-String `
            -LiteralPath $path `
            -Pattern $check.Pattern `
            -SimpleMatch
    ).Count -gt 0

    if ($found) {
        Record 'PASS' "$($check.Pattern) found"
    }
    else {
        Record 'FAIL' "$($check.Pattern) missing from $($check.File)"
    }
}

Record 'WARN' 'Marker checks confirm presence, not runtime correctness.'

# --------------------------------------------------
# Room schema history
# --------------------------------------------------

Write-Host "`n[3/5] ROOM SCHEMAS" -ForegroundColor Yellow

$schemaRoot = Join-Path $root 'app\schemas'

if (Test-Path -LiteralPath $schemaRoot) {
    $schemas = @(
        Get-ChildItem -LiteralPath $schemaRoot -Recurse -Filter '*.json' -File
    )

    if ($schemas.Count -gt 0) {
        Record 'PASS' "Exported schemas found: $($schemas.Count)"
    }
    else {
        Record 'FAIL' 'No exported Room schemas found.'
    }
}
else {
    Record 'FAIL' 'Room schema directory missing.'
}

Record 'WARN' 'Schema presence does not replace migration tests.'

# --------------------------------------------------
# Git safety
# --------------------------------------------------

Write-Host "`n[4/5] GIT SAFETY" -ForegroundColor Yellow

$git = Get-Command git -ErrorAction SilentlyContinue

if ($null -ne $git) {
    $changes = @(& git status --porcelain)

    Record 'PASS' "Git available. Working-tree entries: $($changes.Count)"

    foreach ($change in $changes) {
        Write-Host "  $change"
    }
}
else {
    Record 'WARN' 'Git unavailable.'
}

# --------------------------------------------------
# Gradle verification
# --------------------------------------------------

Write-Host "`n[5/5] GRADLE VERIFICATION" -ForegroundColor Yellow

if ($SkipGradle) {
    Record 'WARN' 'Gradle verification explicitly skipped.'
}
else {
    $gradle = Join-Path $root 'gradlew.bat'

    if (-not (Test-Path -LiteralPath $gradle)) {
        Record 'FAIL' 'Gradle wrapper missing.'
    }
    else {
        Write-Host 'Running existing JVM unit tests...'

        try {
            & $gradle `
                :app:testDebugUnitTest `
                --no-daemon `
                --console=plain

            if ($LASTEXITCODE -eq 0) {
                Record 'PASS' 'Gradle JVM unit tests passed.'
            }
            else {
                Record 'FAIL' "Gradle exited with code $LASTEXITCODE."
            }
        }
        catch {
            Record 'FAIL' "Gradle execution failed: $($_.Exception.Message)"
        }
    }
}

# --------------------------------------------------
# Summary
# --------------------------------------------------

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host ' VERIFICATION SUMMARY' -ForegroundColor Cyan
Write-Host '========================================' -ForegroundColor Cyan

Record 'INFO' "Failures: $failures"
Record 'INFO' "Warnings: $warnings"

$reportsRoot = Join-Path $root 'harness\reports'

New-Item -ItemType Directory -Path $reportsRoot -Force |
    Out-Null

$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'

$reportPath = Join-Path $reportsRoot "verification-$timestamp.txt"

$results | Out-File `
    -LiteralPath $reportPath `
    -Encoding UTF8

Write-Host "Report: $reportPath"

if ($failures -gt 0) {
    Write-Host 'HARNESS RESULT: FAIL' -ForegroundColor Red
    exit 1
}

Write-Host 'HARNESS RESULT: PASS' -ForegroundColor Green

if ($warnings -gt 0) {
    Write-Host 'Warnings require review before claiming full verification.' -ForegroundColor Yellow
}

exit 0
