"""
Synthetic data generator for crisis response ML models.
Generates realistic, domain-grounded training data with noise.
"""
import os
import numpy as np
import pandas as pd

np.random.seed(42)

DISASTER_TYPES = ["FLOOD", "CYCLONE", "EARTHQUAKE", "FIRE", "LANDSLIDE"]
SEVERITY_LEVELS = ["LOW", "MODERATE", "HIGH", "CRITICAL"]
ACCESS_LEVELS = ["GOOD", "LIMITED", "POOR", "CUT_OFF"]
RISK_LEVELS = ["LOW", "MEDIUM", "HIGH"]
VEHICLE_TYPES = ["AMBULANCE", "RESCUE_TEAM"]

SEVERITY_WEIGHTS = {"LOW": 5.0, "MODERATE": 12.0, "HIGH": 21.0, "CRITICAL": 30.0}
ACCESS_WEIGHTS = {"GOOD": 0.0, "LIMITED": 5.0, "POOR": 10.0, "CUT_OFF": 15.0}

def generate_risk_data(n_samples=3000):
    records = []
    for _ in range(n_samples):
        disaster = np.random.choice(DISASTER_TYPES)
        severity = np.random.choice(SEVERITY_LEVELS, p=[0.2, 0.35, 0.3, 0.15])
        pop = int(np.random.lognormal(mean=7.5, sigma=0.8)) # ~500 to ~20,000
        pop = max(200, min(pop, 50000))
        
        vuln_ratio = np.random.uniform(0.05, 0.40)
        vulnerable = int(pop * vuln_ratio)
        
        access = np.random.choice(ACCESS_LEVELS, p=[0.3, 0.35, 0.25, 0.1])
        dist_hosp = round(float(np.random.uniform(2.0, 45.0)), 1)
        avail_res = int(np.random.poisson(lam=4))
        
        # Ground truth score logic based on domain formula + noise
        sev_pts = SEVERITY_WEIGHTS[severity]
        pop_pts = 20.0 * min(1.0, np.log(1 + pop) / np.log(1 + 10000))
        vuln_pts = 25.0 * min(1.0, vuln_ratio / 0.30)
        acc_pts = ACCESS_WEIGHTS[access]
        fac_pts = 6.0 if dist_hosp > 20 else (3.0 if dist_hosp > 8 else 0.0)
        
        noise = np.random.normal(0, 2.5)
        raw_score = sev_pts + pop_pts + vuln_pts + acc_pts + fac_pts + noise
        score = max(5.0, min(round(raw_score, 2), 100.0))
        
        if score >= 75.0:
            p_class = "CRITICAL"
        elif score >= 55.0:
            p_class = "HIGH"
        elif score >= 35.0:
            p_class = "MEDIUM"
        else:
            p_class = "LOW"
            
        records.append({
            "disaster_type": disaster,
            "severity": severity,
            "population": pop,
            "vulnerable_ratio": round(vuln_ratio, 3),
            "road_accessibility": access,
            "distance_to_hospital": dist_hosp,
            "available_resources": avail_res,
            "priority_score": score,
            "priority_class": p_class
        })
    return pd.DataFrame(records)

def generate_demand_data(n_samples=3000):
    records = []
    for _ in range(n_samples):
        disaster = np.random.choice(DISASTER_TYPES)
        severity = np.random.choice(SEVERITY_LEVELS, p=[0.2, 0.35, 0.3, 0.15])
        pop = int(np.random.lognormal(mean=7.5, sigma=0.8))
        pop = max(200, min(pop, 50000))
        
        vuln_ratio = np.random.uniform(0.05, 0.40)
        vulnerable = int(pop * vuln_ratio)
        access = np.random.choice(ACCESS_LEVELS)
        
        med_req = int(max(vulnerable * 0.15, pop * 0.02) * np.random.uniform(0.8, 1.3))
        res_req = int(max(vulnerable * 0.10, pop * 0.015) * np.random.uniform(0.7, 1.4))
        
        # Demand calculation
        patients = max(med_req, int(vulnerable * 0.10), int(pop * 0.005))
        amb_needed = max(1, int(np.ceil(patients / 25.0)))
        rescue_needed = max(1 if res_req > 20 else 0, int(np.ceil(res_req / 40.0)))
        medical_units = int(patients / 5.0) + int(np.random.uniform(5, 20))
        
        # Add realistic noise
        amb_needed = max(1, amb_needed + int(np.random.choice([-1, 0, 1], p=[0.2, 0.6, 0.2])))
        rescue_needed = max(0, rescue_needed + int(np.random.choice([-1, 0, 1], p=[0.2, 0.6, 0.2])))
        medical_units = max(5, medical_units + int(np.random.normal(0, 5)))
        
        records.append({
            "disaster_type": disaster,
            "severity": severity,
            "population": pop,
            "vulnerable_population": vulnerable,
            "road_accessibility": access,
            "medical_requirement": med_req,
            "rescue_requirement": res_req,
            "demand_ambulances": amb_needed,
            "demand_rescue_teams": rescue_needed,
            "demand_supplies": medical_units
        })
    return pd.DataFrame(records)

def generate_response_time_data(n_samples=3000):
    records = []
    for _ in range(n_samples):
        distance = round(float(np.random.uniform(1.0, 80.0)), 2)
        access = np.random.choice(ACCESS_LEVELS, p=[0.4, 0.3, 0.2, 0.1])
        road_risk = np.random.choice(RISK_LEVELS, p=[0.5, 0.35, 0.15])
        severity = np.random.choice(SEVERITY_LEVELS)
        v_type = np.random.choice(VEHICLE_TYPES)
        
        # base speed: 45 km/h -> ~1.33 min/km
        base_mins = distance * 1.33
        
        # Risk & Access multipliers
        risk_mul = 1.0 if road_risk == "LOW" else (1.3 if road_risk == "MEDIUM" else 1.8)
        access_mul = 1.0 if access == "GOOD" else (1.25 if access == "LIMITED" else (1.6 if access == "POOR" else 2.2))
        
        # Ambulance vs Rescue Team caution
        veh_mul = 1.1 if v_type == "AMBULANCE" else 1.0
        
        dispatch_delay = float(np.random.uniform(3.0, 7.0))
        travel_time = (base_mins * risk_mul * access_mul * veh_mul) + dispatch_delay + np.random.normal(0, 2.0)
        travel_time = max(3.0, round(travel_time, 1))
        
        records.append({
            "distance_km": distance,
            "road_accessibility": access,
            "road_risk_level": road_risk,
            "severity": severity,
            "vehicle_type": v_type,
            "estimated_minutes": travel_time
        })
    return pd.DataFrame(records)

if __name__ == "__main__":
    out_dir = os.path.join(os.path.dirname(__file__), "..", "data")
    os.makedirs(out_dir, exist_ok=True)
    
    df_risk = generate_risk_data()
    df_risk.to_csv(os.path.join(out_dir, "risk_data.csv"), index=False)
    print(f"Generated risk data: {len(df_risk)} rows")
    
    df_demand = generate_demand_data()
    df_demand.to_csv(os.path.join(out_dir, "demand_data.csv"), index=False)
    print(f"Generated demand data: {len(df_demand)} rows")
    
    df_time = generate_response_time_data()
    df_time.to_csv(os.path.join(out_dir, "response_time_data.csv"), index=False)
    print(f"Generated response time data: {len(df_time)} rows")
