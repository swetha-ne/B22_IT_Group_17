# Validate every submitted case plus the separate Task 3 regressions.
# Exit 0 for all passed, 2 for exact known failures, 1 for unexpected results.
$ErrorActionPreference = 'Stop'
$features = Get-Content -Raw -Encoding utf8 'target/cucumber.json' | ConvertFrom-Json
$cases = @($features | ForEach-Object { $_.elements } | Where-Object type -eq 'scenario')
$groups = @{
    'CATALOG-API' = 1..8
    'DETAILS-API' = 1..2
    'CATEGORY-API' = 1,2,4,5,6
    'CATALOG-UI' = (1..9) + 11
    'DETAILS-UI' = 1..4
    'CATEGORY-UI' = 1
    'REG-API' = 1..3
    'REG-UI' = 1..6
}
$pending = @{}
foreach ($prefix in $groups.Keys) {
    foreach ($number in $groups[$prefix]) { $pending[('@{0}-{1:000}' -f $prefix,$number)] = $true }
}
$failures = @()
foreach ($case in $cases) {
    $tags = $case.tags.name
    $ids = @($tags | Where-Object { $_ -match '^@(CATALOG|CATEGORY|DETAILS|REG)-(API|UI)-\d{3}$' })
    if ($ids.Count -ne 1 -or !$pending.ContainsKey($ids[0])) { throw "Unexpected or duplicate ID on $($case.name)" }
    $id = $ids[0]
    $pending.Remove($id)
    $task = if ($id -like '@REG-*') { '@task3' } else { '@task1' }
    $layer = if ($id -like '*-UI-*') { '@ui' } else { '@api' }
    if ('@224002L' -notin $tags -or $task -notin $tags -or $layer -notin $tags -or !$case.steps) {
        throw "Incomplete scenario or wrong tags on $id"
    }
    foreach ($hook in @($case.before) + @($case.after)) {
        if ($hook -and $hook.result.status -ne 'passed') { throw "Hook failed on $id" }
    }
    $bad = @($case.steps | Where-Object { $_.result.status -ne 'passed' })
    if (!$bad.Count) { continue }
    $step = $bad[0]
    if ($bad.Count -ne 1 -or $step.result.status -ne 'failed' -or '@knownBug' -notin $tags) {
        throw "Unexpected result on $id at $($step.name)"
    }
    $message = $step.result.error_message
    $bug = switch -Regex ($id) {
        '^@CATALOG-UI-00[28]$' {
            if ($step.name -eq 'the "Aster" card shows "Out of Stock" in red with Buy disabled' -and
                $message -match 'Multiple Failures \(3 failures\)' -and
                $message -match 'Stock label.*expected: <Out of Stock> but was: <In Stock>' -and
                $message -match 'Badge colour.*expected: <#dc3545> but was: <#198754>' -and
                $message -match 'Buy enabled.*expected: <false> but was: <true>') { 'BUG-007' }
        }
        '^@REG-API-00[12]$' {
            if ($message -match 'HTTP 500, success=false, message=Unexpected server error.*expected: <200> but was: <500>') { 'BUG-008' }
        }
        '^@REG-UI-002$' {
            if ($message -match 'but was: <Unexpected server error \| Plants could not be loaded\.>') { 'BUG-008' }
        }
        '^@REG-UI-003$' {
            if ($message -match 'expected: <Quantity must be greater than 0> but was: <Quantity must be at least 1>') { 'BUG-009' }
        }
        '^@REG-UI-00[56]$' {
            if ($message -match 'but was: <page=2 \| active=2 \| Showing 13 of 13 plants \| Mint>') { 'BUG-010' }
        }
    }
    if (!$bug -or "@$bug" -notin $tags) { throw "Unexpected failure on $id at $($step.name)" }
    $failures += "$bug $id"
}
if ($pending.Count) { throw "Missing cases: $($pending.Keys)" }
Write-Output "Verified 30 Task 1 cases and 9 Task 3 checks. Failures: $($failures.Count)"
if ($failures.Count) { $failures | Write-Output; exit 2 }
exit 0
