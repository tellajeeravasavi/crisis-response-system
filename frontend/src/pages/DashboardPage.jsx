import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { dashboardApi, networkApi, aiApi } from '../api';
import { StatusBadge, SeverityBadge } from '../components/StatusBadge';
import { NetworkMap } from '../components/NetworkMap';

export const DashboardPage = () => {
  const [summary, setSummary] = useState(null);
  const [network, setNetwork] = useState({ nodes: [], roads: [] });
  const [mlStatus, setMlStatus] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    try {
      const [sumRes, netRes, mlRes] = await Promise.allSettled([
        dashboardApi.summary(),
        networkApi.getNetwork(),
        aiApi.mlStatus()
      ]);

      if (sumRes.status === 'fulfilled') setSummary(sumRes.value.data);
      if (netRes.status === 'fulfilled') setNetwork(netRes.value.data);
      if (mlRes.status === 'fulfilled') setMlStatus(mlRes.value.data);
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return <div style={{ padding: '28px', color: 'var(--text-muted)' }}>Loading operational dashboard...</div>;
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Disaster Operations Command</h1>
          <p className="page-subtitle">Real-time situational awareness, resource status, and road network</p>
        </div>
        <div style={{ display: 'flex', gap: '10px' }}>
          <Link to="/plans" className="btn btn-primary">
            📋 Response Plans
          </Link>
          <Link to="/simulations" className="btn btn-secondary">
            🧪 What-If Simulation
          </Link>
        </div>
      </div>

      {/* Top Metric Cards */}
      <div className="grid-cols-4" style={{ marginBottom: '24px' }}>
        <div className="card" style={{ padding: '18px', borderLeft: '4px solid #ef4444' }}>
          <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', fontWeight: '600' }}>ACTIVE INCIDENTS</div>
          <div style={{ fontSize: '2rem', fontWeight: '800', color: '#fff', marginTop: '4px' }}>
            {summary ? summary.activeIncidents : 0}
          </div>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '4px' }}>
            {summary ? summary.criticalZones : 0} Critical Zones identified
          </div>
        </div>

        <div className="card" style={{ padding: '18px', borderLeft: '4px solid #3b82f6' }}>
          <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', fontWeight: '600' }}>AVAILABLE AMBULANCES</div>
          <div style={{ fontSize: '2rem', fontWeight: '800', color: '#fff', marginTop: '4px' }}>
            {summary ? `${summary.availableAmbulances} / ${summary.totalAmbulances}` : '-'}
          </div>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '4px' }}>
            Ready for instant dispatch
          </div>
        </div>

        <div className="card" style={{ padding: '18px', borderLeft: '4px solid #10b981' }}>
          <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', fontWeight: '600' }}>RESCUE TEAMS</div>
          <div style={{ fontSize: '2rem', fontWeight: '800', color: '#fff', marginTop: '4px' }}>
            {summary ? `${summary.availableRescueTeams} / ${summary.totalRescueTeams}` : '-'}
          </div>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '4px' }}>
            Flood, fire, and collapse units
          </div>
        </div>

        <div className="card" style={{ padding: '18px', borderLeft: '4px solid #f59e0b' }}>
          <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', fontWeight: '600' }}>AVG RESPONSE TIME</div>
          <div style={{ fontSize: '2rem', fontWeight: '800', color: '#fff', marginTop: '4px' }}>
            {summary ? `${summary.averageResponseMinutes} min` : '-'}
          </div>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '4px' }}>
            Dijkstra-optimized dispatch time
          </div>
        </div>
      </div>

      {/* ML Gateway Status & Road Network Graph */}
      <div className="card">
        <div className="card-title">
          <span>Konaseema Simulated Emergency Road Network</span>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px', fontSize: '0.8rem' }}>
            <span>ML Service:</span>
            {mlStatus && mlStatus.status === 'UP' ? (
              <span className="badge badge-available">FastAPI Online</span>
            ) : (
              <span className="badge badge-medium">Rule-Based Fallback</span>
            )}
          </div>
        </div>
        <NetworkMap
          nodes={network.nodes}
          roads={network.roads}
        />
      </div>

      {/* Quick Navigation Panels */}
      <div className="grid-cols-2">
        <div className="card">
          <div className="card-title">
            <span>Critical Emergency Features</span>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 0', borderBottom: '1px solid var(--border-color)' }}>
              <div>
                <strong style={{ color: '#fff' }}>Priority Scoring (Phases 3 & 4)</strong>
                <p style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>Logarithmic population exposure & vulnerability saturation</p>
              </div>
              <Link to="/incidents" className="btn btn-secondary btn-sm">View Zones</Link>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 0', borderBottom: '1px solid var(--border-color)' }}>
              <div>
                <strong style={{ color: '#fff' }}>Hospital & Shelter Ranking (Phase 6)</strong>
                <p style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>Multi-criteria capacity, ICU, and accessibility scoring</p>
              </div>
              <Link to="/facilities" className="btn btn-secondary btn-sm">View Facilities</Link>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 0' }}>
              <div>
                <strong style={{ color: '#fff' }}>Explain Plan (Phase 8)</strong>
                <p style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>100% deterministic decision rationale with runner-ups</p>
              </div>
              <Link to="/plans" className="btn btn-secondary btn-sm">Inspect Plans</Link>
            </div>
          </div>
        </div>

        <div className="card">
          <div className="card-title">
            <span>What-If Simulations (Phase 10)</span>
          </div>
          <p style={{ fontSize: '0.85rem', color: 'var(--text-secondary)', marginBottom: '16px' }}>
            Simulate dynamic emergencies by blocking arterial roads, reducing available ambulances, or escalating zone severity on an in-memory clone without touching live data.
          </p>
          <div style={{ backgroundColor: 'var(--bg-input)', padding: '14px', borderRadius: 'var(--radius-sm)', border: '1px solid var(--border-color)', marginBottom: '16px' }}>
            <div style={{ fontSize: '0.8rem', color: '#60a5fa', fontWeight: 'bold' }}>Simulate Scenario: Block R01 (Kakinada - Samalkot)</div>
            <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '4px' }}>
              Observe immediate Dijkstra detours and re-optimization shifts.
            </div>
          </div>
          <Link to="/simulations" className="btn btn-primary btn-sm">Open Simulation Studio</Link>
        </div>
      </div>
    </div>
  );
};
