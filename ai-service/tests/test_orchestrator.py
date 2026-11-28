import unittest
from datetime import date

from app.orchestrator import Orchestrator, VALID_AGENTS
from tests.test_core import BRANCHES, RESOURCES, TODAY, GOOD, POOR, att, scores, student


class FakeTools:
    def active_students(self, today=None):
        return [student(1, att(GOOD, GOOD), scores([88, 90, 91, 89])), student(2, att(POOR, POOR), scores([35, 40, 30, 38]))]

    def branches(self):
        return BRANCHES

    def resources(self):
        return RESOURCES


class FakeExplainer:
    enabled = True

    def __init__(self):
        self.calls = 0

    def explain(self, recs):
        self.calls += 1
        for r in recs:
            r["details"] = "AI: " + r["details"]
        return True


class OrchestratorTests(unittest.TestCase):
    def make(self, explainer=None):
        o = Orchestrator(FakeTools(), explainer, today_fn=lambda: TODAY)
        return o

    def test_runs_both_agents_by_default(self):
        res = self.make().run()
        agents = {r["agentName"] for r in res["recommendations"]}
        self.assertEqual(agents, set(VALID_AGENTS))
        log_agents = [l["agentName"] for l in res["logs"]]
        self.assertEqual(log_agents[0], "ORCHESTRATOR")
        self.assertEqual(log_agents[-1], "ORCHESTRATOR")
        self.assertEqual(len(res["runId"]), 12)

    def test_single_agent_selection(self):
        res = self.make().run(["BRANCH_COORDINATOR"])
        self.assertTrue(all(r["agentName"] == "BRANCH_COORDINATOR" for r in res["recommendations"]))
        res = self.make().run(["STUDENT_SUCCESS_GUARDIAN"])
        self.assertEqual([r["studentId"] for r in res["recommendations"]], [2])

    def test_unknown_agent_rejected(self):
        with self.assertRaises(ValueError):
            self.make().run(["NOPE"])

    def test_sorted_high_priority_first(self):
        pr = [r["priority"] for r in self.make().run()["recommendations"]]
        self.assertEqual(pr, sorted(pr, key=lambda p: {"HIGH": 0, "MEDIUM": 1}[p]))

    def test_explainer_is_used_and_reported(self):
        ex = FakeExplainer()
        res = self.make(ex).run()
        self.assertEqual(ex.calls, 1)
        self.assertTrue(res["llmUsed"])
        self.assertTrue(all(r["details"].startswith("AI: ") for r in res["recommendations"]))
        self.assertIn("Gemini", res["logs"][-1]["description"])

    def test_without_explainer(self):
        res = self.make(None).run()
        self.assertFalse(res["llmUsed"])


if __name__ == "__main__":
    unittest.main()
