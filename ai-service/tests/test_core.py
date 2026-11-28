import unittest
from datetime import date, timedelta
from app.core import student_guardian as sg, branch_coordinator as bc

TODAY = date(2026, 11, 20)


def att(pattern_recent, pattern_earlier):
    """Builds 28 days of attendance: days 0-13 use pattern_recent, days 14-27 use pattern_earlier (cycled)."""
    out = []
    for d in range(28):
        pat = pattern_recent if d < 14 else pattern_earlier
        out.append({"date": TODAY - timedelta(days=d), "status": pat[d % len(pat)]})
    return out


def scores(vals):
    n = len(vals)
    return [{"date": TODAY - timedelta(days=(n - i) * 20), "percent": v} for i, v in enumerate(vals)]


def student(i, attendance, sc, branch=1):
    return {"id": i, "enrollment_no": f"STU{i:04d}", "branch_id": branch, "attendance": attendance, "scores": sc}


GOOD = ["PRESENT"] * 9 + ["LATE"]
POOR = ["PRESENT", "ABSENT", "ABSENT", "PRESENT", "ABSENT"]        # 40% attended


class StudentGuardianTests(unittest.TestCase):
    def test_attendance_pct_ignores_excused(self):
        recs = [{"status": s} for s in ["PRESENT"] * 6 + ["ABSENT"] * 2 + ["EXCUSED"] * 2]
        self.assertEqual(sg.attendance_pct(recs), 75.0)

    def test_attendance_pct_needs_enough_data(self):
        self.assertIsNone(sg.attendance_pct([{"status": "PRESENT"}] * 4))

    def test_strong_student_not_flagged(self):
        recs, logs = sg.analyze([student(1, att(GOOD, GOOD), scores([88, 91, 85, 90]))], TODAY)
        self.assertEqual(recs, [])
        self.assertIn("Analysed 1 active students: 0 high-risk, 0 early-warning", logs[0]["description"])

    def test_at_risk_student_is_high(self):
        recs, _ = sg.analyze([student(2, att(POOR, POOR), scores([35, 40, 30, 38]))], TODAY)
        self.assertEqual(len(recs), 1)
        r = recs[0]
        self.assertEqual(r["priority"], "HIGH")
        self.assertEqual(r["recommendationType"], "STUDENT_SUPPORT")
        self.assertEqual(r["studentId"], 2)
        self.assertEqual(r["dedupeKey"], "SSG:2")
        self.assertGreaterEqual(r["evidence"]["riskScore"], 60)
        self.assertIn("Combined plan", r["details"])

    def test_declining_student_gets_early_warning(self):
        # Good overall scores, but a sharp drop and falling recent attendance.
        recent = ["PRESENT", "ABSENT", "PRESENT", "ABSENT", "PRESENT"]   # 60%
        recs, _ = sg.analyze([student(3, att(recent, GOOD), scores([86, 78, 62, 44]))], TODAY)
        self.assertEqual(len(recs), 1)
        self.assertEqual(recs[0]["priority"], "MEDIUM")
        self.assertGreater(recs[0]["evidence"]["scoreDeclinePoints"], 20)

    def test_no_data_is_skipped(self):
        recs, logs = sg.analyze([student(4, [], [])], TODAY)
        self.assertEqual(recs, [])
        self.assertIn("Analysed 0", logs[0]["description"])

    def test_sorted_by_risk(self):
        s1 = student(5, att(POOR, POOR), scores([20, 25, 22, 24]))
        s2 = student(6, att(POOR, POOR), scores([45, 45, 45, 45]))
        recs, _ = sg.analyze([s2, s1], TODAY)
        self.assertEqual([r["studentId"] for r in recs][0], 5)


BRANCHES = [  # same shape as the sample data
    {"id": 1, "name": "Chennai", "active_students": 12, "faculty_count": 2},
    {"id": 2, "name": "Bengaluru", "active_students": 9, "faculty_count": 3},
    {"id": 3, "name": "Hyderabad", "active_students": 8, "faculty_count": 2},
    {"id": 4, "name": "Coimbatore", "active_students": 5, "faculty_count": 3},
    {"id": 5, "name": "Trichy", "active_students": 4, "faculty_count": 2},
]


def R(i, b, t, n, q, a):
    return {"id": i, "branch_id": b, "resource_type": t, "name": n, "quantity": q, "available_quantity": a}


