"""Add traceable owner and build metadata to Allure's generated result files."""

import json
from pathlib import Path
import sys


def enrich(results, member, commit, app_hash):
    directory = Path(results) / "allure-results"
    if not directory.is_dir():
        return
    for path in directory.glob("*-result.json"):
        test = json.loads(path.read_text(encoding="utf-8"))
        labels = test["labels"]
        if not any(label["name"] == "tag" and label["value"] == member for label in labels):
            raise ValueError(f"Allure result has no member tag: {path.name}")
        if not any(label["name"] == "owner" and label["value"] == member for label in labels):
            labels.append({"name": "owner", "value": member})
            path.write_text(json.dumps(test, ensure_ascii=False), encoding="utf-8")
    (directory / "environment.properties").write_text(
        f"member={member}\ncommit={commit}\napp.sha256={app_hash}\n", encoding="utf-8")


if __name__ == "__main__":
    results = Path(sys.argv[1])
    metadata = json.loads((results / "run.json").read_text(encoding="utf-8"))
    enrich(results, metadata["member"], metadata["testCommit"], metadata["appSha256"])
