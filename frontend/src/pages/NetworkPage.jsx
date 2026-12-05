import React, { useState, useEffect } from 'react';
import { networkApi } from '../api';
import { NetworkMap } from '../components/NetworkMap';
import { StatusBadge } from '../components/StatusBadge';

export const NetworkPage = () => {
  const [network, setNetwork] = useState({ nodes: [], roads: [] });
  const [sourceNodeId, setSourceNodeId] = useState('');
  const [destNodeId, setDestNodeId] = useState('');
  const [vehicleType, setVehicleType] = useState('AMBULANCE');
  const [routeResult, setRouteResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [calculating, setCalculating] = useState(false);

  useEffect(() => {
    loadNetwork();
  }, []);

  const loadNetwork = async () => {
    try {
      const res = await networkApi.getNetwork();
      setNetwork(res.data);
      if (res.data.nodes.length >= 2) {
        setSourceNodeId(res.data.nodes[0].id);
        setDestNodeId(res.data.nodes[1].id);
      }
    } finally {
      setLoading(false);
    }
  };

  const handleToggleRoad = async (road) => {
    const newStatus = road.status === 'BLOCKED' ? 'OPEN' : 'BLOCKED';
    try {
      await networkApi.updateRoadStatus(road.id, newStatus);
      await loadNetwork();
      // Re-run route if one is displayed
      if (routeResult) {
        handleFindRoute();
      }
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update road status');
    }
  };

  const handleFindRoute = async () => {
    const srcNode = network.nodes.find(n => n.id === sourceNodeId);
    const dstNode = network.nodes.find(n => n.id === destNodeId);
    if (!srcNode || !dstNode) return;

    setCalculating(true);
    try {
      const res = await networkApi.recommendRoute({
        fromLatitude: srcNode.latitude,
        fromLongitude: srcNode.longitude,
        toLatitude: dstNode.latitude,
        toLongitude: dstNode.longitude,
        vehicleType
      });
      setRouteResult(res.data);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to calculate route');
    } finally {
      setCalculating(false);
    }
  };

  const highlightedNodeIds = routeResult && routeResult.points ? routeResult.points.map(p => p.id) : [];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Road Network & Dijkstra Routing</h1>
          <p className="page-subtitle">Interactive topological graph, blocked road simulation, and shortest feasible path (Phase 7)</p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: '20px' }}>
        <NetworkMap
          nodes={network.nodes}
          roads={network.roads}
          highlightedPath={highlightedNodeIds}
          onRoadClick={handleToggleRoad}
        />
      </div>

      <div className="grid-cols-2">
        {/* Dijkstra Route Planner */}
        <div className="card">
          <div className="card-title">
            <span>Dijkstra Route Recommender</span>
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Origin Town / Junction</label>
              <select className="form-select" value={sourceNodeId} onChange={(e) => setSourceNodeId(e.target.value)}>
                {network.nodes.map(n => (
                  <option key={n.id} value={n.id}>{n.name}</option>
                ))}
              </select>
            </div>
            <div className="form-group">
              <label className="form-label">Destination Town</label>
              <select className="form-select" value={destNodeId} onChange={(e) => setDestNodeId(e.target.value)}>
                {network.nodes.map(n => (
                  <option key={n.id} value={n.id}>{n.name}</option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Vehicle Type (Applies Safety Risk Multiplier)</label>
            <select className="form-select" value={vehicleType} onChange={(e) => setVehicleType(e.target.value)}>
              <option value="AMBULANCE">AMBULANCE (High risk aversion: 2.0x on high-risk roads)</option>
              <option value="RESCUE_TEAM">RESCUE TEAM (Equipped for rugged transit: 1.4x)</option>
            </select>
          </div>

          <button className="btn btn-primary" onClick={handleFindRoute} disabled={calculating}>
            {calculating ? 'Running Dijkstra...' : '⚡ Calculate Shortest Feasible Route'}
          </button>

          {routeResult && (
            <div style={{
              marginTop: '18px',
              padding: '16px',
              backgroundColor: 'var(--bg-input)',
              borderRadius: 'var(--radius-sm)',
              border: '1px solid var(--border-color)'
            }}>
              {routeResult.feasible ? (
                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
                    <span style={{ fontWeight: '700', color: '#10b981' }}>Feasible Route Found (Dijkstra)</span>
                    <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>{routeResult.algorithm}</span>
                  </div>
                  <div style={{ display: 'flex', gap: '24px', fontSize: '1rem', fontWeight: 'bold', color: '#fff', marginBottom: '12px' }}>
                    <div>Distance: <span style={{ color: '#60a5fa' }}>{routeResult.totalDistanceKm} km</span></div>
                    <div>Travel Time: <span style={{ color: '#f59e0b' }}>{routeResult.totalMinutes} min</span></div>
                  </div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                    Waypoints: {routeResult.points.map(p => p.name).join(' ➔ ')}
                  </div>
                </div>
              ) : (
                <div style={{ color: '#ef4444', fontWeight: 'bold' }}>
                  No feasible path found. All connecting roads are blocked or cut off!
                </div>
              )}
            </div>
          )}
        </div>

        {/* Road Status Management */}
        <div className="card">
          <div className="card-title">
            <span>Road Status Management (Click to Toggle)</span>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>{network.roads.length} Roads</span>
          </div>

          <div style={{ maxHeight: '350px', overflowY: 'auto' }}>
            {network.roads.map((road) => (
              <div
                key={road.id}
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  padding: '10px 12px',
                  borderBottom: '1px solid rgba(51, 65, 85, 0.4)'
                }}
              >
                <div>
                  <strong style={{ color: '#fff' }}>{road.name} ({road.code})</strong>
                  <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                    {road.distanceKm} km &bull; Base: {road.baseTravelMinutes} min &bull; Risk: {road.riskLevel}
                  </div>
                </div>
                <button
                  className={`btn btn-sm ${road.status === 'BLOCKED' ? 'btn-danger' : 'btn-success'}`}
                  onClick={() => handleToggleRoad(road)}
                >
                  {road.status === 'BLOCKED' ? '🚫 BLOCKED' : '✅ OPEN'}
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
