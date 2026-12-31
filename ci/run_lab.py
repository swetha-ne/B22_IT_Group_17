"""Run one member's suite against a disposable copy of the course application."""

import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import secrets
import signal
import subprocess
import uuid
from enrich_allure import enrich


MEMBERS = {
    "224002L": "catalog",
    "224134R": "categories",
    "224222K": "plants",
    "224168A": "sales",
    "224007G": "users",
    "224047D": "purchases",
}
COMPOSE_FILE = Path(__file__).resolve().parent / "docker" / "compose.yaml"


def absolute_file(value):
    path = Path(value).resolve(strict=True)
    if not path.is_file():
        raise ValueError(f"Expected file: {path}")
    return path


def run(args):
    checkout = Path(args.checkout).resolve(strict=True)
    app = absolute_file(args.app_jar)
    config = absolute_file(args.app_config)
    results = Path(args.results).resolve()
    results.mkdir(parents=True, exist_ok=False)
    linux_user = os.name != "nt" and os.getuid() != 0
    if linux_user:
        # Match the host agent's UID so Allure files stay writable by that agent.
        results.chmod(0o700)
    elif os.name != "nt":
        results.chmod(0o777)
    member = args.member.lower()
    project = f"g17-{member}-{uuid.uuid4().hex[:10]}"
    env = os.environ.copy()
    env.update({
        "QA_SCHEMA": f"qa_g17_{member}",
        "QA_DB_PASSWORD": secrets.token_hex(24),
        "QA_DB_ROOT_PASSWORD": secrets.token_hex(24),
        "QA_JWT_SECRET": base64.b64encode(secrets.token_bytes(64)).decode(),
        "QA_ADMIN_USERNAME": "qa-admin",
        "QA_ADMIN_PASSWORD": secrets.token_hex(16) + "A1!",
        "QA_CLIENT_USERNAME": "qa-client",
        "QA_CLIENT_PASSWORD": secrets.token_hex(16) + "A1!",
        "QA_APP_JAR": str(app),
        "QA_APP_CONFIG": str(config),
        "QA_TAG": f"@{args.member}",
        "QA_CHECKOUT": str(checkout),
        "QA_RESULTS": str(results),
        "QA_MEMBER": member,
        "QA_UID": str(os.getuid() if linux_user else 1000),
        "QA_GID": str(os.getgid() if linux_user else 1000),
    })
    prefix = ["docker", "compose", "-f", str(COMPOSE_FILE), "-p", project]

    def compose(*command, check=True, **kwargs):
        return subprocess.run(prefix + list(command), env=env, check=check, **kwargs)

    fixture = checkout / "src/test/resources/data" / MEMBERS[args.member] / f"{member}.sql"
    if not fixture.is_file():
        raise ValueError(f"No fixture enrolled for {args.member}: {fixture}")
    metadata = results / "run.json"
    commit = subprocess.check_output(
        ["git", "-c", f"safe.directory={checkout.as_posix()}", "-C",
         str(checkout), "rev-parse", "HEAD"], text=True).strip()
    with app.open("rb") as jar:
        app_hash = hashlib.file_digest(jar, "sha256").hexdigest()
    run_info = {
        "member": args.member, "project": project, "mavenExit": None,
        "cleanupExit": None, "databaseVolumeRemovalExit": None,
        "testCommit": commit, "appSha256": app_hash,
    }
    metadata.write_text(json.dumps(run_info, indent=2), encoding="utf-8")
    status = 1
    def stop_run(_signum, _frame):
        raise InterruptedError("Test run interrupted")

    signal.signal(signal.SIGTERM, stop_run)
    try:
        subprocess.run(["docker", "volume", "create", f"group17-maven-{member}"],
                       check=True, stdout=subprocess.DEVNULL)
        compose("build", "runner")
        compose("up", "-d", "--wait", "--wait-timeout", "180", "qa-db", "qa-app")
        compose("run", "--rm", "--no-deps", "runner", "/usr/local/bin/g17-wait-health")
        mysql = ("exec", "-T", "qa-db", "sh", "-c",
                 'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysql -u "$MYSQL_USER" "$MYSQL_DATABASE"')
        compose(*mysql, input=fixture.read_bytes())
        if args.member == "224002L":
            query = (b"SELECT COUNT(*) FROM categories; SELECT COUNT(*) FROM plants; "
                     b"SELECT quantity FROM plants WHERE name='Cedar';")
            compose(*mysql, input=query)
            check = compose(*mysql, input=query, stdout=subprocess.PIPE)
            rows = check.stdout.decode().splitlines()
            if rows[1::2] != ["5", "13", "4"]:
                raise RuntimeError(f"Catalog fixture counts differ: {rows}")
        status = compose("run", "--rm", "--no-deps", "runner", check=False).returncode
        enrich(results, args.member, commit, app_hash)
    finally:
        with (results / "environment.log").open("wb") as log:
            compose("logs", "--no-color", "qa-app", "qa-db", check=False,
                    stdout=log, stderr=subprocess.STDOUT)
        # The member cache is named independently of the disposable project.
        # Remove only this project's database volume.
        cleanup = compose("down", "--remove-orphans", check=False).returncode
        volume = subprocess.run(["docker", "volume", "rm", f"{project}_db"],
                                check=False, stdout=subprocess.DEVNULL,
                                stderr=subprocess.DEVNULL).returncode
        run_info.update(mavenExit=status, cleanupExit=cleanup,
                        databaseVolumeRemovalExit=volume)
        metadata.write_text(json.dumps(run_info, indent=2), encoding="utf-8")
        if cleanup:
            raise RuntimeError("Compose cleanup failed")
    return status


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--member", choices=MEMBERS, required=True)
    parser.add_argument("--checkout", default=".")
    parser.add_argument("--app-jar", required=True)
    parser.add_argument("--app-config", required=True)
    parser.add_argument("--results", required=True)
    raise SystemExit(run(parser.parse_args()))
