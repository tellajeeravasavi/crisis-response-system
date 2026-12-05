import React, { useState, useEffect } from 'react';
import { resourceApi } from '../api';
import { StatusBadge } from '../components/StatusBadge';
import { DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';
import { useAuth } from '../auth/AuthContext';

export const ResourcesPage = () => {
  const [activeTab, setActiveTab] = useState('ambulances');
  const [ambulances, setAmbulances] = useState([]);
  const [teams, setTeams] = useState([]);
  const [supplies, setSupplies] = useState([]);
  const [lowStock, setLowStock] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showAddAmbModal, setShowAddAmbModal] = useState(false);
  const { hasRole } = useAuth();

  // New ambulance form
  const [vehicleNumber, setVehicleNumber] = useState('');
  const [ambType, setAmbType] = useState('BASIC_LIFE_SUPPORT');
  const [capacity, setCapacity] = useState(3);
  const [equipment, setEquipment] = useState('Oxygen, Stretcher, First Aid');
  const [ambLat, setAmbLat] = useState(16.58);
  const [ambLon, setAmbLon] = useState(82.00);

  useEffect(() => {
    loadResources();
  }, []);

  const loadResources = async () => {
    try {
      const [ambRes, teamRes, supRes, lowRes] = await Promise.all([
        resourceApi.ambulances(),
        resourceApi.rescueTeams(),
        resourceApi.supplies(),
        resourceApi.lowStockSupplies()
      ]);
      setAmbulances(ambRes.data.content || ambRes.data || []);
      setTeams(teamRes.data.content || teamRes.data || []);
      setSupplies(supRes.data.content || supRes.data || []);
      setLowStock(lowRes.data || []);
    } finally {
      setLoading(false);
    }
  };

  const handleToggleAmbStatus = async (amb) => {
    const newStatus = amb.status === 'AVAILABLE' ? 'MAINTENANCE' : 'AVAILABLE';
    try {
      await resourceApi.updateAmbulanceStatus(amb.id, newStatus);
      loadResources();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update status');
    }
  };

  const handleCreateAmbulance = async (e) => {
    e.preventDefault();
    try {
      await resourceApi.createAmbulance({
        vehicleNumber,
        type: ambType,
        capacity: parseInt(capacity),
        medicalEquipment: equipment,
        latitude: parseFloat(ambLat),
        longitude: parseFloat(ambLon)
      });
      setShowAddAmbModal(false);
      setVehicleNumber('');
      loadResources();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create ambulance');
    }
  };

  const ambulanceColumns = [
    {
      header: 'Vehicle Number',
      field: 'vehicleNumber',
      render: (row) => <strong style={{ color: '#fff' }}>{row.vehicleNumber}</strong>
    },
    {
      header: 'Type',
      field: 'type',
      render: (row) => <span className="badge badge-medium">{row.type.replace(/_/g, ' ')}</span>
    },
    {
      header: 'Patient Capacity',
      field: 'capacity',
      width: '140px',
      render: (row) => `${row.capacity} patients`
    },
    {
      header: 'Status',
      field: 'status',
      width: '140px',
      render: (row) => <StatusBadge status={row.status} />
    },
    {
      header: 'Actions',
      width: '160px',
      render: (row) => (
        <button
          className="btn btn-secondary btn-sm"
          onClick={() => handleToggleAmbStatus(row)}
        >
          {row.status === 'AVAILABLE' ? 'Set Maintenance' : 'Set Available'}
        </button>
      )
    }
  ];

  const teamColumns = [
    {
      header: 'Team Name',
      field: 'name',
      render: (row) => <strong style={{ color: '#fff' }}>{row.name}</strong>
    },
    {
      header: 'Specialization',
      field: 'specialization',
      render: (row) => <span className="badge badge-assigned">{row.specialization.replace(/_/g, ' ')}</span>
    },
    {
      header: 'Members',
      field: 'members',
      width: '120px',
      render: (row) => `${row.members || 6} personnel`
    },
    {
      header: 'Status',
      field: 'status',
      width: '140px',
      render: (row) => <StatusBadge status={row.status} />
    }
  ];

  const supplyColumns = [
    {
      header: 'Supply Item',
      field: 'name',
      render: (row) => (
        <div>
          <strong style={{ color: '#fff' }}>{row.name}</strong>
          {row.quantity <= row.minThreshold && (
            <span style={{ marginLeft: '8px', color: '#ef4444', fontSize: '0.75rem', fontWeight: 'bold' }}>
              ⚠️ LOW STOCK
            </span>
          )}
        </div>
      )
    },
    {
      header: 'Category',
      field: 'category',
      render: (row) => <span style={{ color: 'var(--text-secondary)' }}>{row.category}</span>
    },
    {
      header: 'In Stock',
      field: 'quantity',
      render: (row) => (
        <span style={{ fontWeight: '700', color: row.quantity <= row.minThreshold ? '#ef4444' : '#10b981' }}>
          {row.quantity.toLocaleString()} {row.unit}
        </span>
      )
    },
    {
      header: 'Min Threshold',
      field: 'minThreshold',
      render: (row) => `${row.minThreshold} ${row.unit}`
    }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Emergency Resources & Inventory</h1>
          <p className="page-subtitle">Ambulances, rescue squads, and critical medical supply lines (Phase 5)</p>
        </div>
        {hasRole('ADMIN') && activeTab === 'ambulances' && (
          <button className="btn btn-primary" onClick={() => setShowAddAmbModal(true)}>
            + Register Ambulance
          </button>
        )}
      </div>

      {/* Low stock alerts banner */}
      {lowStock.length > 0 && (
        <div style={{
          backgroundColor: 'var(--sev-critical-bg)',
          border: '1px solid var(--sev-critical-border)',
          borderRadius: 'var(--radius-md)',
          padding: '12px 18px',
          marginBottom: '20px',
          display: 'flex',
          alignItems: 'center',
          gap: '12px'
        }}>
          <span style={{ fontSize: '1.2rem' }}>⚠️</span>
          <div>
            <strong style={{ color: '#ef4444' }}>Low Stock Alert:</strong> {lowStock.map(s => `${s.name} (${s.quantity} ${s.unit} remaining)`).join(', ')}
          </div>
        </div>
      )}

      {/* Tabs */}
      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px' }}>
        <button
          className={`btn ${activeTab === 'ambulances' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setActiveTab('ambulances')}
        >
          🚑 Ambulances ({ambulances.length})
        </button>
        <button
          className={`btn ${activeTab === 'teams' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setActiveTab('teams')}
        >
          🚒 Rescue Teams ({teams.length})
        </button>
        <button
          className={`btn ${activeTab === 'supplies' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setActiveTab('supplies')}
        >
          📦 Medical Supplies ({supplies.length})
        </button>
      </div>

      <div className="card">
        {loading ? (
          <div style={{ padding: '20px', color: 'var(--text-muted)' }}>Loading resources...</div>
        ) : (
          <>
            {activeTab === 'ambulances' && (
              <DataTable columns={ambulanceColumns} data={ambulances} emptyMessage="No ambulances found." />
            )}
            {activeTab === 'teams' && (
              <DataTable columns={teamColumns} data={teams} emptyMessage="No rescue teams found." />
            )}
            {activeTab === 'supplies' && (
              <DataTable columns={supplyColumns} data={supplies} emptyMessage="No supplies found." />
            )}
          </>
        )}
      </div>

      {/* Add Ambulance Modal */}
      <Modal
        isOpen={showAddAmbModal}
        onClose={() => setShowAddAmbModal(false)}
        title="Register New Ambulance"
        footer={
          <>
            <button className="btn btn-secondary" onClick={() => setShowAddAmbModal(false)}>Cancel</button>
            <button className="btn btn-primary" onClick={handleCreateAmbulance}>Save Ambulance</button>
          </>
        }
      >
        <form onSubmit={handleCreateAmbulance}>
          <div className="form-group">
            <label className="form-label">Vehicle Registration Number</label>
            <input
              type="text"
              className="form-input"
              placeholder="e.g. AP-05-AMB-2026"
              value={vehicleNumber}
              onChange={(e) => setVehicleNumber(e.target.value)}
              required
            />
          </div>

          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Type</label>
              <select className="form-select" value={ambType} onChange={(e) => setAmbType(e.target.value)}>
                <option value="BASIC_LIFE_SUPPORT">BASIC LIFE SUPPORT</option>
                <option value="ADVANCED_LIFE_SUPPORT">ADVANCED LIFE SUPPORT</option>
                <option value="PATIENT_TRANSPORT">PATIENT TRANSPORT</option>
                <option value="MOBILE_ICU">MOBILE ICU</option>
              </select>
            </div>
            <div className="form-group">
              <label className="form-label">Stretcher Capacity</label>
              <input
                type="number"
                className="form-input"
                value={capacity}
                onChange={(e) => setCapacity(e.target.value)}
                min="1"
                required
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Medical Equipment</label>
            <input
              type="text"
              className="form-input"
              value={equipment}
              onChange={(e) => setEquipment(e.target.value)}
            />
          </div>
        </form>
      </Modal>
    </div>
  );
};
