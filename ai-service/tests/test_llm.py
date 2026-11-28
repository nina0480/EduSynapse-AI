import unittest
import urllib.error
from unittest import mock

from app.llm import Explainer


def rec(priority, details="base"):
    return {"recommendationType": "STUDENT_SUPPORT", "priority": priority, "evidence": {"riskScore": 70}, "details": details}


class ExplainerTests(unittest.TestCase):
    def test_disabled_without_key(self):
        recs = [rec("HIGH")]
        self.assertFalse(Explainer("").explain(recs))
        self.assertEqual(recs[0]["details"], "base")

    def test_success_prepends_text_and_keeps_analysis(self):
        e = Explainer("k", max_items=1)
        recs = [rec("MEDIUM", "m"), rec("HIGH", "h")]
        with mock.patch.object(e, "_generate", return_value="Needs help soon.") as g:
            self.assertTrue(e.explain(recs))
        self.assertEqual(g.call_count, 1)                      # capped by max_items
        high = next(r for r in recs if r["priority"] == "HIGH")  # HIGH goes first
        self.assertTrue(high["details"].startswith("Needs help soon."))
        self.assertIn("Analysis: h", high["details"])
        self.assertEqual(next(r for r in recs if r["priority"] == "MEDIUM")["details"], "m")

    def test_failure_keeps_template_text(self):
        e = Explainer("k")
        recs = [rec("HIGH")]
        with mock.patch.object(e, "_generate", side_effect=urllib.error.URLError("boom")):
            self.assertFalse(e.explain(recs))
        self.assertEqual(recs[0]["details"], "base")

    def test_prompt_has_no_personal_fields(self):
        e = Explainer("k")
        seen = []
        with mock.patch.object(e, "_generate", side_effect=lambda p: seen.append(p) or "ok"):
            e.explain([rec("HIGH")])
        self.assertIn("riskScore", seen[0])
        self.assertNotIn("name", seen[0].lower().replace("evidence", ""))


if __name__ == "__main__":
    unittest.main()
