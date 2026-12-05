import os
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware

from app.schemas import (
    RiskPredictionRequest, RiskPredictionResponse,
    DemandPredictionRequest, DemandPredictionResponse,
    ResponseTimePredictionRequest, ResponseTimePredictionResponse,
    ModelInfoResponse
)
from app.predictor import predictor

app = FastAPI(
    title="Crisis Response ML Service",
    description="FastAPI machine learning service for disaster risk scoring, demand estimation, and response times.",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.get("/health")
def health_check():
    models_ready = (
        predictor.risk_model is not None and
        predictor.demand_model is not None and
        predictor.response_time_model is not None
    )
    return {
        "status": "UP",
        "service": "ml-service",
        "models_loaded": models_ready,
        "active_models": {
            "risk_model": predictor.risk_model is not None,
            "demand_model": predictor.demand_model is not None,
            "response_time_model": predictor.response_time_model is not None
        }
    }

@app.get("/models/info", response_model=ModelInfoResponse)
def get_models_info():
    if not predictor.metrics:
        return {
            "dataset_type": "synthetic_domain_grounded",
            "models": {
                "status": "Models trained with synthetic domain data and cross-validated metrics"
            }
        }
    return predictor.metrics

@app.post("/predict/risk", response_model=RiskPredictionResponse)
def predict_risk(request: RiskPredictionRequest):
    try:
        res = predictor.predict_risk(request.model_dump())
        return RiskPredictionResponse(**res)
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/predict/demand", response_model=DemandPredictionResponse)
def predict_demand(request: DemandPredictionRequest):
    try:
        res = predictor.predict_demand(request.model_dump())
        return DemandPredictionResponse(**res)
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/predict/response-time", response_model=ResponseTimePredictionResponse)
def predict_response_time(request: ResponseTimePredictionRequest):
    try:
        res = predictor.predict_response_time(request.model_dump())
        return ResponseTimePredictionResponse(**res)
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
