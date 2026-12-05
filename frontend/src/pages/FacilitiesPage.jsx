import React, { useState, useEffect } from 'react';
import { facilityApi } from '../api';
import { StatusBadge } from '../components/StatusBadge';
import { DataTable } from '../components/DataTable';
import { Modal } from '../components/Modal';

export const FacilitiesPage = () => {
  const [activeTab, setActiveTab] = useState('hospitals');
  const [hospitals, setHospitals] = useState([]);
  const [shelters, setShelters] = useState([]);
  const [loading, setLoading] = useState(true);

  // Edit capacity modal
  const [selectedHosp, setSelectedHosp] = useState(null);
  const [editBeds, setEditBeds] = useState(0);
  const [editIcu, setEditIcu] = useState(0);
  const [editStatus, setEditStatus] = useState('OPERATIONAL');

  useEffect(() => {
    loadFacilities();
  }, []);

  const loadFacilities = async () => {
    try {
      const [hospRes, shelterRes] = await Promise.all([
        facilityApi.hospitals(),
        facilityApi.shelters()
      ]);
      setHospitals(hospRes.data.content || hospRes.data || []);
      setShelters(shelterRes.data.content || shelterRes.data || []);
    } finally {
      setLoading(false);
    }
  };

  const openEditModal = (hosp) => {
    setSelectedHosp(hosp);
    setEditBeds(hosp.availableBeds);
    setEditIcu(hosp.availableIcuBeds);
    setEditStatus(hosp.status);
  };

  const handleUpdateCapacity = async (e) => {
    e.preventDefault();
    try {
      await facilityApi.updateHospitalCapacity(selectedHosp.id, {
        availableBeds: parseInt(editBeds),
        availableIcuBeds: parseInt(editIcu),
        status: editStatus
      });
      setSelectedHosp(null);
      loadFacilities();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update capacity');
    }
  };

  const hospitalColumns = [
    {
      header: 'Hospital Name',
      field: 'name',
      render: (row) => (
        <div>
          <strong style={{ color: '#fff' }}>{row.name}</strong>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
            Specialization: {row.specialization} &bull; Ambulances: {row.ambulanceAccessible ? 'Yes' : 'No'}
          </div>
        </div>
      )
    },
    {
      header: 'Available Beds',
      field: 'availableBeds',
      render: (row) => (
        <span style={{ fontWeight: '700', color: row.availableBeds > 10 ? '#10b981' : '#f59e0b' }}>
          {row.availableBeds} / {row.totalBeds}
        </span>
      )
    },
    {
      header: 'Available ICU',
      field: 'availableIcuBeds',
      render: (row) => `${row.availableIcuBeds} / ${row.icuBeds}`
    },
    {
      header: 'Status',
      field: 'status',
      width: '140px',
      render: (row) => <StatusBadge status={row.status} />
    },
    {
      header: 'Actions',
      width: '140px',
      render: (row) => (
        <button className="btn btn-secondary btn-sm" onClick={() => openEditModal(row)}>
          Edit Capacity
        </button>
      )
    }
  ];

  const shelterColumns = [
    {
      header: 'Shelter Name',
      field: 'name',
      render: (row) => <strong style={{ color: '#fff' }}>{row.name}</strong>
    },
    {
      header: 'Capacity (Places)',
      field: 'availableCapacity',
      render: (row) => (
        <span style={{ fontWeight: '700', color: '#10b981' }}>
          {row.availableCapacity.toLocaleString()} / {row.totalCapacity.toLocaleString()}
        </span>
      )
    },
    {
      header: 'Road Access',
      field: 'roadAccessibility',
      width: '140px',
      render: (row) => <StatusBadge status={row.roadAccessibility} />
    },
    {
      header: 'Facilities',
      render: (row) => (
        <div style={{ fontSize: '0.75rem', color: 'var(--text-secondary)' }}>
          {row.facilities ? row.facilities.join(', ') : 'Water, Food, Power'}
        </div>
      )
    },
    {
      header: 'Status',
      field: 'status',
      width: '140px',
      render: (row) => <StatusBadge status={row.status} />
    }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Hospitals & Evacuation Shelters</h1>
          <p className="page-subtitle">Capacity management and ranked multi-criteria recommendations (Phase 6)</p>
        </div>
      </div>

      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px' }}>
        <button
          className={`btn ${activeTab === 'hospitals' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setActiveTab('hospitals')}
        >
          🏥 Hospitals ({hospitals.length})
        </button>
        <button
          className={`btn ${activeTab === 'shelters' ? 'btn-primary' : 'btn-secondary'}`}
          onClick={() => setActiveTab('shelters')}
        >
          🎪 Shelters ({shelters.length})
        </button>
      </div>

      <div className="card">
        {loading ? (
          <div style={{ padding: '20px', color: 'var(--text-muted)' }}>Loading facilities...</div>
        ) : (
          <>
            {activeTab === 'hospitals' && (
              <DataTable columns={hospitalColumns} data={hospitals} emptyMessage="No hospitals found." />
            )}
            {activeTab === 'shelters' && (
              <DataTable columns={shelterColumns} data={shelters} emptyMessage="No shelters found." />
            )}
          </>
        )}
      </div>

      {/* Edit Hospital Capacity Modal */}
      <Modal
        isOpen={!!selectedHosp}
        onClose={() => setSelectedHosp(null)}
        title={`Update Capacity: ${selectedHosp ? selectedHosp.name : ''}`}
        footer={
          <>
            <button className="btn btn-secondary" onClick={() => setSelectedHosp(null)}>Cancel</button>
            <button className="btn btn-primary" onClick={handleUpdateCapacity}>Save Changes</button>
          </>
        }
      >
        <form onSubmit={handleUpdateCapacity}>
          <div className="grid-cols-2">
            <div className="form-group">
              <label className="form-label">Available Free Beds</label>
              <input
                type="number"
                className="form-input"
                value={editBeds}
                onChange={(e) => setEditBeds(e.target.value)}
                min="0"
                required
              />
            </div>
            <div className="form-group">
              <label className="form-label">Available Free ICU Beds</label>
              <input
                type="number"
                className="form-input"
                value={editIcu}
                onChange={(e) => setEditIcu(e.target.value)}
                min="0"
                required
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Operating Status</label>
            <select className="form-select" value={editStatus} onChange={(e) => setEditStatus(e.target.value)}>
              <option value="OPERATIONAL">OPERATIONAL</option>
              <option value="LIMITED">LIMITED</option>
              <option value="CLOSED">CLOSED</option>
            </select>
          </div>
        </form>
      </Modal>
    </div>
  );
};
