#!/usr/bin/env python3
"""CPU end-to-end smoke test for the pinned SMaLL-100 ONNX export.

This verifies real ONNX graph loading and several everyday examples in both
ar<->fa directions. It is not a quality benchmark or an Android-device test.
"""
from __future__ import annotations

import hashlib
import json
from pathlib import Path

import numpy as np
import onnxruntime as ort
from huggingface_hub import hf_hub_download
from tokenizers import Tokenizer

REPO = "casawolice/small100-onnx"
REVISION = "a0d8498bbf489866eeff5e53b53f6997d2b299db"
EOS = 2
PAD = 1
DECODER_START = 2
LAYERS = 3
HEADS = 16
HEAD_DIM = 64
VOCAB_SIZE = 128112
MAX_NEW_TOKENS = 64
EXPECTED_SHA256 = {
    "onnx/encoder_model.onnx": "a130f553106646e56c1908094074f354353c45d86b3e8d222b037784035e6dcd",
    "onnx/decoder_model_merged.onnx": "f966ce4f1f484c2307dc007ef0beadc3a1651220c1ff9b33ea8dddbce468a4b0",
    "tokenizer.json": "e4fb8024a6278640a0e4a2f813e4ed4e0b531cadb12a54e10283a2ed5faf6bf3",
    "lang_tokens.json": "c638e65941c57577fff6321d5be72b2b25afc39fde7d6a48adecd2e44b504ddf",
}


def fetch(filename: str) -> Path:
    path = Path(hf_hub_download(REPO, filename=filename, revision=REVISION))
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    actual = digest.hexdigest()
    print(f"PINNED FILE SHA256 {filename}: {actual}")
    expected = EXPECTED_SHA256.get(filename)
    if expected is None or actual != expected:
        raise RuntimeError(f"SHA-256 mismatch for pinned model file: {filename}")
    return path


def create_sessions():
    encoder_path = fetch("onnx/encoder_model.onnx")
    decoder_path = fetch("onnx/decoder_model_merged.onnx")
    tokenizer_path = fetch("tokenizer.json")
    language_path = fetch("lang_tokens.json")

    with language_path.open(encoding="utf-8") as stream:
        language_data = json.load(stream)
    language_ids = language_data["lang_to_id"]
    assert language_ids["ar"] == 128006
    assert language_ids["fa"] == 128025
    assert language_data["eos"] == EOS
    assert language_data["pad"] == PAD
    assert language_data["decoder_start"] == DECODER_START

    tokenizer = Tokenizer.from_file(str(tokenizer_path))
    options = ort.SessionOptions()
    options.execution_mode = ort.ExecutionMode.ORT_SEQUENTIAL
    options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_BASIC
    options.intra_op_num_threads = 2
    options.inter_op_num_threads = 1

    encoder = ort.InferenceSession(
        str(encoder_path), sess_options=options, providers=["CPUExecutionProvider"]
    )
    decoder = ort.InferenceSession(
        str(decoder_path), sess_options=options, providers=["CPUExecutionProvider"]
    )

    encoder_inputs = {item.name for item in encoder.get_inputs()}
    assert encoder_inputs == {"input_ids", "attention_mask"}, encoder_inputs

    expected_inputs = {"input_ids", "encoder_hidden_states", "encoder_attention_mask", "use_cache_branch"}
    expected_outputs = {"logits"}
    for layer in range(LAYERS):
        for kind in ("decoder", "encoder"):
            for key in ("key", "value"):
                expected_inputs.add(f"past_key_values.{layer}.{kind}.{key}")
                expected_outputs.add(f"present.{layer}.{kind}.{key}")
    actual_inputs = {item.name for item in decoder.get_inputs()}
    actual_outputs = {item.name for item in decoder.get_outputs()}
    assert actual_inputs == expected_inputs, (expected_inputs - actual_inputs, actual_inputs - expected_inputs)
    assert actual_outputs == expected_outputs, (expected_outputs - actual_outputs, actual_outputs - expected_outputs)

    return encoder, decoder, tokenizer, language_ids


