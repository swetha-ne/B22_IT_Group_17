"""Configure the PR multibranch job on the existing lab using its admin login."""

import argparse
import base64
import http.cookiejar
import json
import re
import secrets
import subprocess
import urllib.parse
import urllib.request
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--state", type=Path, required=True)
    parser.add_argument("--jenkins-url", default="https://jenkins.lakshan.online")
    parser.add_argument("--app-credential-id", default="")
    parser.add_argument("--branch-events", action="store_true",
                        help="Configure the eight push-driven branch jobs using the installed App")
    args = parser.parse_args()

    script_dir = Path(__file__).resolve().parent
    # Only use pipeline content from the commit actually being pinned.
    root = script_dir.parent.parent
    git = ["git", "-c", f"safe.directory={root.as_posix()}", "-C", str(root)]
    sha = subprocess.check_output(
        git + ["rev-parse", "HEAD"], text=True
    ).strip()
    if not re.fullmatch(r"[a-f0-9]{40}", sha):
        raise RuntimeError("Invalid reviewed commit")
    pipeline_name = "branch-events.Jenkinsfile" if args.branch_events else "Jenkinsfile"
    config_name = "configure-branches.groovy" if args.branch_events else "configure-pr.groovy"
    pipeline = subprocess.check_output(
        git + ["show", f"{sha}:ci/jenkins/{pipeline_name}"]
    ).decode("utf-8")
    configuration = subprocess.check_output(
        git + ["show", f"{sha}:ci/jenkins/{config_name}"]
    ).decode("utf-8")
    accounts = json.loads((args.state / "jenkins-accounts.json").read_text())
    secret_file = args.state / "github-webhook-secret.txt"
    if not secret_file.exists():
        with secret_file.open("x", encoding="utf-8") as handle:
            handle.write(secrets.token_hex(32))
    secret = secret_file.read_text(encoding="utf-8").strip()
    if not re.fullmatch(r"[a-f0-9]{64}", secret):
        raise RuntimeError("Invalid saved webhook secret")
    values = {
        "infraSha": sha,
        "pipelineText": pipeline,
        "webhookSecret": secret,
        "appCredentialId": args.app_credential_id,
    }
    # Base64 avoids Groovy interpolation and keeps secrets off the command line.
    payload = base64.b64encode(json.dumps(values).encode()).decode()
    script = (
        "def bindings = new groovy.json.JsonSlurper().parseText("
        f"new String('{payload}'.decodeBase64(), 'UTF-8'))\n"
        "bindings.each { key, value -> binding.setVariable(key, value) }\n"
        + configuration
    )
    auth = base64.b64encode(("admin:" + accounts["admin"]).encode()).decode()
    headers = {"Authorization": f"Basic {auth}"}
    client = urllib.request.build_opener(
        urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar())
    )
    base = args.jenkins_url.rstrip("/")
    crumb_request = urllib.request.Request(base + "/crumbIssuer/api/json", headers=headers)
    with client.open(crumb_request, timeout=20) as response:
        crumb = json.load(response)
    request = urllib.request.Request(
        base + "/scriptText",
        data=urllib.parse.urlencode({"script": script}).encode(),
        headers=headers | {crumb["crumbRequestField"]: crumb["crumb"]},
    )
    with client.open(request, timeout=60) as response:
        result = response.read().decode()
    # Script Console can return HTTP 200 even when the Groovy script fails.
    expected = "Configured Group17-branch-events" if args.branch_events else "Configured Group17-pull-requests"
    if expected not in result:
        diagnostics = [line for line in result.splitlines()
                       if re.match(r"^(?:[\w.$]+(?:Exception|Error):|startup failed:)", line)]
        details = diagnostics[0][:300] if diagnostics else "Inspect the administrator console."
        raise RuntimeError("Jenkins webhook configuration failed. " + details)
    print(result)
    print(f"Webhook secret stored in the private deployment state: {secret_file}")


if __name__ == "__main__":
    main()
