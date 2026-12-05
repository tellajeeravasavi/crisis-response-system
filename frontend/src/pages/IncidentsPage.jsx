import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { incidentApi, zoneApi } from '../api';
import { StatusBadge, SeverityBadge } from '../components/StatusBadge';
import { DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useAuth } from '../auth/AuthContext';

// Verified, realistic flood and cyclone prone geographic hotspots
const DISASTER_HOTSPOTS = [
  {
    category: '🌊 Major Flood-Prone River Basins',
    items: [
      { name: 'Rajahmundry Godavari Riverfront, AP', lat: 17.0005, lon: 81.8040, type: 'FLOOD', sev: 'HIGH', desc: 'Upstream barrage overflow causing major riverbank inundation' },
      { name: 'Kaziranga Brahmaputra Basin, Assam', lat: 26.5775, lon: 93.1711, type: 'FLOOD', sev: 'HIGH', desc: 'Severe seasonal riverine deluge marooning highway sectors' },
      { name: 'Wayanad Mountain Valley, Kerala', lat: 11.6854, lon: 76.1320, type: 'FLOOD', sev: 'HIGH', desc: 'Monsoon cloudburst, localized flash flooding & landslips' },
      { name: 'Kosi River Floodplain, Bihar', lat: 25.5350, lon: 86.8750, type: 'FLOOD', sev: 'CRITICAL', desc: 'River breach inundating low-lying agricultural plains' },
      { name: 'Chennai Urban Coastal Basin, TN', lat: 13.0827, lon: 80.2707, type: 'FLOOD', sev: 'HIGH', desc: 'Northeast monsoon urban stormwater overflow' },
    ]
  },
  {
    category: '🌀 Severe Cyclone & Coastal Surge Belts',
    items: [
      { name: 'Narsapur Coastal Delta, AP', lat: 16.4350, lon: 81.6960, type: 'CYCLONE', sev: 'CRITICAL', desc: 'High tidal storm surge breaching sea-dykes & flooding fishing wards' },
      { name: 'Machilipatnam Coastal Sector, AP', lat: 16.1875, lon: 81.1389, type: 'CYCLONE', sev: 'HIGH', desc: 'Tropical cyclonic landfall with gale-force coastal winds' },
      { name: 'Puri / Kendrapara Coast, Odisha', lat: 19.8135, lon: 85.8312, type: 'CYCLONE', sev: 'CRITICAL', desc: 'Bay of Bengal severe supercyclonic surge zone' },
      { name: 'Sundarbans Delta, West Bengal', lat: 21.9497, lon: 88.9004, type: 'CYCLONE', sev: 'HIGH', desc: 'Tidal surge breaching island dykes and embankments' },
      { name: 'Kutch / Saurashtra Coast, Gujarat', lat: 23.2420, lon: 69.6669, type: 'CYCLONE', sev: 'HIGH', desc: 'Arabian Sea coastal cyclonic storm track' },
    ]
  },
  {
    category: '🛣️ Connected Road Network Nodes',
    items: [
      { name: 'Kakinada Central Hub', lat: 16.9891, lon: 82.2475, type: 'CYCLONE', sev: 'MODERATE', desc: 'Coastal port & arterial logistics corridor' },
      { name: 'Amalapuram Delta Core', lat: 16.5790, lon: 82.0060, type: 'FLOOD', sev: 'HIGH', desc: 'Canal network and agrarian population center' },
      { name: 'Samalkot Junction', lat: 17.0540, lon: 82.1740, type: 'FLOOD', sev: 'MODERATE', desc: 'Railhead & transit evacuation staging node' },
      { name: 'Ravulapalem Bridge Node', lat: 16.7530, lon: 81.8430, type: 'FLOOD', sev: 'MODERATE', desc: 'Highway bridge crossing over Godavari distributary' },
      { name: 'Razole Island Sector', lat: 16.4790, lon: 81.8370, type: 'CYCLONE', sev: 'HIGH', desc: 'Deltaic island vulnerable to water ingress' },
    ]
  }
];

