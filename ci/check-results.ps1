$ErrorActionPreference = 'Stop'
$features = Get-Content -Raw -Encoding utf8 'target/cucumber.json' | ConvertFrom-Json
$cases = @($features | ForEach-Object { $_.elements } | Where-Object type -eq 'scenario')
if ($cases.Count -eq 0) { throw 'No scenarios ran. Check your tags and feature paths.' }
foreach ($case in $cases) {
    if (!$case.steps) { throw "Empty scenario: $($case.name)" }
    foreach ($item in @($case.before) + @($case.steps) + @($case.after)) {
        if ($item -and $item.result.status -ne 'passed') {
            throw "Unexpected $($item.result.status) result in $($case.name)"
        }
    }
}
Write-Output "Passed $($cases.Count) scenarios."
