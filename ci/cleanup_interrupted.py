"""Recover only Compose resources recorded by interrupted Group 17 runs."""

import json
from pathlib import Path
import re
import subprocess
import sys


def docker(*args):
    return subprocess.check_output(["docker", *args], text=True).splitlines()


def cleanup(root):
    for metadata in Path(root).glob("*/run.json"):
        info = json.loads(metadata.read_text(encoding="utf-8"))
        if info["cleanupExit"] == 0 and info["databaseVolumeRemovalExit"] == 0:
            continue
        project = info["project"]
        if not re.fullmatch(r"g17-[0-9]{6}[a-z]-[a-f0-9]{10}", project):
            raise ValueError(f"Unexpected project ID in {metadata}")
        if not project.startswith(f"g17-{info['member'].lower()}-"):
            raise ValueError("Project and member do not match")
        label = f"label=com.docker.compose.project={project}"
        containers = docker("ps", "-aq", "--filter", label)
        volumes = docker("volume", "ls", "-q", "--filter", label)
        networks = docker("network", "ls", "-q", "--filter", label)
        if containers:
            docker("rm", "-f", *containers)
        if f"{project}_db" in volumes:
            docker("volume", "rm", f"{project}_db")
        if networks:
            docker("network", "rm", *networks)
        info["cleanupExit"] = 0
        info["databaseVolumeRemovalExit"] = 0
        metadata.write_text(json.dumps(info, indent=2), encoding="utf-8")
        print(f"Recovered disposable project {project}")


if __name__ == "__main__":
    cleanup(sys.argv[1])
