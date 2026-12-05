from typing import Literal, Dict, Any
from pydantic import BaseModel, Field

DisasterType = Literal["FLOOD", "CYCLONE", "EARTHQUAKE", "FIRE", "LANDSLIDE"]
SeverityLevel = Literal["LOW", "MODERATE", "HIGH", "CRITICAL"]
AccessLevel = Literal["GOOD", "LIMITED", "POOR", "CUT_OFF"]
RiskLevel = Literal["LOW", "MEDIUM", "HIGH"]
VehicleType = Literal["AMBULANCE", "RESCUE_TEAM"]

class RiskPredictionRequest(BaseModel):
    disaster_type: DisasterType = "FLOOD"
    severity: SeverityLevel = "HIGH"
    population: int = Field(gt=0, description="Exposed population count")
    vulnerable_ratio: float = Field(ge=0.0, le=1.0, description="Fraction of vulnerable people")
    road_accessibility: AccessLevel = "POOR"
    distance_to_hospital: float = Field(ge=0.0, description="Distance in km to nearest operational hospital")
    available_resources: int = Field(ge=0, default=2, description="Count of immediately available local resources")

class RiskPredictionResponse(BaseModel):
    priority_score: float
    priority_class: Literal["LOW", "MEDIUM", "HIGH", "CRITICAL"]
    model_version: str = "1.0.0"
    is_fallback: bool = False

class DemandPredictionRequest(BaseModel):
    disaster_type: DisasterType = "FLOOD"
    severity: SeverityLevel = "HIGH"
    population: int = Field(gt=0)
    vulnerable_population: int = Field(ge=0)
    road_accessibility: AccessLevel = "POOR"
    medical_requirement: int = Field(ge=0, default=50)
    rescue_requirement: int = Field(ge=0, default=30)

class DemandPredictionResponse(BaseModel):
    demand_ambulances: int
    demand_rescue_teams: int
    demand_supplies: int
    model_version: str = "1.0.0"
    is_fallback: bool = False

class ResponseTimePredictionRequest(BaseModel):
    distance_km: float = Field(gt=0.0)
    road_accessibility: AccessLevel = "POOR"
    road_risk_level: RiskLevel = "MEDIUM"
    severity: SeverityLevel = "HIGH"
    vehicle_type: VehicleType = "AMBULANCE"

class ResponseTimePredictionResponse(BaseModel):
    estimated_minutes: float
    model_version: str = "1.0.0"
    is_fallback: bool = False

class ModelInfoResponse(BaseModel):
    dataset_type: str
    models: Dict[str, Any]
