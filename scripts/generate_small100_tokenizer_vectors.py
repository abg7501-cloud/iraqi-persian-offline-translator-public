#!/usr/bin/env python3
"""Generate reference tokenizer vectors from the pinned upstream SMaLL-100 tokenizer.

This intentionally downloads tokenizer assets only (not the ~609 MB ONNX graphs).
The output is a reference artifact for Kotlin tokenizer parity work, not proof
that the Kotlin implementation already matches upstream.
"""
from __future__ import annotations

import hashlib
import json
from pathlib import Path

from huggingface_hub import hf_hub_download
from tokenizers import Tokenizer

REPO = "casawolice/small100-onnx"
REVISION = "a0d8498bbf489866eeff5e53b53f6997d2b299db"
OUTPUT = Path("build/small100-tokenizer-golden-vectors.json")

CASES = [
    {"id": "ar-greeting", "text": "شلونك؟", "source_language": "ar", "target_language": "fa"},
    {"id": "ar-question", "text": "وين رايح؟", "source_language": "ar", "target_language": "fa"},
    {"id": "ar-market", "text": "أريد أروح للسوق اليوم.", "source_language": "ar", "target_language": "fa"},
    {"id": "ar-thanks", "text": "شكراً جزيلاً", "source_language": "ar", "target_language": "fa"},
    {"id": "fa-greeting", "text": "حالت چطوره؟", "source_language": "fa", "target_language": "ar"},
    {"id": "fa-market", "text": "امروز به بازار می‌روم.", "source_language": "fa", "target_language": "ar"},
    {"id": "fa-request", "text": "لطفاً کمکم کن.", "source_language": "fa", "target_language": "ar"},
    {"id": "fa-mixed-punctuation", "text": "سلام، خوبی؟", "source_language": "fa", "target_language": "ar"},
]


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> None:
    tokenizer_path = Path(hf_hub_download(REPO, filename="tokenizer.json", revision=REVISION))
    language_path = Path(hf_hub_download(REPO, filename="lang_tokens.json", revision=REVISION))
    language_data = json.loads(language_path.read_text(encoding="utf-8"))
    language_ids = language_data["lang_to_id"]
    assert language_ids["ar"] == 128006
    assert language_ids["fa"] == 128025
    assert language_data["eos"] == 2

    tokenizer_config = json.loads(tokenizer_path.read_text(encoding="utf-8"))
    tokenizer = Tokenizer.from_file(str(tokenizer_path))
    if tokenizer_config.get("model", {}).get("type") != "BPE":
        raise ValueError("Pinned upstream tokenizer model type changed; inspect before updating Kotlin parity logic")
    vectors = []
    for case in CASES:
        encoding = tokenizer.encode(case["text"])
        token_ids = encoding.ids
        assert token_ids and token_ids[-1] == language_data["eos"], case["id"]
        vectors.append({
            **case,
            "tokenizer_ids": token_ids,
            "encoder_input_ids": [language_ids[case["target_language"]], *token_ids],
            "decoded_text": tokenizer.decode(token_ids, skip_special_tokens=True).strip(),
        })

    payload = {
        "schema_version": 1,
        "upstream_repository": REPO,
        "upstream_revision": REVISION,
        "tokenizer_sha256_observed": sha256(tokenizer_path),
        "language_tokens_sha256_observed": sha256(language_path),
        "language_ids": {"ar": language_ids["ar"], "fa": language_ids["fa"]},
        "eos_id": language_data["eos"],
        "tokenizer_pipeline": {
            "normalizer": tokenizer_config.get("normalizer"),
            "pre_tokenizer": tokenizer_config.get("pre_tokenizer"),
            "decoder": tokenizer_config.get("decoder"),
            "post_processor": tokenizer_config.get("post_processor"),
            "model_type": tokenizer_config.get("model", {}).get("type"),
        },
        "note": "Reference outputs from upstream tokenizers library; observed hashes are not independently trusted authenticity pins.",
        "vectors": vectors,
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {len(vectors)} upstream tokenizer vectors to {OUTPUT}")
    print(f"tokenizer.json observed SHA256: {payload['tokenizer_sha256_observed']}")
    print(f"lang_tokens.json observed SHA256: {payload['language_tokens_sha256_observed']}")
    print("Tokenizer pipeline configuration:")
    print(json.dumps(payload["tokenizer_pipeline"], ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
