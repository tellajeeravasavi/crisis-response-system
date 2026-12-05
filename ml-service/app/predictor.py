import os
import json
import joblib
import pandas as pd
from typing import Dict, Any, Optional

MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")

class Predictor:
    def __init__(self):
        self.risk_model = None
        self.demand_model = None
        self.response_time_model = None
        self.metrics: Dict[str, Any] = {}
        self.load_models()

    def load_models(self):
        risk_path = os.path.join(MODELS_DIR, "risk_model.joblib")
        demand_path = os.path.join(MODELS_DIR, "demand_model.joblib")
        time_path = os.path.join(MODELS_DIR, "response_time_model.joblib")
        metrics_path = os.path.join(MODELS_DIR, "metrics.json")

        if os.path.exists(risk_path):
            self.risk_model = joblib.load(risk_path)
        if os.path.exists(demand_path):
            self.demand_model = joblib.load(demand_path)
        if os.path.exists(time_path):
            self.response_time_model = joblib.load(time_path)
        if os.path.exists(metrics_path):
            with open(metrics_path, "r") as f:
                self.metrics = json.load(f)

    def predict_risk(self, data: Dict[str, Any]) -> Dict[str, Any]:
        if self.risk_model is None:
            # Domain rule fallback
            sev = {"LOW": 5.0, "MODERATE": 12.0, "HIGH": 21.0, "CRITICAL": 30.0}.get(data.get("severity", "HIGH"), 15.0)
            score = min(100.0, max(5.0, sev + 25.0 * data.get("vulnerable_ratio", 0.15) + 20.0))
            p_class = "CRITICAL" if score >= 75 else ("HIGH" if score >= 55 else ("MEDIUM" if score >= 35 else "LOW"))
            return {"priority_score": round(score, 2), "priority_class": p_class, "is_fallback": True}

        df = pd.DataFrame([data])
        pred_score = float(self.risk_model.predict(df)[0])
        score = max(0.0, min(100.0, round(pred_score, 2)))
        
        if score >= 75.0:
            p_class = "CRITICAL"
        elif score >= 55.0:
            p_class = "HIGH"
        elif score >= 35.0:
            p_class = "MEDIUM"
        else:
            p_class = "LOW"
            
        return {"priority_score": score, "priority_class": p_class, "is_fallback": False}

    def predict_demand(self, data: Dict[str, Any]) -> Dict[str, Any]:
        if self.demand_model is None:
            pop = data.get("population", 1000)
            vuln = data.get("vulnerable_population", 150)
            amb = max(1, int(vuln / 25))
            teams = max(1, int(vuln / 40))
            supplies = int(vuln / 5) + 20
            return {
                "demand_ambulances": amb,
                "demand_rescue_teams": teams,
                "demand_supplies": supplies,
                "is_fallback": True
            }

        df = pd.DataFrame([data])
        preds = self.demand_model.predict(df)[0]
        return {
            "demand_ambulances": max(1, int(round(preds[0]))),
            "demand_rescue_teams": max(0, int(round(preds[1]))),
            "demand_supplies": max(5, int(round(preds[2]))),
            "is_fallback": False
        }

    def predict_response_time(self, data: Dict[str, Any]) -> Dict[str, Any]:
        if self.response_time_model is None:
            dist = data.get("distance_km", 10.0)
            return {"estimated_minutes": round(dist * 1.5 + 5.0, 1), "is_fallback": True}

        df = pd.DataFrame([data])
        time_pred = float(self.response_time_model.predict(df)[0])
        return {"estimated_minutes": max(3.0, round(time_pred, 1)), "is_fallback": False}

predictor = Predictor()
