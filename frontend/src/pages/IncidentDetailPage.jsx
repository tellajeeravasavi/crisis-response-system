import React, { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { incidentApi, zoneApi, planApi } from '../api';
import { StatusBadge, SeverityBadge } from '../components/StatusBadge';
import { DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useAuth } from '../auth/AuthContext';

export const IncidentDetailPage = () => {
  const { id } = useParams();
  const { hasAnyRole } = useAuth();

  const [incident, setIncident] = useState(null);
  const [zones, setZones] = useState([]);
  const [timeline, setTimeline] = useState([]);
  const [loading, setLoading] = useState(true);

  // Add Zone Modal state
  const [showZoneModal, setShowZoneModal] = useState(false);
  const [zoneName, setZoneName] = useState('');
  const [population, setPopulation] = useState(2500);
  const [vulnerablePopulation, setVulnerablePopulation] = useState(450);
  const [zoneSeverity, setZoneSeverity] = useState('HIGH');
  const [roadAccessibility, setRoadAccessibility] = useState('POOR');
  const [nearbyHospitals, setNearbyHospitals] = useState(1);
  const [nearbyShelters, setNearbyShelters] = useState(1);
  const [medicalRequirement, setMedicalRequirement] = useState(80);
  const [rescueRequirement, setRescueRequirement] = useState(40);
  const [foodRequirement, setFoodRequirement] = useState(2500);
  const [waterRequirement, setWaterRequirement] = useState(7500);
  const [zoneLatitude, setZoneLatitude] = useState(16.58);
  const [zoneLongitude, setZoneLongitude] = useState(82.01);
  const [savingZone, setSavingZone] = useState(false);

  useEffect(() => {
    loadIncidentData();
  }, [id]);

  const loadIncidentData = async () => {
    try {
      const [incRes, zonesRes, timeRes] = await Promise.all([
        incidentApi.get(id),
        zoneApi.list(id),
        incidentApi.timeline(id)
      ]);
      setIncident(incRes.data);
      setZones(zonesRes.data || []);
      setTimeline(timeRes.data || []);
    } finally {
      setLoading(false);
    }
  };

  const handleStatusChange = async (newStatus) => {
    try {
      await incidentApi.updateStatus(id, newStatus);
      loadIncidentData();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update status');
    }
  };

  const handleAddZone = async (e) => {
    e.preventDefault();
    setSavingZone(true);
    try {
      await zoneApi.create(id, {
        name: zoneName,
        latitude: parseFloat(zoneLatitude),
        longitude: parseFloat(zoneLongitude),
        population: parseInt(population),
        vulnerablePopulation: parseInt(vulnerablePopulation),
        severity: zoneSeverity,
        roadAccessibility,
        nearbyHospitals: parseInt(nearbyHospitals),
        nearbyShelters: parseInt(nearbyShelters),
        medicalRequirement: parseInt(medicalRequirement),
        rescueRequirement: parseInt(rescueRequirement),
        foodRequirement: parseInt(foodRequirement),
        waterRequirement: parseInt(waterRequirement)
      });
      setShowZoneModal(false);
      setZoneName('');
      loadIncidentData();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to add zone');
    } finally {
      setSavingZone(false);
    }
  };

  if (loading) return <div style={{ padding: '28px', color: 'var(--text-muted)' }}>Loading incident details...</div>;
  if (!incident) return <div style={{ padding: '28px', color: '#ef4444' }}>Incident not found.</div>;

  const zoneColumns = [
    {
      header: 'Rank & Zone Name',
      field: 'name',
      render: (row, idx) => (
        <div>
          <strong style={{ color: '#fff' }}>{row.name}</strong>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
            Pop: {row.population.toLocaleString()} &bull; Vulnerable: {row.vulnerablePopulation.toLocaleString()} ({((row.vulnerablePopulation / row.population) * 100).toFixed(1)}%)
          </div>
        </div>
      )
    },
    {
      header: 'Priority Score',
      field: 'priorityScore',
      width: '150px',
      render: (row) => (
        <div>
          <div style={{ fontSize: '1.1rem', fontWeight: '800', color: row.priorityScore >= 75 ? '#ef4444' : (row.priorityScore >= 55 ? '#f97316' : '#eab308') }}>
            {row.priorityScore.toFixed(1)} / 100
          </div>
          <SeverityBadge severity={row.priorityClass} />
        </div>
      )
    },
    {
      header: 'Access & Roads',
      field: 'roadAccessibility',
      width: '140px',
      render: (row) => <StatusBadge status={row.roadAccessibility} />
    },
    {
      header: 'Requirements',
      render: (row) => (
        <div style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
          Med: {row.medicalRequirement} &bull; Rescue: {row.rescueRequirement} &bull; Food: {row.foodRequirement} &bull; Water: {row.waterRequirement}L
        </div>
      )
    }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <Link to="/incidents" style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>&larr; Incidents</Link>
            <h1 className="page-title">{incident.title}</h1>
            <SeverityBadge severity={incident.severity} />
            <StatusBadge status={incident.status} />
          </div>
          <p className="page-subtitle">{incident.description || 'No description entered.'}</p>
        </div>

        <div style={{ display: 'flex', gap: '10px' }}>
          {hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR') && (
            <>
              <button className="btn btn-secondary" onClick={() => setShowZoneModal(true)}>
                + Add Affected Zone
              </button>
              <Link to="/plans" className="btn btn-primary">
                ⚡ Optimize Response Plan
              </Link>
            </>
          )}
        </div>
      </div>

      {/* Disaster Photographic Asset Banner */}
      {incident.imageUrl && (
        <div className="card" style={{ padding: '0', overflow: 'hidden', marginBottom: '20px' }}>
          <div style={{ position: 'relative', maxHeight: '280px', overflow: 'hidden' }}>
            <img
              src={incident.imageUrl}
              alt={incident.title}
              style={{ width: '100%', height: '280px', objectFit: 'cover' }}
            />
            <div style={{
              position: 'absolute',
              bottom: 0,
              left: 0,
              right: 0,
              background: 'linear-gradient(to top, rgba(15, 23, 42, 0.95), transparent)',
              padding: '16px 20px',
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'flex-end'
            }}>
              <div>
                <span style={{ fontSize: '0.75rem', textTransform: 'uppercase', color: '#93c5fd', fontWeight: 700 }}>
                  📷 Live Field Telemetry & Photographic Damage Assessment
                </span>
                <div style={{ fontSize: '0.85rem', color: '#f8fafc', marginTop: '2px' }}>
                  📍 Ground Zero: {incident.latitude.toFixed(4)}° N, {incident.longitude.toFixed(4)}° E &bull; {incident.disasterType}
                </div>
              </div>
              <a
                href={incident.imageUrl}
                target="_blank"
                rel="noreferrer"
                className="btn btn-secondary btn-sm"
              >
                🔍 Expand Photo
              </a>
            </div>
          </div>
        </div>
      )}

      {/* Incident Status Transitions */}
      {hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR') && (
        <div className="card" style={{ padding: '14px 20px', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <span style={{ fontSize: '0.85rem', color: 'var(--text-secondary)' }}>
            Change Lifecycle State:
          </span>
          <div style={{ display: 'flex', gap: '8px' }}>
            {['REPORTED', 'ASSESSING', 'ACTIVE', 'RESPONSE_IN_PROGRESS', 'RESOLVED', 'ARCHIVED'].map((st) => (
              <button
                key={st}
                className={`btn btn-sm ${incident.status === st ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => handleStatusChange(st)}
                disabled={incident.status === st}
              >
                {st.replace(/_/g, ' ')}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Zones Table */}
      <div className="card">
        <div className="card-title">
          <span>Assessed Affected Zones (Ranked by Priority Scorer)</span>
          <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>{zones.length} Zones</span>
        </div>
        <DataTable
          columns={zoneColumns}
          data={zones}
          emptyMessage="No affected zones added yet. Click '+ Add Affected Zone' to assess a town."
        />
      </div>

      {/* Timeline Card */}
      <div className="card">
        <div className="card-title">
          <span>Incident Event Timeline</span>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          {timeline.length > 0 ? (
            timeline.map((ev, idx) => (
              <div key={idx} style={{ display: 'flex', gap: '14px', alignItems: 'flex-start', fontSize: '0.85rem' }}>
                <span style={{ color: 'var(--text-muted)', fontFamily: 'var(--font-mono)', minWidth: '80px' }}>
                  {new Date(ev.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                </span>
                <span style={{ width: '8px', height: '8px', borderRadius: '50%', background: '#3b82f6', marginTop: '6px' }}></span>
                <div>
                  <strong style={{ color: '#fff' }}>{ev.type || 'EVENT'}</strong>: {ev.message || ev.description}
                  <span style={{ color: 'var(--text-muted)', marginLeft: '8px' }}>by {ev.userName || 'System'}</span>
                </div>
              </div>
            ))
          ) : (
            <div style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>No timeline events recorded.</div>
          )}
        </div>
      </div>

      {/* Add Zone Modal */}
      <Modal
        isOpen={showZoneModal}
        onClose={() => setShowZoneModal(false)}
        title="Add Affected Zone & Calculate Priority Score"
        maxWidth="650px"
        footer={
          <>
            <button className="btn btn-secondary" onClick={() => setShowZoneModal(false)}>Cancel</button>
            <button className="btn btn-primary" onClick={handleAddZone} disabled={savingZone}>
              {savingZone ? 'Saving...' : 'Assess & Add Zone'}
            </button>
          </>
        }
      >
        <form onSubmit={handleAddZone}>
          <div className="form-group">
            <label className="form-label">Zone Name</label>
            <input
              type="text"
              className="form-input"
              placeholder="e.g. Zone A - Amalapuram"
              value={zoneName}
              onChange={(e) => setZoneName(e.target.value)}
              required
            />
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Exposed Population</label>
              <input
                type="number"
                className="form-input"
                value={population}
                onChange={(e) => setPopulation(e.target.value)}
                required
              />
            </div>
            <div className="form-group">
              <label className="form-label">Vulnerable Population (Children, Elderly, Injured)</label>
              <input
                type="number"
                className="form-input"
                value={vulnerablePopulation}
                onChange={(e) => setVulnerablePopulation(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Ground Severity</label>
              <select className="form-select" value={zoneSeverity} onChange={(e) => setZoneSeverity(e.target.value)}>
                <option value="LOW">LOW</option>
                <option value="MODERATE">MODERATE</option>
                <option value="HIGH">HIGH</option>
                <option value="CRITICAL">CRITICAL</option>
              </select>
            </div>
            <div className="form-group">
              <label className="form-label">Road Accessibility</label>
              <select className="form-select" value={roadAccessibility} onChange={(e) => setRoadAccessibility(e.target.value)}>
                <option value="GOOD">GOOD</option>
                <option value="LIMITED">LIMITED</option>
                <option value="POOR">POOR</option>
                <option value="CUT_OFF">CUT_OFF</option>
              </select>
            </div>
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Nearby Hospitals Count</label>
              <input
                type="number"
                className="form-input"
                value={nearbyHospitals}
                onChange={(e) => setNearbyHospitals(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Nearby Shelters Count</label>
              <input
                type="number"
                className="form-input"
                value={nearbyShelters}
                onChange={(e) => setNearbyShelters(e.target.value)}
              />
            </div>
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Medical Requirements (Patients)</label>
              <input
                type="number"
                className="form-input"
                value={medicalRequirement}
                onChange={(e) => setMedicalRequirement(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Rescue Requirement (Persons)</label>
              <input
                type="number"
                className="form-input"
                value={rescueRequirement}
                onChange={(e) => setRescueRequirement(e.target.value)}
              />
            </div>
          </div>
        </form>
      </Modal>
    </div>
  );
};
