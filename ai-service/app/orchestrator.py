"""Central AI orchestrator built on LangGraph.

Graph:  plan -> (student_guardian) -> (branch_coordinator) -> finalize
The plan node decides which specialised agents run; each agent node reads data through the read-only tools and returns
recommendations plus activity-log entries; finalize adds optional LLM explanations and the closing log entry.
If the langgraph package is not installed, the same node functions run sequentially (a warning is logged)."""
import logging
import operator
import uuid
from datetime import date
from typing import Annotated, TypedDict

from .core import branch_coordinator, student_guardian

log = logging.getLogger("edusynapse.orchestrator")
ORCH = "ORCHESTRATOR"
VALID_AGENTS = (student_guardian.AGENT, branch_coordinator.AGENT)
PRIORITY_ORDER = {"HIGH": 0, "MEDIUM": 1, "LOW": 2}


class RunState(TypedDict, total=False):
    run_id: str
    requested: list
    recommendations: Annotated[list, operator.add]
    logs: Annotated[list, operator.add]
    llm_used: bool


def _after_plan(state):
    return "student_guardian" if student_guardian.AGENT in state["requested"] else _after_student(state)


def _after_student(state):
    return "branch_coordinator" if branch_coordinator.AGENT in state["requested"] else "finalize"


class Orchestrator:
    def __init__(self, tools, explainer, today_fn=date.today):
        self.tools, self.explainer, self.today_fn = tools, explainer, today_fn
        self.graph = self._build_graph()

    @property
    def engine(self):
        return "langgraph" if self.graph is not None else "sequential"

    # ---- nodes ----
    def plan(self, state):
        requested = [a for a in dict.fromkeys(state.get("requested") or VALID_AGENTS)]
        bad = [a for a in requested if a not in VALID_AGENTS]
        if bad:
            raise ValueError(f"Unknown agent(s): {', '.join(bad)}. Valid: {', '.join(VALID_AGENTS)}")
        return {"requested": requested, "logs": [{"agentName": ORCH, "activityType": "RUN_STARTED", "branchId": None,
                                                   "description": f"Run {state['run_id']} started with agents: {', '.join(requested)}"}]}

    def student_guardian(self, state):
        recs, logs = student_guardian.analyze(self.tools.active_students(self.today_fn()), self.today_fn())
        return {"recommendations": recs, "logs": logs}

    def branch_coordinator(self, state):
        recs, logs = branch_coordinator.analyze(self.tools.branches(), self.tools.resources())
        return {"recommendations": recs, "logs": logs}

    def finalize(self, state):
        used = self.explainer.explain(state["recommendations"]) if self.explainer else False
        n = len(state["recommendations"])
        note = " Explanations written by Gemini." if used else ""
        return {"llm_used": used, "logs": [{"agentName": ORCH, "activityType": "RUN_COMPLETED", "branchId": None,
                                            "description": f"Run {state['run_id']} completed: {n} recommendation(s) proposed.{note}"}]}

    # ---- wiring ----
    def _build_graph(self):
        try:
            from langgraph.graph import END, START, StateGraph
        except ImportError:
            log.warning("langgraph is not installed: running agents sequentially. Run 'pip install -r requirements.txt'.")
            return None
        g = StateGraph(RunState)
        g.add_node("plan", self.plan)
        g.add_node("student_guardian", self.student_guardian)
        g.add_node("branch_coordinator", self.branch_coordinator)
        g.add_node("finalize", self.finalize)
        g.add_edge(START, "plan")
        targets = {"student_guardian": "student_guardian", "branch_coordinator": "branch_coordinator", "finalize": "finalize"}
        g.add_conditional_edges("plan", _after_plan, targets)
        g.add_conditional_edges("student_guardian", _after_student, targets)
        g.add_edge("branch_coordinator", "finalize")
        g.add_edge("finalize", END)
        return g.compile()

    def _run_sequential(self, state):
        def merge(update):
            for k, v in update.items():
                state[k] = state[k] + v if k in ("recommendations", "logs") else v
        merge(self.plan(state))
        if student_guardian.AGENT in state["requested"]:
            merge(self.student_guardian(state))
        if branch_coordinator.AGENT in state["requested"]:
            merge(self.branch_coordinator(state))
        merge(self.finalize(state))
        return state

    def run(self, agents=None):
        state = {"run_id": uuid.uuid4().hex[:12], "requested": list(agents) if agents else [], "recommendations": [], "logs": [], "llm_used": False}
        final = self.graph.invoke(state) if self.graph is not None else self._run_sequential(state)
        recs = sorted(final["recommendations"], key=lambda r: (PRIORITY_ORDER.get(r["priority"], 9), r["agentName"]))
        return {"runId": final["run_id"], "recommendations": recs, "logs": final["logs"], "llmUsed": bool(final.get("llm_used")), "engine": self.engine}
