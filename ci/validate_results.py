"""Classify completed Cucumber and Allure runs. Exit 2 for reproduced known defects."""

import argparse
import json
from pathlib import Path
import re
import sys


def validate(results, member, manifest_path):
    run = json.loads((results / "run.json").read_text(encoding="utf-8"))
    if run["member"] != member or run["cleanupExit"] != 0:
        raise ValueError("Run metadata or cleanup failed")
    if run["databaseVolumeRemovalExit"] != 0:
        raise ValueError("Disposable database volume was not removed")
    features = json.loads((results / "cucumber.json").read_text(encoding="utf-8"))
    cases = [case for feature in features for case in feature.get("elements", [])
             if case.get("type") == "scenario"]
    if not cases:
        raise ValueError("No scenarios executed")
    allure = list((results / "allure-results").glob("*-result.json"))
    if len(allure) != len(cases):
        raise ValueError(f"Allure has {len(allure)} results; Cucumber has {len(cases)}")
    if run.get("testCommit"):
        for result_file in allure:
            result = json.loads(result_file.read_text(encoding="utf-8"))
            if {"name": "owner", "value": member} not in result.get("labels", []):
                raise ValueError(f"Allure owner missing: {result_file.name}")
    if not list((results / "surefire-reports").glob("TEST-*.xml")):
        raise ValueError("JUnit execution results are missing")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8")) if manifest_path else {}
    expected = set(manifest.get("caseIds", []))
    if manifest_path and not expected:
        raise ValueError("Case manifest is empty")
    seen = set()
    known = []
    for case in cases:
        tags = {tag["name"] for tag in case.get("tags", [])}
        if f"@{member}" not in tags or not case.get("steps"):
            raise ValueError(f"Incorrect member tag or empty scenario: {case['name']}")
        if len(tags & {"@api", "@ui"}) != 1:
            raise ValueError(f"Scenario must declare exactly one test layer: {case['name']}")
        ids = [tag for tag in tags if tag in expected]
        if expected:
            if len(ids) != 1 or ids[0] in seen:
                raise ValueError(f"Missing, unexpected or duplicate case ID: {case['name']}")
            seen.add(ids[0])
            required_tags = manifest.get("requiredTags", {}).get(ids[0], [])
            if not set(required_tags).issubset(tags):
                raise ValueError(f"Missing manifest-required tags: {ids[0]}")
        for hook in case.get("before", []) + case.get("after", []):
            if hook.get("result", {}).get("status") != "passed":
                raise ValueError(f"Hook failed: {case['name']}")
        bad = [step for step in case["steps"] if step.get("result", {}).get("status") != "passed"]
        if not bad:
            continue
        defect = manifest.get("knownFailures", {}).get(ids[0]) if ids else None
        if len(bad) != 1 or not defect or "@knownBug" not in tags:
            raise ValueError(f"Unexpected failure: {case['name']}")
        result = bad[0]["result"]
        if (result.get("status") != "failed" or f"@{defect['bug']}" not in tags
                or (defect.get("step") and bad[0]["name"] != defect["step"])
                or not all(re.search(pattern, result.get("error_message", ""))
                           for pattern in defect["patterns"])):
            raise ValueError(f"Failure differs from documented defect: {case['name']}")
        known.append(f"{ids[0]} {defect['bug']}")
    if expected != seen:
        raise ValueError(f"Missing cases: {sorted(expected - seen)}")
    expected_exit = 1 if known else 0
    if run["mavenExit"] != expected_exit:
        raise ValueError(f"Maven exit {run['mavenExit']} is inconsistent with the test results")
    print(f"{member}: {len(cases) - len(known)} passed, {len(known)} known failures")
    for failure in known:
        print(failure)
    return 2 if known else 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--member", required=True)
    parser.add_argument("--results", type=Path, required=True)
    parser.add_argument("--manifest", type=Path)
    args = parser.parse_args()
    try:
        raise SystemExit(validate(args.results, args.member, args.manifest))
    except (OSError, ValueError, KeyError) as error:
        print(error, file=sys.stderr)
        raise SystemExit(1)
