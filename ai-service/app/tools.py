"""Read-only data tools the agents use. Agents never write to the database: they only propose.
Approval and execution happen in the Spring Boot backend, which owns all writes."""
from datetime import date, timedelta

import pymysql

ATTENDANCE_DAYS = 28
SCORE_DAYS = 180


class DbTools:
    def __init__(self, settings):
        self.s = settings

    def _query(self, sql, params=()):
        conn = pymysql.connect(host=self.s.db_host, port=self.s.db_port, user=self.s.db_user, password=self.s.db_password,
                               database=self.s.db_name, cursorclass=pymysql.cursors.DictCursor,
                               connect_timeout=5, read_timeout=30, autocommit=True)
        try:
            with conn.cursor() as cur:
                cur.execute(sql, params)
                return list(cur.fetchall())
        finally:
            conn.close()

    def active_students(self, today=None):
        today = today or date.today()
        students = {r["id"]: {**r, "attendance": [], "scores": []} for r in self._query(
            "SELECT id, enrollment_no, branch_id FROM students WHERE status = 'ACTIVE'")}
        for r in self._query("SELECT student_id, attendance_date, status FROM attendance WHERE attendance_date >= %s",
                             (today - timedelta(days=ATTENDANCE_DAYS),)):
            if r["student_id"] in students:
                students[r["student_id"]]["attendance"].append({"date": r["attendance_date"], "status": r["status"]})
        for r in self._query("SELECT student_id, assessed_on, score, max_score FROM assessments "
                             "WHERE score IS NOT NULL AND max_score > 0 AND assessed_on IS NOT NULL AND assessed_on >= %s",
                             (today - timedelta(days=SCORE_DAYS),)):
            if r["student_id"] in students:
                students[r["student_id"]]["scores"].append({"date": r["assessed_on"], "percent": float(r["score"]) * 100.0 / float(r["max_score"])})
        return list(students.values())

    def branches(self):
        return [{"id": r["id"], "name": r["name"], "active_students": int(r["active_students"]), "faculty_count": int(r["faculty_count"])}
                for r in self._query(
                    "SELECT b.id, b.name, "
                    "(SELECT COUNT(*) FROM students s WHERE s.branch_id = b.id AND s.status = 'ACTIVE') AS active_students, "
                    "(SELECT COUNT(*) FROM faculty f WHERE f.branch_id = b.id AND f.status = 'ACTIVE') AS faculty_count "
                    "FROM branches b WHERE b.status = 'ACTIVE'")]

    def resources(self):
        return [{"id": r["id"], "branch_id": r["branch_id"], "resource_type": r["resource_type"], "name": r["name"],
                 "quantity": int(r["quantity"]), "available_quantity": int(r["available_quantity"])}
                for r in self._query("SELECT id, branch_id, resource_type, name, quantity, available_quantity FROM resources WHERE status = 'AVAILABLE'")]