const SAMPLE_DISASTER_IMAGES = [
  { label: '🌊 Swollen River Flood', url: 'https://images.unsplash.com/photo-1515694346937-94d85e41e6f0?w=1200&auto=format&fit=crop&q=80' },
  { label: '🌀 Cyclone Inundated Bus', url: 'https://images.unsplash.com/photo-1544620347-c4fd4a3d5957?w=1200&auto=format&fit=crop&q=80' },
  { label: '🌧️ Squall & Gale Storm', url: 'https://images.unsplash.com/photo-1527482797697-8795b05a13fe?w=1200&auto=format&fit=crop&q=80' },
  { label: '🏘️ Submerged Urban Ward', url: 'https://images.unsplash.com/photo-1547683905-f686c993aae5?w=1200&auto=format&fit=crop&q=80' }
];

export const IncidentsPage = () => {
  const [incidents, setIncidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const { hasAnyRole } = useAuth();

  // Form state
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [disasterType, setDisasterType] = useState('FLOOD');
  const [severity, setSeverity] = useState('HIGH');
  const [latitude, setLatitude] = useState(16.435);
  const [longitude, setLongitude] = useState(81.696);
  const [imageUrl, setImageUrl] = useState('');
  const [detectingLocation, setDetectingLocation] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    loadIncidents();
  }, []);

  const loadIncidents = async () => {
    try {
      const res = await incidentApi.list();
      setIncidents(res.data.content || res.data || []);
    } finally {
      setLoading(false);
    }
  };

  const handleSelectPreset = (spot) => {
    setLatitude(spot.lat);
    setLongitude(spot.lon);
    if (!title) {
      setTitle(`${spot.name} Incident`);
    }
    if (!description) {
      setDescription(spot.desc);
    }
    setDisasterType(spot.type);
    setSeverity(spot.sev);
  };

  const handleDetectLocation = () => {
    if (!navigator.geolocation) {
      alert('Geolocation is not supported by your browser.');
      return;
    }
    setDetectingLocation(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLatitude(parseFloat(pos.coords.latitude.toFixed(4)));
        setLongitude(parseFloat(pos.coords.longitude.toFixed(4)));
        setDetectingLocation(false);
      },
      (err) => {
        alert('Could not retrieve current location: ' + err.message);
        setDetectingLocation(false);
      }
    );
  };

  const handleImageFileChange = (e) => {
    const file = e.target.files[0];
    if (file) {
      if (file.size > 5 * 1024 * 1024) {
        alert('File size exceeds 5MB limit.');
        return;
      }
      const reader = new FileReader();
      reader.onloadend = () => {
        setImageUrl(reader.result);
      };
      reader.readAsDataURL(file);
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const incRes = await incidentApi.create({
        title: title.trim(),
        description: description.trim(),
        disasterType,
        severity,
        latitude: parseFloat(latitude),
        longitude: parseFloat(longitude),
        imageUrl: imageUrl || null
      });
      const createdInc = incRes.data;
      if (createdInc && createdInc.id) {
        try {
          await zoneApi.create(createdInc.id, {
            name: `${title.trim()} - Primary Impact Zone`,
            latitude: parseFloat(latitude),
            longitude: parseFloat(longitude),
            population: 2000,
            vulnerablePopulation: 300,
            severity,
            roadAccessibility: 'LIMITED',
            nearbyHospitals: 2,
            nearbyShelters: 2,
            medicalRequirement: 25,
            rescueRequirement: 15,
            foodRequirement: 100,
            waterRequirement: 100
          });
        } catch (zErr) {
          console.warn('Initial zone creation note:', zErr);
        }
      }
      setShowModal(false);
      setTitle('');
      setDescription('');
      setImageUrl('');
      loadIncidents();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create incident');
    } finally {
      setSubmitting(false);
    }
  };

  const columns = [
    {
      header: 'Disaster Incident',
      field: 'title',
      render: (row) => (
        <div style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
          {row.imageUrl ? (
            <img
              src={row.imageUrl}
              alt={row.title}
              style={{
                width: '54px',
                height: '40px',
                objectFit: 'cover',
                borderRadius: '6px',
                border: '1px solid var(--border-color)',
                flexShrink: 0
              }}
            />
          ) : (
            <div style={{
              width: '54px',
              height: '40px',
              borderRadius: '6px',
              background: 'var(--bg-primary)',
              border: '1px solid var(--border-color)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontSize: '1.2rem',
              flexShrink: 0
            }}>
              {row.disasterType === 'FLOOD' ? '🌊' : (row.disasterType === 'CYCLONE' ? '🌀' : '⚠️')}
            </div>
          )}
          <div>
            <Link to={`/incidents/${row.id}`} style={{ fontWeight: '600', color: '#60a5fa', fontSize: '0.95rem' }}>
              {row.title}
            </Link>
            <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
              📍 Coordinates: {row.latitude.toFixed(4)}° N, {row.longitude.toFixed(4)}° E
            </div>
          </div>
        </div>
      )
    },
    {
      header: 'Type',
      field: 'disasterType',
      width: '130px',
      render: (row) => (
        <span style={{ fontWeight: '600', color: '#fff', display: 'flex', alignItems: 'center', gap: '6px' }}>
          <span>{row.disasterType === 'FLOOD' ? '🌊' : (row.disasterType === 'CYCLONE' ? '🌀' : '⚠️')}</span>
          <span>{row.disasterType}</span>
        </span>
      )
    },
    {
      header: 'Severity',
      field: 'severity',
      width: '120px',
      render: (row) => <SeverityBadge severity={row.severity} />
    },
    {
      header: 'Status',
      field: 'status',
      width: '150px',
      render: (row) => <StatusBadge status={row.status} />
    },
    {
      header: 'Reported',
      field: 'reportedAt',
      width: '140px',
      render: (row) => (
        <span style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
          {row.reportedAt ? new Date(row.reportedAt).toLocaleDateString() : '-'}
        </span>
      )
    },
    {
      header: 'Actions',
      width: '140px',
      render: (row) => (
        <Link to={`/incidents/${row.id}`} className="btn btn-secondary btn-sm">
          Manage &bull; Zones
        </Link>
      )
    }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Incidents & Disaster Events</h1>
          <p className="page-subtitle">
            Real-time disaster reporting, photographic damage capture, and affected zones prioritization
          </p>
        </div>
        <button className="btn btn-primary" onClick={() => setShowModal(true)}>
          + Report New Incident
        </button>
      </div>

      <div className="card">
        {loading ? (
          <div style={{ padding: '20px', color: 'var(--text-muted)' }}>Loading incidents...</div>
        ) : (
          <DataTable
            columns={columns}
            data={incidents}
            emptyMessage="No incidents currently reported."
          />
        )}
      </div>

      {/* Create Modal */}
      <Modal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        title="Report New Disaster Incident"
        footer={
          <>
            <button className="btn btn-secondary" onClick={() => setShowModal(false)}>Cancel</button>
            <button className="btn btn-primary" onClick={handleCreate} disabled={submitting}>
              {submitting ? 'Creating...' : 'Create Incident Report'}
            </button>
          </>
        }
      >
        <form onSubmit={handleCreate}>
          {/* Quick Hotspot Picker */}
          <div style={{
            background: 'rgba(59, 130, 246, 0.08)',
            border: '1px solid rgba(59, 130, 246, 0.25)',
            borderRadius: 'var(--radius)',
            padding: '12px 14px',
            marginBottom: '16px'
          }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
              <label style={{ fontSize: '0.8rem', fontWeight: '700', color: '#93c5fd', margin: 0 }}>
                📍 Choose Known Flood / Cyclone Prone Region:
              </label>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                style={{ padding: '2px 8px', fontSize: '0.75rem' }}
                onClick={handleDetectLocation}
                disabled={detectingLocation}
              >
                {detectingLocation ? 'Detecting...' : '📡 Use Current GPS'}
              </button>
            </div>
            <select
              className="form-select"
              style={{ fontSize: '0.85rem' }}
              onChange={(e) => {
                if (e.target.value) {
                  const [catIdx, itemIdx] = e.target.value.split('-').map(Number);
                  handleSelectPreset(DISASTER_HOTSPOTS[catIdx].items[itemIdx]);
                }
              }}
              defaultValue=""
            >
              <option value="" disabled>-- Select a High-Risk Disaster Hotspot (Auto-fills Coordinates) --</option>
              {DISASTER_HOTSPOTS.map((cat, catIdx) => (
                <optgroup key={catIdx} label={cat.category}>
                  {cat.items.map((item, itemIdx) => (
                    <option key={itemIdx} value={`${catIdx}-${itemIdx}`}>
                      {item.name} [{item.lat.toFixed(4)}° N, {item.lon.toFixed(4)}° E]
                    </option>
                  ))}
                </optgroup>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Incident Title</label>
            <input
              type="text"
              className="form-input"
              placeholder="e.g. Narsapur Cyclone Storm Surge & Coastal Deluge"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label">Description / Field Assessment Notes</label>
            <textarea
              className="form-textarea"
              rows="3"
              placeholder="Detail breach of sea-dykes, river swelling, road blockages, or trapped populations..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Disaster Type</label>
              <select className="form-select" value={disasterType} onChange={(e) => setDisasterType(e.target.value)}>
                <option value="FLOOD">🌊 FLOOD</option>
                <option value="CYCLONE">🌀 CYCLONE</option>
                <option value="EARTHQUAKE">🌋 EARTHQUAKE</option>
                <option value="FIRE">🔥 FIRE</option>
                <option value="LANDSLIDE">⛰️ LANDSLIDE</option>
              </select>
            </div>
            <div className="form-group">
              <label className="form-label">Severity Level</label>
              <select className="form-select" value={severity} onChange={(e) => setSeverity(e.target.value)}>
                <option value="LOW">LOW</option>
                <option value="MODERATE">MODERATE</option>
                <option value="HIGH">HIGH</option>
                <option value="CRITICAL">CRITICAL</option>
              </select>
            </div>
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Exact Latitude (°N)</label>
              <input
                type="number"
                step="0.0001"
                className="form-input"
                value={latitude}
                onChange={(e) => setLatitude(e.target.value)}
                required
              />
            </div>
            <div className="form-group">
              <label className="form-label">Exact Longitude (°E)</label>
              <input
                type="number"
                step="0.0001"
                className="form-input"
                value={longitude}
                onChange={(e) => setLongitude(e.target.value)}
                required
              />
            </div>
          </div>

          {/* Disaster Image Upload / Camera Field */}
          <div className="form-group" style={{ marginTop: '14px', borderTop: '1px solid var(--border-color)', paddingTop: '14px' }}>
            <label className="form-label" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span>📷 Disaster Scene Image / Camera Capture</span>
              {imageUrl && (
                <button
                  type="button"
                  style={{ background: 'none', border: 'none', color: 'var(--danger-color)', cursor: 'pointer', fontSize: '0.75rem' }}
                  onClick={() => setImageUrl('')}
                >
                  ✕ Remove Image
                </button>
              )}
            </label>

            {imageUrl ? (
              <div style={{ textAlign: 'center', marginBottom: '10px' }}>
                <img
                  src={imageUrl}
                  alt="Disaster preview"
                  style={{
                    maxHeight: '160px',
                    width: '100%',
                    objectFit: 'cover',
                    borderRadius: 'var(--radius)',
                    border: '1px solid var(--border-color)'
                  }}
                />
              </div>
            ) : null}

            <div style={{ display: 'flex', gap: '8px', alignItems: 'center', marginBottom: '8px' }}>
              <input
                type="file"
                accept="image/*"
                className="form-input"
                style={{ padding: '6px' }}
                onChange={handleImageFileChange}
              />
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: '6px', flexWrap: 'wrap' }}>
              <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Or quick preset photo:</span>
              {SAMPLE_DISASTER_IMAGES.map((s, idx) => (
                <button
                  key={idx}
                  type="button"
                  className="btn btn-secondary btn-sm"
                  style={{ padding: '2px 8px', fontSize: '0.7rem' }}
                  onClick={() => setImageUrl(s.url)}
                >
                  {s.label}
                </button>
              ))}
            </div>
          </div>
        </form>
      </Modal>
    </div>
  );
};
