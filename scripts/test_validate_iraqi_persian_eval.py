"""Standard-library tests for the Iraqi-Persian evaluation dataset validator."""
import unittest

from validate_iraqi_persian_eval import DatasetError, validate_record


def valid_record():
    return {
        "sample_id": "sample-001",
        "source_text": "شلونك؟",
        "source_language": "acm_Arab",
        "target_text": "حالت چطوره؟",
        "target_language": "pes_Arab",
        "iraqi_city": "Baghdad",
        "topic": "greeting",
        "review_status": "approved",
        "reviewers": [
            {"reviewer_id": "reviewer-a", "decision": "approved", "adult_reviewer": True},
            {"reviewer_id": "reviewer-b", "decision": "approved", "adult_reviewer": True},
        ],
        "consent": {
            "adult_participant": True,
            "text_collection": True,
            "public_release": True,
            "redistribution": True,
        },
        "privacy_checked": True,
    }


class EvaluationDatasetValidatorTests(unittest.TestCase):
    def test_accepts_two_way_supported_pair_and_approvals(self):
        self.assertEqual(validate_record(valid_record(), 1, set()), "acm_Arab->pes_Arab")

    def test_rejects_missing_public_redistribution_consent(self):
        record = valid_record()
        record["consent"]["redistribution"] = False
        with self.assertRaisesRegex(DatasetError, "consent.redistribution"):
            validate_record(record, 1, set())

    def test_rejects_same_language_pair(self):
        record = valid_record()
        record["target_language"] = "acm_Arab"
        with self.assertRaisesRegex(DatasetError, "language pair"):
            validate_record(record, 1, set())

    def test_rejects_unreviewed_translation(self):
        record = valid_record()
        record["review_status"] = "pending"
        with self.assertRaisesRegex(DatasetError, "only approved"):
            validate_record(record, 1, set())

    def test_rejects_single_reviewer(self):
        record = valid_record()
        record["reviewers"] = record["reviewers"][:1]
        with self.assertRaisesRegex(DatasetError, "two independent"):
            validate_record(record, 1, set())

    def test_rejects_duplicate_sample_id(self):
        seen = {"sample-001"}
        with self.assertRaisesRegex(DatasetError, "duplicate sample_id"):
            validate_record(valid_record(), 1, seen)

    def test_rejects_non_adult_participant(self):
        record = valid_record()
        record["consent"]["adult_participant"] = False
        with self.assertRaisesRegex(DatasetError, "adult_participant"):
            validate_record(record, 1, set())


if __name__ == "__main__":
    unittest.main()
