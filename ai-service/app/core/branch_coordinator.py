"""Cross-Branch Coordinator: finds faculty and resource imbalances between branches.

Pure Python. Conventions for the recommendations it produces:
  branchId        = the branch the recommendation is FOR (the one in need)
  targetBranchId  = the OTHER branch involved (the one that can help / the source)

Faculty rule:  students-per-faculty ratio. A branch is overloaded when its ratio is at least 1.35x the network
               ratio (and at least 4). A donor has a ratio at most 0.8x the network ratio and 2+ faculty.
Resource rule: availability = available / quantity. A branch is under pressure at <= 20% available (quantity >= 2).
               A branch is idle-rich at >= 60% available. Equipment (PROJECTOR, COMPUTER, OTHER) can be transferred;
               rooms and labs cannot, so pressure on those is reported as an advisory.
"""
import math

AGENT = "BRANCH_COORDINATOR"
OVERLOAD_FACTOR, DONOR_FACTOR, MIN_OVERLOAD_RATIO = 1.35, 0.8, 4.0
PRESSURE_RATIO, IDLE_RATIO, RESERVE_RATIO, TARGET_RATIO, MAX_TRANSFER = 0.20, 0.60, 0.30, 0.30, 10
TRANSFERABLE = {"PROJECTOR", "COMPUTER", "OTHER"}


def faculty_recommendations(branches):
    total_s = sum(b["active_students"] for b in branches)
    total_f = sum(b["faculty_count"] for b in branches)
    if total_f == 0 or total_s == 0:
        return []
    network = total_s / total_f
    ratio = lambda b: (b["active_students"] / b["faculty_count"]) if b["faculty_count"] else math.inf
    needy = sorted([b for b in branches if b["active_students"] > 0 and ratio(b) >= OVERLOAD_FACTOR * network and ratio(b) >= MIN_OVERLOAD_RATIO],
                   key=lambda b: -ratio(b))
    donors = sorted([b for b in branches if b["faculty_count"] >= 2 and ratio(b) <= DONOR_FACTOR * network], key=ratio)
    recs, used = [], set()
    for n in needy:
        for d in donors:
            if d["id"] in used or d["id"] == n["id"]:
                continue
            donor_after = d["active_students"] / (d["faculty_count"] - 1)
            if donor_after > 1.2 * network:
                continue
            used.add(d["id"])
            r_now = ratio(n)
            r_after = n["active_students"] / (n["faculty_count"] + 1)
            r_txt = "no faculty" if r_now == math.inf else f"{r_now:.1f} students per faculty"
            recs.append({
                "agentName": AGENT, "recommendationType": "FACULTY_REALLOCATION",
                "title": f"Share a faculty member: {d['name']} to {n['name']}",
                "details": (f"{n['name']} has {r_txt} (network average {network:.1f}). {d['name']} has {ratio(d):.1f}. "
                            f"Temporarily assigning one faculty member would move {n['name']} to {r_after:.1f} and keep {d['name']} at {donor_after:.1f}."),
                "priority": "HIGH" if ratio(n) >= 1.75 * network else "MEDIUM",
                "branchId": n["id"], "targetBranchId": d["id"], "studentId": None,
                "actionType": "NONE", "actionPayload": None,
                "evidence": {"networkRatio": round(network, 2), "needyBranch": n["name"], "needyStudents": n["active_students"], "needyFaculty": n["faculty_count"],
                             "donorBranch": d["name"], "donorStudents": d["active_students"], "donorFaculty": d["faculty_count"],
                             "needyRatioAfter": round(r_after, 2), "donorRatioAfter": round(donor_after, 2)},
                "dedupeKey": f"BC:FAC:{n['id']}:{d['id']}",
            })
            break
    return recs


