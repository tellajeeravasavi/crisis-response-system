import React, { useState, useEffect } from 'react';
import { adminApi } from '../api';
import { DataTable } from '../components/DataTable';

export const AuditLogsPage = () => {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(false);
  const [actionFilter, setActionFilter] = useState('');

  useEffect(() => {
    loadLogs();
  }, [actionFilter]);

  const loadLogs = async () => {
    setLoading(true);
    try {
      const params = actionFilter ? { action: actionFilter } : {};
      const res = await adminApi.auditLogs(params);
      const data = res.data.content || res.data || [];
      setLogs(data);
    } catch (err) {
      console.error('Failed to load audit logs', err);
    } finally {
      setLoading(false);
    }
  };

  const columns = [
    {
      header: 'Timestamp',
      field: 'createdAt',
      render: (row) => (
        <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
          {row.createdAt ? new Date(row.createdAt).toLocaleString() : 'N/A'}
        </span>
      )
    },
    {
      header: 'User',
      field: 'userEmail',
      render: (row) => (
        <span style={{ fontWeight: 500, color: '#93c5fd' }}>{row.userEmail || row.userId || 'SYSTEM'}</span>
      )
    },
    {
      header: 'Action',
      field: 'action',
      render: (row) => (
        <span
          style={{
            padding: '4px 10px',
            borderRadius: '6px',
            fontSize: '0.75rem',
            fontWeight: 700,
            background: row.action?.includes('DELETE') || row.action?.includes('CANCEL') || row.action?.includes('FAILED')
              ? 'rgba(239, 68, 68, 0.2)'
              : (row.action?.includes('CREATE') || row.action?.includes('SUCCESS')
                ? 'rgba(34, 197, 94, 0.2)'
                : 'rgba(59, 130, 246, 0.2)'),
            color: row.action?.includes('DELETE') || row.action?.includes('CANCEL') || row.action?.includes('FAILED')
              ? '#f87171'
              : (row.action?.includes('CREATE') || row.action?.includes('SUCCESS')
                ? '#4ade80'
                : '#60a5fa'),
            border: '1px solid currentColor'
          }}
        >
          {row.action}
        </span>
      )
    },
    {
      header: 'Entity Type',
      field: 'entityType',
      render: (row) => <code style={{ color: '#f59e0b', background: 'rgba(245, 158, 11, 0.1)', padding: '2px 6px', borderRadius: '4px' }}>{row.entityType || '—'}</code>
    },
    {
      header: 'Entity ID',
      field: 'entityId',
      render: (row) => (
        <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', fontFamily: 'monospace' }}>
          {row.entityId ? (row.entityId.length > 16 ? row.entityId.slice(0, 16) + '...' : row.entityId) : '—'}
        </span>
      )
    },
    {
      header: 'Details',
      field: 'details',
      render: (row) => (
        <span style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
          {typeof row.details === 'object' ? JSON.stringify(row.details) : row.details || '—'}
        </span>
      )
    }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Immutable Audit Trail</h1>
          <p className="page-subtitle">
            Cryptographically logged regulatory audit events tracking every operator action and optimization execution
          </p>
        </div>
        <div style={{ display: 'flex', gap: '12px' }}>
          <select
            className="form-control"
            value={actionFilter}
            onChange={(e) => setActionFilter(e.target.value)}
            style={{ width: '240px' }}
          >
            <option value="">All Operations</option>
            <option value="LOGIN_SUCCESS">LOGIN_SUCCESS</option>
            <option value="INCIDENT_CREATED">INCIDENT_CREATED</option>
            <option value="INCIDENT_STATUS_CHANGED">INCIDENT_STATUS_CHANGED</option>
            <option value="ZONE_CREATED">ZONE_CREATED</option>
            <option value="PLAN_GENERATED">PLAN_GENERATED</option>
            <option value="PLAN_APPROVED">PLAN_APPROVED</option>
            <option value="SIMULATION_CREATED">SIMULATION_CREATED</option>
            <option value="SIMULATION_EXECUTED">SIMULATION_EXECUTED</option>
            <option value="USER_REGISTERED">USER_REGISTERED</option>
          </select>
          <button className="btn btn-secondary" onClick={loadLogs}>
            🔄 Refresh
          </button>
        </div>
      </div>

      <div className="card">
        <DataTable
          columns={columns}
          data={logs}
          loading={loading}
          emptyMessage="No audit logs recorded for this criteria."
        />
      </div>
    </div>
  );
};
