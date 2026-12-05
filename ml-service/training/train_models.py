"""
Training script for crisis response ML models.
Trains 3 models using scikit-learn pipelines and exports joblib artifacts + metrics.json.
"""
import os
import json
import joblib
import numpy as np
import pandas as pd
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import OneHotEncoder, StandardScaler
from sklearn.compose import ColumnTransformer
from sklearn.pipeline import Pipeline
from sklearn.ensemble import RandomForestRegressor, GradientBoostingRegressor
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score

from generate_data import generate_risk_data, generate_demand_data, generate_response_time_data

DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")
MODELS_DIR = os.path.join(os.path.dirname(__file__), "..", "models")

def train_risk_model():
    csv_path = os.path.join(DATA_DIR, "risk_data.csv")
    if not os.path.exists(csv_path):
        df = generate_risk_data()
        os.makedirs(DATA_DIR, exist_ok=True)
        df.to_csv(csv_path, index=False)
    else:
        df = pd.read_csv(csv_path)

    features = [
        "disaster_type", "severity", "population", "vulnerable_ratio",
        "road_accessibility", "distance_to_hospital", "available_resources"
    ]
    target = "priority_score"

    X = df[features]
    y = df[target]

    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

    cat_cols = ["disaster_type", "severity", "road_accessibility"]
    num_cols = ["population", "vulnerable_ratio", "distance_to_hospital", "available_resources"]

    preprocessor = ColumnTransformer(
        transformers=[
            ("cat", OneHotEncoder(handle_unknown="ignore"), cat_cols),
            ("num", StandardScaler(), num_cols)
        ]
    )

    model = Pipeline(steps=[
        ("preprocessor", preprocessor),
        ("regressor", RandomForestRegressor(n_estimators=100, max_depth=12, random_state=42, n_jobs=-1))
    ])

    model.fit(X_train, y_train)
    y_pred = model.predict(X_test)

    mae = float(mean_absolute_error(y_test, y_pred))
    rmse = float(np.sqrt(mean_squared_error(y_test, y_pred)))
    r2 = float(r2_score(y_test, y_pred))

    joblib.dump(model, os.path.join(MODELS_DIR, "risk_model.joblib"))
    print(f"Risk Model Trained -> MAE: {mae:.2f}, RMSE: {rmse:.2f}, R2: {r2:.4f}")
    return {"mae": round(mae, 3), "rmse": round(rmse, 3), "r2": round(r2, 4)}

def train_demand_model():
    csv_path = os.path.join(DATA_DIR, "demand_data.csv")
    if not os.path.exists(csv_path):
        df = generate_demand_data()
        os.makedirs(DATA_DIR, exist_ok=True)
        df.to_csv(csv_path, index=False)
    else:
        df = pd.read_csv(csv_path)

    features = [
        "disaster_type", "severity", "population", "vulnerable_population",
        "road_accessibility", "medical_requirement", "rescue_requirement"
    ]
    targets = ["demand_ambulances", "demand_rescue_teams", "demand_supplies"]

    X = df[features]
    y = df[targets]

    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

    cat_cols = ["disaster_type", "severity", "road_accessibility"]
    num_cols = ["population", "vulnerable_population", "medical_requirement", "rescue_requirement"]

    preprocessor = ColumnTransformer(
        transformers=[
            ("cat", OneHotEncoder(handle_unknown="ignore"), cat_cols),
            ("num", StandardScaler(), num_cols)
        ]
    )

    model = Pipeline(steps=[
        ("preprocessor", preprocessor),
        ("regressor", RandomForestRegressor(n_estimators=100, max_depth=12, random_state=42, n_jobs=-1))
    ])

    model.fit(X_train, y_train)
    y_pred = model.predict(X_test)

    r2 = float(r2_score(y_test, y_pred))
    mae = float(mean_absolute_error(y_test, y_pred))
    rmse = float(np.sqrt(mean_squared_error(y_test, y_pred)))

    joblib.dump(model, os.path.join(MODELS_DIR, "demand_model.joblib"))
    print(f"Demand Model Trained -> MAE: {mae:.2f}, RMSE: {rmse:.2f}, R2: {r2:.4f}")
    return {"mae": round(mae, 3), "rmse": round(rmse, 3), "r2": round(r2, 4)}

def train_response_time_model():
    csv_path = os.path.join(DATA_DIR, "response_time_data.csv")
    if not os.path.exists(csv_path):
        df = generate_response_time_data()
        os.makedirs(DATA_DIR, exist_ok=True)
        df.to_csv(csv_path, index=False)
    else:
        df = pd.read_csv(csv_path)

    features = [
        "distance_km", "road_accessibility", "road_risk_level", "severity", "vehicle_type"
    ]
    target = "estimated_minutes"

    X = df[features]
    y = df[target]

    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

    cat_cols = ["road_accessibility", "road_risk_level", "severity", "vehicle_type"]
    num_cols = ["distance_km"]

    preprocessor = ColumnTransformer(
        transformers=[
            ("cat", OneHotEncoder(handle_unknown="ignore"), cat_cols),
            ("num", StandardScaler(), num_cols)
        ]
    )

    model = Pipeline(steps=[
        ("preprocessor", preprocessor),
        ("regressor", GradientBoostingRegressor(n_estimators=100, learning_rate=0.1, max_depth=5, random_state=42))
    ])

    model.fit(X_train, y_train)
    y_pred = model.predict(X_test)

    mae = float(mean_absolute_error(y_test, y_pred))
    rmse = float(np.sqrt(mean_squared_error(y_test, y_pred)))
    r2 = float(r2_score(y_test, y_pred))

    joblib.dump(model, os.path.join(MODELS_DIR, "response_time_model.joblib"))
    print(f"Response Time Model Trained -> MAE: {mae:.2f}, RMSE: {rmse:.2f}, R2: {r2:.4f}")
    return {"mae": round(mae, 3), "rmse": round(rmse, 3), "r2": round(r2, 4)}

if __name__ == "__main__":
    os.makedirs(MODELS_DIR, exist_ok=True)
    metrics = {
        "dataset_type": "synthetic_domain_grounded",
        "models": {
            "risk_model": train_risk_model(),
            "demand_model": train_demand_model(),
            "response_time_model": train_response_time_model()
        }
    }
    with open(os.path.join(MODELS_DIR, "metrics.json"), "w") as f:
        json.dump(metrics, f, indent=2)
    print("All models successfully trained and exported!")