def resource_recommendations(branches, resources):
    names = {b["id"]: b["name"] for b in branches}
    avail = lambda r: r["available_quantity"] / r["quantity"] if r["quantity"] else 1.0
    recs = []
    pressured = sorted([r for r in resources if r["quantity"] >= 2 and avail(r) <= PRESSURE_RATIO and r["branch_id"] in names],
                       key=lambda r: (avail(r), r["branch_id"]))
    for r in pressured:
        donors = [d for d in resources if d["branch_id"] != r["branch_id"] and d["resource_type"] == r["resource_type"]
                  and d["name"] == r["name"] and d["branch_id"] in names and d["quantity"] >= 1 and avail(d) >= IDLE_RATIO]
        pct = round(avail(r) * 100)
        if r["resource_type"] in TRANSFERABLE:
            scored = []
            for d in donors:
                spare = d["available_quantity"] - math.ceil(RESERVE_RATIO * d["quantity"])
                if spare >= 1:
                    scored.append((spare, d))
            if not scored:
                continue
            spare, donor = max(scored, key=lambda t: (t[0], -t[1]["branch_id"]))
            need = max(1, math.ceil(TARGET_RATIO * r["quantity"]) - r["available_quantity"])
            qty = min(spare, need, MAX_TRANSFER)
            recs.append({
                "agentName": AGENT, "recommendationType": "RESOURCE_TRANSFER",
                "title": f"Move {qty} x {r['name']} from {names[donor['branch_id']]} to {names[r['branch_id']]}",
                "details": (f"{names[r['branch_id']]} has only {r['available_quantity']} of {r['quantity']} {r['name']} available ({pct}%), "
                            f"while {names[donor['branch_id']]} has {donor['available_quantity']} of {donor['quantity']} free. "
                            f"Transferring {qty} keeps a reserve at the source branch."),
                "priority": "HIGH" if r["available_quantity"] == 0 else "MEDIUM",
                "branchId": r["branch_id"], "targetBranchId": donor["branch_id"], "studentId": None,
                "actionType": "TRANSFER_RESOURCE",
                "actionPayload": {"resourceId": donor["id"], "toBranchId": r["branch_id"], "quantity": qty},
                "evidence": {"resource": r["name"], "type": r["resource_type"], "receiverAvailable": r["available_quantity"], "receiverQuantity": r["quantity"],
                             "donorAvailable": donor["available_quantity"], "donorQuantity": donor["quantity"], "quantityToMove": qty},
                "dedupeKey": f"BC:XFER:{r['resource_type']}:{r['name']}:{r['branch_id']}",
            })
        else:
            idle = sorted(donors, key=lambda d: -d["available_quantity"])[:2]
            hint = ("; ".join(f"{names[d['branch_id']]} has {d['available_quantity']} of {d['quantity']} free" for d in idle)) or "no branch currently has idle capacity"
            recs.append({
                "agentName": AGENT, "recommendationType": "RESOURCE_PRESSURE",
                "title": f"{names[r['branch_id']]}: {r['name']} capacity under pressure",
                "details": (f"Only {r['available_quantity']} of {r['quantity']} {r['name']} are available ({pct}%). "
                            f"Rooms and labs cannot be moved, so consider extra batch timings or overflow scheduling. Idle capacity elsewhere: {hint}."),
                "priority": "HIGH" if r["available_quantity"] == 0 else "MEDIUM",
                "branchId": r["branch_id"], "targetBranchId": idle[0]["branch_id"] if idle else None, "studentId": None,
                "actionType": "NONE", "actionPayload": None,
                "evidence": {"resource": r["name"], "type": r["resource_type"], "available": r["available_quantity"], "quantity": r["quantity"],
                             "idleElsewhere": [{"branch": names[d["branch_id"]], "available": d["available_quantity"], "quantity": d["quantity"]} for d in idle]},
                "dedupeKey": f"BC:PRESS:{r['resource_type']}:{r['name']}:{r['branch_id']}",
            })
    return recs


def analyze(branches, resources):
    """branches: [{id,name,active_students,faculty_count}], resources: [{id,branch_id,resource_type,name,quantity,available_quantity}].
    Returns (recommendations, logs)."""
    fac = faculty_recommendations(branches)
    res = resource_recommendations(branches, resources)
    logs = [{"agentName": AGENT, "activityType": "ANALYSIS_COMPLETED", "branchId": None,
             "description": f"Compared {len(branches)} branches and {len(resources)} resource records: {len(fac)} faculty and {len(res)} resource recommendations"}]
    return fac + res, logs
