#!/usr/bin/env python3
"""Validate consented, human-reviewed Iraqi <-> Persian evaluation JSONL.

This validates dataset structure and declared approvals only. It cannot detect
personal information, verify consent, or judge translation quality.
"""
from __future__ import annotations

import argparse
import json
import sys
from collections import Counter
from pathlib import Path
from typing import Any

LANGUAGES = {"acm_Arab", "pes_Arab"}
CITIES = {"Baghdad", "Karbala", "Najaf", "Basra", "Other"}
REQUIRED = {
    "sample_id", "source_text", "source_language", "target_text",
    "target_language", "iraqi_city", "topic", "review_status",
    "reviewers", "consent", "privacy_checked",
}


class DatasetError(ValueError):
    pass


def validate_record(record: Any, line_number: int, seen_ids: set[str]) -> str:
    prefix = f"line {line_number}"
    if not isinstance(record, dict):
        raise DatasetError(f"{prefix}: each JSONL row must be an object")

    missing = sorted(REQUIRED - record.keys())
    if missing:
        raise DatasetError(f"{prefix}: missing fields: {', '.join(missing)}")

    sample_id = record["sample_id"]
    if not isinstance(sample_id, str) or not sample_id.strip():
        raise DatasetError(f"{prefix}: sample_id must be a non-empty pseudonymous string")
    if sample_id in seen_ids:
        raise DatasetError(f"{prefix}: duplicate sample_id {sample_id!r}")
    seen_ids.add(sample_id)

    for field in ("source_text", "target_text", "topic"):
        if not isinstance(record[field], str) or not record[field].strip():
            raise DatasetError(f"{prefix}: {field} must be a non-empty string")

    source = record["source_language"]
    target = record["target_language"]
    if not isinstance(source, str) or not isinstance(target, str):
        raise DatasetError(f"{prefix}: source_language and target_language must be strings")
    if source not in LANGUAGES or target not in LANGUAGES or source == target:
        raise DatasetError(f"{prefix}: language pair must be acm_Arab <-> pes_Arab")

    city = record["iraqi_city"]
    if not isinstance(city, str) or city not in CITIES:
        raise DatasetError(f"{prefix}: iraqi_city must identify the dialect city/variety")

    if record["review_status"] != "approved":
        raise DatasetError(f"{prefix}: only approved samples may enter the evaluation set")

    reviewers = record["reviewers"]
    if not isinstance(reviewers, list) or len(reviewers) < 2:
        raise DatasetError(f"{prefix}: at least two independent reviewers are required")
    reviewer_ids = []
    for reviewer in reviewers:
        if not isinstance(reviewer, dict):
            raise DatasetError(f"{prefix}: reviewer entries must be objects")
        reviewer_id = reviewer.get("reviewer_id")
        if not isinstance(reviewer_id, str) or not reviewer_id.strip():
            raise DatasetError(f"{prefix}: reviewers need pseudonymous reviewer_id values")
        if reviewer.get("decision") != "approved":
            raise DatasetError(f"{prefix}: every reviewer must approve the sample")
        if reviewer.get("adult_reviewer") is not True:
            raise DatasetError(f"{prefix}: reviewers must be adults")
        reviewer_ids.append(reviewer_id)
    if len(set(reviewer_ids)) != len(reviewer_ids):
        raise DatasetError(f"{prefix}: reviewers must be independent")

    consent = record["consent"]
    if not isinstance(consent, dict):
        raise DatasetError(f"{prefix}: consent must be an object")
    for field in ("adult_participant", "text_collection", "public_release", "redistribution"):
        if consent.get(field) is not True:
            raise DatasetError(f"{prefix}: explicit true consent.{field} is required")

    if record["privacy_checked"] is not True:
        raise DatasetError(f"{prefix}: privacy_checked must be true")

    return f"{source}->{target}"


def validate_file(path: Path) -> Counter[str]:
    counts: Counter[str] = Counter()
    seen_ids: set[str] = set()
    with path.open("r", encoding="utf-8") as stream:
        for line_number, raw in enumerate(stream, start=1):
            if not raw.strip():
                continue
            try:
                record = json.loads(raw)
            except json.JSONDecodeError as exc:
                raise DatasetError(f"line {line_number}: invalid JSON: {exc.msg}") from exc
            counts[validate_record(record, line_number, seen_ids)] += 1
    if not counts:
        raise DatasetError("dataset contains no approved records")
    return counts


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jsonl", type=Path, help="UTF-8 JSONL file containing approved evaluation samples")
    args = parser.parse_args()
    try:
        counts = validate_file(args.jsonl)
    except (OSError, DatasetError) as exc:
        print(f"DATASET INVALID: {exc}", file=sys.stderr)
        return 1
    print(f"DATASET STRUCTURE VALID: {sum(counts.values())} approved records")
    for direction, count in sorted(counts.items()):
        print(f"{direction}: {count}")
    print("NOTE: this does not verify consent, privacy, reviewer identity, or translation quality.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