RESOURCES = [
    R(1, 1, "CLASSROOM", "Smart Classroom", 8, 1), R(2, 1, "LAB", "Computer Lab", 4, 0), R(3, 1, "PROJECTOR", "Projector", 6, 1), R(4, 1, "COMPUTER", "Desktop Computer", 60, 8),
    R(5, 2, "CLASSROOM", "Smart Classroom", 7, 3), R(6, 2, "LAB", "Computer Lab", 4, 1), R(7, 2, "PROJECTOR", "Projector", 5, 2), R(8, 2, "COMPUTER", "Desktop Computer", 50, 12),
    R(13, 4, "CLASSROOM", "Smart Classroom", 4, 3), R(14, 4, "LAB", "Computer Lab", 3, 3), R(15, 4, "PROJECTOR", "Projector", 3, 3), R(16, 4, "COMPUTER", "Desktop Computer", 30, 24),
    R(17, 5, "CLASSROOM", "Smart Classroom", 3, 2), R(18, 5, "LAB", "Computer Lab", 2, 2), R(19, 5, "PROJECTOR", "Projector", 3, 2), R(20, 5, "COMPUTER", "Desktop Computer", 20, 14),
]


class BranchCoordinatorTests(unittest.TestCase):
    def test_faculty_overload_detected(self):
        recs = bc.faculty_recommendations(BRANCHES)
        self.assertEqual(len(recs), 1)
        r = recs[0]
        self.assertEqual((r["branchId"], r["targetBranchId"]), (1, 4))       # Chennai needs help, Coimbatore donates
        self.assertEqual(r["priority"], "HIGH")
        self.assertEqual(r["actionType"], "NONE")

    def test_balanced_network_has_no_faculty_recommendation(self):
        balanced = [{"id": i, "name": f"B{i}", "active_students": 6, "faculty_count": 2} for i in range(1, 4)]
        self.assertEqual(bc.faculty_recommendations(balanced), [])

    def test_donor_must_keep_two_faculty_minimum(self):
        b = [{"id": 1, "name": "A", "active_students": 20, "faculty_count": 2},
             {"id": 2, "name": "B", "active_students": 1, "faculty_count": 1}]
        self.assertEqual(bc.faculty_recommendations(b), [])

    def test_resource_transfers(self):
        recs = bc.resource_recommendations(BRANCHES, RESOURCES)
        xfers = {r["evidence"]["resource"]: r for r in recs if r["recommendationType"] == "RESOURCE_TRANSFER"}
        self.assertEqual(set(xfers), {"Projector", "Desktop Computer"})
        p = xfers["Projector"]["actionPayload"]
        self.assertEqual((p["resourceId"], p["toBranchId"], p["quantity"]), (15, 1, 1))       # from Coimbatore's projectors
        c = xfers["Desktop Computer"]["actionPayload"]
        self.assertEqual((c["resourceId"], c["toBranchId"], c["quantity"]), (16, 1, 10))      # capped at 10
        for r in xfers.values():
            self.assertEqual(r["actionType"], "TRANSFER_RESOURCE")

    def test_transfer_never_drains_the_donor(self):
        recs = bc.resource_recommendations(BRANCHES, RESOURCES)
        donors = {15: 3, 16: 30}   # id -> quantity
        avail = {15: 3, 16: 24}
        import math
        for r in recs:
            if r["recommendationType"] == "RESOURCE_TRANSFER":
                p = r["actionPayload"]
                self.assertGreaterEqual(avail[p["resourceId"]] - p["quantity"], math.ceil(0.3 * donors[p["resourceId"]]))

    def test_rooms_and_labs_are_advisory_only(self):
        recs = bc.resource_recommendations(BRANCHES, RESOURCES)
        adv = [r for r in recs if r["recommendationType"] == "RESOURCE_PRESSURE"]
        self.assertEqual({r["evidence"]["resource"] for r in adv}, {"Smart Classroom", "Computer Lab"})
        for r in adv:
            self.assertEqual(r["actionType"], "NONE")
            self.assertIsNone(r["actionPayload"])
        lab = next(r for r in adv if r["evidence"]["resource"] == "Computer Lab")
        self.assertEqual(lab["priority"], "HIGH")          # 0 labs available

    def test_no_recommendation_when_no_donor(self):
        res = [R(1, 1, "PROJECTOR", "Projector", 6, 1), R(2, 2, "PROJECTOR", "Projector", 6, 2)]
        self.assertEqual(bc.resource_recommendations(BRANCHES, res), [])

    def test_dedupe_keys_unique(self):
        recs, _ = bc.analyze(BRANCHES, RESOURCES)
        keys = [r["dedupeKey"] for r in recs]
        self.assertEqual(len(keys), len(set(keys)))


if __name__ == "__main__":
    unittest.main()
