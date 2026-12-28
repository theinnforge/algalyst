"""Prepare the synthetic local/CI database without deleting existing volumes or records."""

import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def main():
    subprocess.run(
        ["docker", "compose", "up", "-d", "--wait", "postgres"],
        cwd=ROOT,
        check=True,
        timeout=240,
    )
    subprocess.run(
        [
            "docker", "compose", "exec", "-T", "postgres", "psql",
            "-v", "ON_ERROR_STOP=1", "-U", "algalyst_local", "-d", "algalyst_dev",
        ],
        input=(ROOT / "infra/local/postgres-roles.sql").read_bytes() + b"\n"
        + (ROOT / "infra/local/business.sql").read_bytes(),
        cwd=ROOT,
        check=True,
        timeout=60,
    )


if __name__ == "__main__":
    main()
