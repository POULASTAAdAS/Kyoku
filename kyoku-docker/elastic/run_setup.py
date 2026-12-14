"""
Elasticsearch Data Model Setup & Import Runner.
Checks each data model index independently and only runs setup + import
for models whose index is missing or empty (0 documents).
"""
import os
import subprocess
import sys
import time
from elasticsearch import Elasticsearch

ES_HOST = os.getenv("ES_HOST", "elasticsearch")
ES_PORT = int(os.getenv("ES_PORT", "9200"))
ES_USER = os.getenv("ES_USER", "elastic")
ES_PASSWORD = os.getenv("ES_PASSWORD", "changeme")

# Each entry: (label, index_name, setup_script, import_script)
DATA_MODELS = [
    ("artist", "artists", "artist/setup_index.py", "artist/import_data.py"),
    ("song", "songs", "song/setup_index.py", "song/import_data.py"),
]


def wait_for_elasticsearch(max_retries=30, delay=5):
    """Wait for Elasticsearch to be reachable."""
    print(f"Connecting to Elasticsearch at {ES_HOST}:{ES_PORT}...")
    for attempt in range(1, max_retries + 1):
        try:
            es = Elasticsearch(
                [f"http://{ES_HOST}:{ES_PORT}"],
                basic_auth=(ES_USER, ES_PASSWORD),
                verify_certs=False,
                request_timeout=10,
            )
            if es.ping():
                print("Elasticsearch is available!")
                return es
        except Exception as e:
            print(f"Attempt {attempt}/{max_retries}: Elasticsearch not ready ({e})")
        time.sleep(delay)

    raise RuntimeError("Elasticsearch failed to become available")


def get_index_doc_count(es, index_name):
    """Return document count for index_name, or None if the index does not exist."""
    if not es.indices.exists(index=index_name):
        return None
    return es.count(index=index_name)["count"]


def run_script(script_path):
    """Execute a setup or import Python script, streaming output directly."""
    print(f"\n>>> Running: python {script_path}")
    subprocess.run([sys.executable, script_path], check=True)


def main():
    print("=" * 60)
    print("Elasticsearch Per-Model Startup Check")
    print("=" * 60)

    es = wait_for_elasticsearch()

    for label, index_name, setup_script, import_script in DATA_MODELS:
        doc_count = get_index_doc_count(es, index_name)

        if doc_count is not None and doc_count > 0:
            print(
                f"[SKIP] '{index_name}' ({label}) already has {doc_count} documents. Skipping setup & import."
            )
            continue

        reason = "does not exist" if doc_count is None else "is empty (0 documents)"
        print(f"[RUN]  '{index_name}' ({label}) {reason}. Running {label} setup & import...")
        run_script(setup_script)
        run_script(import_script)

    print("\n" + "=" * 60)
    print("All Elasticsearch data models verified!")
    print("=" * 60)


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as e:
        print(f"\n[ERROR] Script failed with exit code {e.returncode}: {e.cmd}")
        sys.exit(e.returncode)
    except Exception as e:
        print(f"\n[ERROR] {e}")
        sys.exit(1)
