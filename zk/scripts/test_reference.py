import unittest

from reference import fixture, public_signals, snark_input


class PublicSignalsTest(unittest.TestCase):
    def test_membership_and_nonmembership_have_the_same_registry_commitment(self):
        positive = public_signals(fixture("authorized"))
        negative = public_signals(fixture("unconfirmed"))
        self.assertEqual(len(positive), 7)
        self.assertEqual((positive[0], negative[0]), ("1", "0"))
        self.assertEqual(positive[1:3], negative[1:3])
        self.assertNotEqual(positive[3:5], negative[3:5])

    def test_matches_in_the_last_active_slot(self):
        values = fixture("authorized")
        values["query"] = 3
        self.assertEqual(public_signals(values)[0], "1")

    def test_uses_canonical_padding_and_checks_ranges(self):
        invalid_values = (
            {"active": [1, 2, 1, 0]},
            {"channels": [1, 2, 3, 0]},
            {"channels": [0, 0, 3, 0]},
            {"query": 0},
            {"query": 100_000_000_000},
            {"version": 2**32},
            {"requestNonce": 2**64},
            {"registrySalt": 2**128},
        )
        for changed in invalid_values:
            with self.subTest(changed=changed), self.assertRaises(ValueError):
                public_signals({**fixture("authorized"), **changed})

    def test_nonce_version_and_salts_change_the_expected_commitments(self):
        values = fixture("authorized")
        baseline = public_signals(values)
        nonce = public_signals({**values, "requestNonce": 42})
        version = public_signals({**values, "version": 2})
        registry = public_signals({**values, "registrySalt": 42})
        query = public_signals({**values, "querySalt": 42})
        self.assertEqual(baseline[1:3], nonce[1:3])
        self.assertNotEqual(baseline[3:5], nonce[3:5])
        self.assertNotEqual(baseline[1:5], version[1:5])
        self.assertNotEqual(baseline[1:3], registry[1:3])
        self.assertNotEqual(baseline[3:5], query[3:5])

    def test_serializes_scalars_as_decimal_strings(self):
        values = snark_input(fixture("authorized"))
        self.assertEqual(values["query"], "1")
        self.assertEqual(values["active"], ["1", "0", "1", "0"])
        self.assertGreater(int(values["registrySalt"]), 2**53)


if __name__ == "__main__":
    unittest.main()
