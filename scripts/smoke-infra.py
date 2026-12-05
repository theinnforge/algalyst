"""Exercise only the synthetic local Compose stack; recreate containers, keep volumes."""

import subprocess
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def run(*command, data=None, timeout=180, capture=True):
    return subprocess.run(
        command,
        input=data,
        cwd=ROOT,
        check=True,
        stdout=subprocess.PIPE if capture else None,
        timeout=timeout,
    ).stdout


def postgres(sql):
    return run(
        "docker", "compose", "exec", "-T", "postgres", "sh", "-c",
        'exec psql -v ON_ERROR_STOP=1 -At -U "$POSTGRES_USER" -d "$POSTGRES_DB"',
        data=sql.encode(),
    ).decode().strip()


def mongo(script):
    return run(
        "docker", "compose", "exec", "-T", "mongo", "sh", "-c",
        'exec mongosh --quiet --username "$MONGO_INITDB_ROOT_USERNAME" '
        '--password "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin',
        data=script.encode(),
    ).decode()


def s3(method, path, data=b"", authenticated=True):
    command = [
        "curl", "--silent", "--show-error", "--connect-timeout", "5",
        "--max-time", "60", "--retry", "20", "--retry-connrefused",
        "--retry-delay", "1", "--request", method,
        "--write-out", "\n%{http_code}",
    ]
    if authenticated:
        command += [
            "--aws-sigv4", "aws:amz:us-east-1:s3",
            "--user", "algalyst-local:synthetic-local-object-storage",
        ]
    if method == "PUT":
        command += ["--data-binary", "@-"]
    command += ["http://127.0.0.1:8333" + path]
    body, status = run(*command, data=data).rsplit(b"\n", 1)
    return int(status), body


def main():
    marker = uuid.uuid4().hex
    bucket = "p01-smoke-" + marker
    schema = "p01_smoke_" + marker
    object_path = f"/{bucket}/probe.txt"
    payload = b"algalyst synthetic persistence probe"
    run("docker", "compose", "config", "--quiet", capture=False)
    print("Pulling development images (up to 10 minutes)...", flush=True)
    run("docker", "compose", "pull", timeout=600, capture=False)
    print("Starting development services (up to 3 minutes for readiness)...", flush=True)
    run(
        "docker", "compose", "up", "-d", "--pull", "never",
        "--wait", "--wait-timeout", "180",
        timeout=240, capture=False,
    )
    print("Checking synthetic database and private-storage fixtures...", flush=True)
    postgres(f"CREATE SCHEMA {schema}; CREATE TABLE {schema}.probe (value text); "
             f"INSERT INTO {schema}.probe VALUES ('{marker}');")
    mongo(f'db.getSiblingDB("{schema}").probe.insertOne({{value:"{marker}"}});\n')
    if s3("PUT", f"/{bucket}")[0] not in (200, 201):
        raise RuntimeError("Cannot create synthetic S3 bucket")
    if s3("PUT", object_path, payload)[0] not in (200, 201):
        raise RuntimeError("Cannot write synthetic S3 object")
    if s3("GET", object_path, authenticated=False)[0] not in (401, 403):
        raise RuntimeError("Object storage unexpectedly permits anonymous reads")

    print("Recreating containers while retaining their data volumes...", flush=True)
    run(
        "docker", "compose", "up", "-d", "--pull", "never", "--force-recreate",
        "--wait", "--wait-timeout", "180",
        timeout=240, capture=False,
    )
    if postgres(f"SELECT value FROM {schema}.probe;") != marker:
        raise RuntimeError("PostgreSQL data did not persist")
    found = mongo(
        f'if (db.getSiblingDB("{schema}").probe.findOne({{value:"{marker}"}}) === null) '
        '{ quit(1); }\n'
    )
    if "Error" in found:
        raise RuntimeError("MongoDB probe failed")
    if s3("GET", object_path) != (200, payload):
        raise RuntimeError("Object data or metadata did not persist")
    if s3("GET", object_path, authenticated=False)[0] not in (401, 403):
        raise RuntimeError("Object privacy did not survive recreation")

    postgres(f"DROP SCHEMA {schema} CASCADE;")
    mongo(f'db.getSiblingDB("{schema}").dropDatabase();\n')
    if s3("DELETE", object_path)[0] not in (200, 204):
        raise RuntimeError("Cannot remove synthetic object")
    if s3("DELETE", f"/{bucket}")[0] not in (200, 204):
        raise RuntimeError("Cannot remove synthetic bucket")
    print("PostgreSQL, MongoDB, and private S3 data survived container recreation.")


if __name__ == "__main__":
    try:
        main()
    except subprocess.TimeoutExpired as error:
        raise SystemExit(
            f"Infrastructure check timed out after {error.timeout} seconds. "
            "Inspect `docker compose ps` and `docker compose logs --tail 80` "
            "before retrying."
        ) from None
