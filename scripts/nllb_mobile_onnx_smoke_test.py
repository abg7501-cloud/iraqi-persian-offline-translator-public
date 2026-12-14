#!/usr/bin/env python3
"""CPU smoke test for the pinned NLLB mobile ONNX graphs and tokenizer.

This verifies real encoder/decoder execution in both language directions.
It does not measure translation quality or prove Android-device performance.
"""
from __future__ import annotations

import os
from pathlib import Path

import numpy as np
import onnxruntime as ort
from huggingface_hub import hf_hub_download
from tokenizers import Tokenizer

REPO = "boat1603/nllb-200-distilled-600M-mobile"
REVISION = "194ce94e41ac1403a2ad4e45c1cf6463e44af69c"
FILES = (
    "encoder.onnx",
    "encoder.bin",
    "decoder.onnx",
    "decoder.bin",
    "shared.bin",
    "tokenizer.json",
)
EOS = 2
VOCAB_SIZE = 256206
LAYERS = 12
HEADS = 16
HEAD_DIM = 64
MAX_NEW_TOKENS = 48


def fetch_files() -> Path:
    paths = [
        Path(
            hf_hub_download(
                repo_id=REPO,
                filename=name,
                revision=REVISION,
            )
        )
        for name in FILES
    ]
    parent = paths[0].parent
    if any(path.parent != parent for path in paths):
        raise RuntimeError("Pinned model files were not resolved into one directory")
    return parent


def translate(
    encoder: ort.InferenceSession,
    decoder: ort.InferenceSession,
    tokenizer: Tokenizer,
    text: str,
    source_language_id: int,
    target_language_id: int,
) -> str:
    ids = tokenizer.encode(text).ids
    content_ids = [token_id for token_id in ids if token_id != EOS]
    source_ids = np.asarray(
        [[source_language_id, *content_ids, EOS]], dtype=np.int64
    )
    attention_mask = np.ones(source_ids.shape, dtype=np.int64)

    encoder_outputs = encoder.run(
        ["last_hidden_state"],
        {"input_ids": source_ids, "attention_mask": attention_mask},
    )
    hidden_states = encoder_outputs[0]

    decoder_inputs = {item.name for item in decoder.get_inputs()}
    decoder_outputs = {item.name for item in decoder.get_outputs()}
    required_cache_inputs = {
        f"past_key_values.{layer}.{kind}.{kv}"
        for layer in range(LAYERS)
        for kind in ("decoder", "encoder")
        for kv in ("key", "value")
    }
    missing = required_cache_inputs - decoder_inputs
    if missing:
        raise RuntimeError(f"Decoder cache inputs missing: {sorted(missing)[:4]}")
    required_cache_outputs = {
        name.replace("past_key_values.", "present.")
        for name in required_cache_inputs
    }
    missing_outputs = required_cache_outputs - decoder_outputs
    if missing_outputs:
        raise RuntimeError(
            f"Decoder cache outputs missing: {sorted(missing_outputs)[:4]}"
        )
    if "next_token" not in decoder_outputs:
        raise RuntimeError("Decoder does not expose the expected next_token output")

    past = {
        name: np.zeros((1, HEADS, 0, HEAD_DIM), dtype=np.float32)
        for name in required_cache_inputs
    }
    decoder_ids = np.asarray([[EOS, target_language_id]], dtype=np.int64)
    use_cache = False
    generated: list[int] = []

    for _ in range(MAX_NEW_TOKENS):
        feeds = {
            "input_ids": decoder_ids,
            "encoder_hidden_states": hidden_states,
            "encoder_attention_mask": attention_mask,
            "use_cache_branch": np.asarray([use_cache], dtype=np.bool_),
            **past,
        }
        outputs = decoder.run(None, feeds)
        output_names = [item.name for item in decoder.get_outputs()]
        output_map = dict(zip(output_names, outputs))
        next_token = int(output_map["next_token"].reshape(-1)[-1])
        if not 0 <= next_token < VOCAB_SIZE:
            raise RuntimeError(f"Decoder emitted invalid token id {next_token}")
        if next_token == EOS:
            break
        generated.append(next_token)

        for name in required_cache_inputs:
            if ".decoder." in name:
                output_name = name.replace("past_key_values.", "present.")
                past[name] = output_map[output_name]
            elif not use_cache:
                output_name = name.replace("past_key_values.", "present.")
                past[name] = output_map[output_name]

        decoder_ids = np.asarray([[next_token]], dtype=np.int64)
        use_cache = True

    return tokenizer.decode(generated, skip_special_tokens=True)


def main() -> None:
    model_dir = fetch_files()
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    options.inter_op_num_threads = 1
    options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL

    encoder = ort.InferenceSession(
        str(model_dir / "encoder.onnx"),
        sess_options=options,
        providers=["CPUExecutionProvider"],
    )
    decoder = ort.InferenceSession(
        str(model_dir / "decoder.onnx"),
        sess_options=options,
        providers=["CPUExecutionProvider"],
    )
    tokenizer = Tokenizer.from_file(str(model_dir / "tokenizer.json"))

    cases = (
        ("شلونك؟", 256003, 256053, "Iraqi Arabic → Persian"),
        ("حالت چطوره؟", 256053, 256003, "Persian → Iraqi Arabic"),
    )
    for source, source_id, target_id, label in cases:
        translated = translate(
            encoder, decoder, tokenizer, source, source_id, target_id
        )
        if not translated.strip():
            raise RuntimeError(f"{label} produced an empty translation")
        print(f"{label}: {source} => {translated}")

    print("NLLB mobile ONNX CPU smoke test passed in both directions.")
    print("This result is not an Android-device or translation-quality certification.")


if __name__ == "__main__":
    main()