def translate(encoder, decoder, tokenizer, language_ids, text: str, target: str) -> str:
    encoded = tokenizer.encode(text).ids
    assert encoded and encoded[-1] == EOS, f"Tokenizer did not append EOS for {text!r}"
    input_ids = np.asarray([[language_ids[target], *encoded]], dtype=np.int64)
    attention_mask = np.ones_like(input_ids, dtype=np.int64)
    hidden_states = encoder.run(
        None, {"input_ids": input_ids, "attention_mask": attention_mask}
    )[0]

    past = {
        f"past_key_values.{layer}.{kind}.{key}": np.zeros(
            (1, HEADS, 0, HEAD_DIM), dtype=np.float32
        )
        for layer in range(LAYERS)
        for kind in ("decoder", "encoder")
        for key in ("key", "value")
    }
    output_names = [item.name for item in decoder.get_outputs()]
    generated: list[int] = []
    current = DECODER_START
    use_cache = False

    for _ in range(MAX_NEW_TOKENS):
        feeds = {
            "input_ids": np.asarray([[current]], dtype=np.int64),
            "encoder_hidden_states": hidden_states,
            "encoder_attention_mask": attention_mask,
            "use_cache_branch": np.asarray([use_cache], dtype=np.bool_),
            **past,
        }
        values = decoder.run(None, feeds)
        outputs = dict(zip(output_names, values))
        logits = outputs["logits"]
        assert logits.ndim == 3 and logits.shape[0] == 1 and logits.shape[2] == VOCAB_SIZE, logits.shape
        next_id = int(np.argmax(logits[0, -1, :]))
        if next_id == EOS:
            break
        generated.append(next_id)

        next_past = {}
        for layer in range(LAYERS):
            for key in ("key", "value"):
                decoder_name = f"present.{layer}.decoder.{key}"
                encoder_name = f"present.{layer}.encoder.{key}"
                next_past[f"past_key_values.{layer}.decoder.{key}"] = np.array(
                    outputs[decoder_name], copy=True
                )
                if not use_cache:
                    next_past[f"past_key_values.{layer}.encoder.{key}"] = np.array(
                        outputs[encoder_name], copy=True
                    )
                else:
                    next_past[f"past_key_values.{layer}.encoder.{key}"] = past[
                        f"past_key_values.{layer}.encoder.{key}"
                    ]
        past = next_past
        current = next_id
        use_cache = True

    result = tokenizer.decode(generated, skip_special_tokens=True).strip()
    assert result, f"Model returned empty text for target={target}"
    return result


def main():
    encoder, decoder, tokenizer, language_ids = create_sessions()
    try:
        cases = [
            ("شلونك؟", "fa", "عراقی به فارسی: سلام و احوال‌پرسی"),
            ("وين رايح؟", "fa", "عراقی به فارسی: پرسش روزمره"),
            ("أريد أروح للسوق اليوم.", "fa", "عراقی به فارسی: جمله روزمره"),
            ("حالت چطوره؟", "ar", "فارسی به عراقی: سلام و احوال‌پرسی"),
            ("امروز به بازار می‌روم.", "ar", "فارسی به عراقی: جمله روزمره"),
            ("لطفاً کمکم کن.", "ar", "فارسی به عراقی: درخواست"),
        ]
        for source, target, label in cases:
            result = translate(encoder, decoder, tokenizer, language_ids, source, target)
            print(f"INFERENCE PASS (quality not assessed) {label}: {source} -> {result}")
    finally:
        del decoder
        del encoder
    print("INFERENCE PASS: real pinned ONNX graphs loaded and generated text in both directions.")
    print("QUALITY STATUS: NOT CERTIFIED. Generated text must be reviewed against human-approved references.")
    print("ANDROID STATUS: NOT TESTED. This CPU run does not certify Android runtime behavior.")


if __name__ == "__main__":
    main()
