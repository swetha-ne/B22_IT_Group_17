# Exit 0 for a clean run, 2 for the documented sold-out card defect, 1 otherwise.
$ErrorActionPreference = 'Stop'
$features = Get-Content -Raw -Encoding utf8 'target/cucumber.json' | ConvertFrom-Json
$cases = @($features | ForEach-Object { $_.elements } | Where-Object type -eq 'scenario')
$seen = @{}
$knownFailures = @()
foreach ($case in $cases) {
    $id = @($case.tags.name | Where-Object { $_ -match '^@(CATALOG|CATEGORY|DETAILS)-(API|UI)-\d{3}$' })
    if ($id.Count -ne 1 -or $seen.ContainsKey($id[0])) { throw "Invalid case ID on $($case.name)" }
    $seen[$id[0]] = $true
    foreach ($hook in @($case.before) + @($case.after)) {
        if ($hook -and $hook.result.status -ne 'passed') { throw "Hook failed on $id" }
    }
    $problem = @($case.steps | Where-Object { $_.result.status -ne 'passed' })
    if (!$problem.Count) { continue }
    $failed = $problem[0]
    $allowedIds = '@CATALOG-UI-002', '@CATALOG-UI-008'
    $isKnown = $id[0] -in $allowedIds -and $failed.result.status -eq 'failed' -and
        $failed.name -eq 'the "Aster" card shows "Out of Stock" in red with Buy disabled' -and
        $failed.result.error_message -match 'Multiple Failures \(3 failures\)' -and
        $failed.result.error_message -match 'Badge colour.*expected: <#dc3545> but was: <#198754>' -and
        $failed.result.error_message -match 'Stock label.*expected: <Out of Stock> but was: <In Stock>' -and
        $failed.result.error_message -match 'Buy enabled.*expected: <false> but was: <true>'
    $laterErrors = @($problem | Select-Object -Skip 1 | Where-Object { $_.result.status -ne 'skipped' })
    if (!$isKnown -or $laterErrors.Count) { throw "Unexpected result on $id at $($failed.name)" }
    $knownFailures += $id[0]
}
if ($cases.Count -ne 30) { throw "Expected 30 distinct member cases, found $($cases.Count)" }
if ($knownFailures.Count) { Write-Output "BUG-006 reproduced in $knownFailures"; exit 2 }
Write-Output 'All 30 member cases passed.'
exit 0
