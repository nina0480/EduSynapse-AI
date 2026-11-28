import hmac
import logging

import pymysql
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel

from .config import load_settings
from .llm import Explainer
from .orchestrator import Orchestrator
from .tools import DbTools

logging.basicConfig(level=logging.INFO)
log = logging.getLogger("edusynapse.api")
settings = load_settings()          # fails fast if AI_SERVICE_API_KEY is missing
orchestrator = Orchestrator(DbTools(settings), Explainer(settings.gemini_key, settings.gemini_model, settings.gemini_max))
app = FastAPI(title="EduSynapse AI Service", version="0.2.0")


class AnalyzeRequest(BaseModel):
    agents: list[str] | None = None


def _check_key(provided: str):
    if not hmac.compare_digest(provided.encode(), settings.api_key.encode()):
        raise HTTPException(status_code=401, detail="Invalid API key")


@app.get("/health")
def health():
    return {"status": "ok", "orchestrator": orchestrator.engine, "geminiEnabled": orchestrator.explainer.enabled}


@app.post("/analyze")
def analyze(req: AnalyzeRequest, x_api_key: str = Header(default="")):
    _check_key(x_api_key)
    try:
        return orchestrator.run(req.agents)
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))
    except pymysql.MySQLError as e:
        log.error("Database error: %s", e)
        raise HTTPException(status_code=503, detail="AI service cannot reach the database")
    except Exception:
        log.exception("Analysis failed")
        raise HTTPException(status_code=500, detail="Analysis failed; see AI service log")
