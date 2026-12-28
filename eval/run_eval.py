"""Runs the eval questions against the real API and saves the results.

Usage: python3 eval/run_eval.py --split dev --label baseline
See the README for how to start a separate copy of the app for evals.
"""

import argparse
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
from pathlib import Path

from scoring import score, summarize

HERE = Path(__file__).parent
MAX_TRIES = 6


def call(url, method="GET", body=None, content_type="application/json"):
    """Calls the API. Waits and retries on 502, which usually means a Gemini rate limit."""
    for attempt in range(1, MAX_TRIES + 1):
        request = urllib.request.Request(url, data=body, method=method, headers={"Content-Type": content_type})
        try:
            with urllib.request.urlopen(request, timeout=90) as response:
                text = response.read()
                return json.loads(text) if text else None
        except urllib.error.HTTPError as error:
            if error.code != 502 or attempt == MAX_TRIES:
                raise
            time.sleep(15)


def load_documents(api):
    """Replaces the eval documents, so each run uses the current chunking and embeddings."""
    files = sorted((HERE / "documents").glob("*.txt"))
    existing = call(f"{api}/documents")
    unknown = {d["filename"] for d in existing} - {f.name for f in files}
    if unknown:
        sys.exit(f"Refusing to run: this database has other documents {unknown}. Use the separate eval copy.")
    for document in existing:
        call(f"{api}/documents/{document['id']}", "DELETE")
    for file in files:
        # A file upload is a "multipart" body: a boundary, a small header, then the file.
        body = (
            f'--eval\r\nContent-Disposition: form-data; name="file"; filename="{file.name}"\r\n\r\n'.encode()
            + file.read_bytes()
            + b"\r\n--eval--\r\n"
        )
        call(f"{api}/documents", "POST", body, "multipart/form-data; boundary=eval")


def run_question(api, question):
    body = json.dumps({"question": question["question"]}).encode()
    row = {"id": question["id"], "type": question["type"], "question": question["question"]}
    try:
        retrieved = call(f"{api}/search", "POST", body)
        reply = call(f"{api}/ask", "POST", body)
    except (urllib.error.URLError, TimeoutError) as error:
        return row | {"error": str(error)}
    return row | {
        "answer": reply["answer"],
        "cited": [{"filename": c["filename"], "content": c["content"]} for c in reply["citations"]],
        "top_similarity": round(retrieved[0]["similarity"], 3) if retrieved else None,
        "score": score(question, reply, retrieved),
    }


def git(*arguments):
    return subprocess.run(["git", *arguments], cwd=HERE, capture_output=True, text=True).stdout.strip()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--api", default="http://localhost:8081/api")
    parser.add_argument("--split", choices=["dev", "test"], required=True)
    parser.add_argument("--label", required=True, help="what this run measures, such as baseline")
    args = parser.parse_args()

    questions = [q for q in json.loads((HERE / "questions.json").read_text()) if q["split"] == args.split]
    load_documents(args.api)
    with ThreadPoolExecutor(max_workers=3) as pool:
        rows = list(pool.map(lambda q: run_question(args.api, q), questions))

    errors = [r for r in rows if "error" in r]
    if errors:
        # Missing answers would make the numbers misleading, so do not save them.
        sys.exit(f"{len(errors)} questions failed, so nothing was saved. First error: {errors[0]['error']}")

    summary = summarize(rows)
    now = datetime.now()
    result = {
        "label": args.label,
        "split": args.split,
        "time": now.isoformat(timespec="seconds"),
        "commit": git("rev-parse", "--short", "HEAD"),
        "uncommitted_backend_changes": bool(git("status", "--porcelain", "../backend")),
        "summary": summary,
        "questions": rows,
    }
    path = HERE / "results" / f"{now:%Y-%m-%d-%H%M%S}-{args.split}-{args.label}.json"
    path.write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n")

    for metric, (passed, total) in summary.items():
        print(f"{metric:32}{passed}/{total}" + (f"  ({passed / total:.0%})" if total else ""))
    for row in rows:
        failed = [name for name, value in row["score"].items() if value is False and name != "answered"]
        if failed:
            print(f"\nFAILED {row['id']} {failed}\n  {row['question']}\n  {row['answer']}")
    print(f"\nSaved {path.relative_to(HERE.parent)}")


if __name__ == "__main__":
    main()
