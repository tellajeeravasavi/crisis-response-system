import pytest
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "UP"
    assert data["service"] == "ml-service"

def test_models_info():
    response = client.get("/models/info")
    assert response.status_code == 200
    data = response.json()
    assert "dataset_type" in data

def test_predict_risk():
    payload = {
        "disaster_type": "FLOOD",
        "severity": "HIGH",
        "population": 4500,
        "vulnerable_ratio": 0.22,
        "road_accessibility": "POOR",
        "distance_to_hospital": 15.0,
        "available_resources": 2
    }
    response = client.post("/predict/risk", json=payload)
    assert response.status_code == 200
    data = response.json()
    assert "priority_score" in data
    assert 0.0 <= data["priority_score"] <= 100.0
    assert data["priority_class"] in ["LOW", "MEDIUM", "HIGH", "CRITICAL"]

def test_predict_demand():
    payload = {
        "disaster_type": "FLOOD",
        "severity": "CRITICAL",
        "population": 6000,
        "vulnerable_population": 1200,
        "road_accessibility": "CUT_OFF",
        "medical_requirement": 150,
        "rescue_requirement": 100
    }
    response = client.post("/predict/demand", json=payload)
    assert response.status_code == 200
    data = response.json()
    assert data["demand_ambulances"] >= 1
    assert data["demand_rescue_teams"] >= 0
    assert data["demand_supplies"] >= 5

def test_predict_response_time():
    payload = {
        "distance_km": 25.5,
        "road_accessibility": "LIMITED",
        "road_risk_level": "MEDIUM",
        "severity": "HIGH",
        "vehicle_type": "AMBULANCE"
    }
    response = client.post("/predict/response-time", json=payload)
    assert response.status_code == 200
    data = response.json()
    assert data["estimated_minutes"] > 0
