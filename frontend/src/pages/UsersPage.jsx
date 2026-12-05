import React, { useState, useEffect } from 'react';
import { adminApi } from '../api';
import { DataTable } from '../components/DataTable';

export const UsersPage = () => {
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(false);

  const [actionLoading, setActionLoading] = useState(null);
  const [msg, setMsg] = useState('');

  useEffect(() => {
    loadUsers();
  }, []);

  const loadUsers = async () => {
    setLoading(true);
    try {
      const res = await adminApi.users();
      const data = res.data.content || res.data || [];
      setUsers(data);
    } catch (err) {
      console.error('Failed to load users', err);
    } finally {
      setLoading(false);
    }
  };

  const handleRoleChange = async (userId, newRole) => {
    setActionLoading(userId);
    try {
      await adminApi.updateRoles(userId, [newRole]);
      setMsg(`Role updated to ${newRole} successfully.`);
      await loadUsers();
      setTimeout(() => setMsg(''), 4000);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update user role');
    } finally {
      setActionLoading(null);
    }
  };

  const handleToggleEnabled = async (userId, currentEnabled) => {
    setActionLoading(userId);
    try {
      await adminApi.updateEnabled(userId, !currentEnabled);
      setMsg(`User ${!currentEnabled ? 'enabled' : 'disabled'} successfully.`);
      await loadUsers();
      setTimeout(() => setMsg(''), 4000);
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update user status');
    } finally {
      setActionLoading(null);
    }
  };

  const columns = [
    {
      header: 'Full Name',
      field: 'fullName',
      render: (row) => <strong style={{ color: '#fff' }}>{row.fullName || row.email?.split('@')[0] || 'Operator'}</strong>
    },
    {
      header: 'Email',
      field: 'email',
      render: (row) => <span style={{ color: '#93c5fd' }}>{row.email}</span>
    },
    {
      header: 'Roles',
      field: 'roles',
      render: (row) => (
        <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
          {(row.roles || ['OPERATOR']).map((r, i) => (
            <span
              key={i}
              style={{
                background: 'rgba(59, 130, 246, 0.2)',
                color: '#60a5fa',
                border: '1px solid rgba(59, 130, 246, 0.4)',
                padding: '2px 8px',
                borderRadius: '4px',
                fontSize: '0.75rem',
                fontWeight: 700
              }}
            >
              {typeof r === 'string' ? r.replace('ROLE_', '') : r.name?.replace('ROLE_', '')}
            </span>
          ))}
        </div>
      )
    },
    {
      header: 'Status',
      field: 'enabled',
      render: (row) => (
        <span
          style={{
            padding: '2px 8px',
            borderRadius: '12px',
            background: row.enabled !== false ? 'rgba(34, 197, 94, 0.15)' : 'rgba(239, 68, 68, 0.15)',
            color: row.enabled !== false ? '#4ade80' : '#f87171',
            border: '1px solid currentColor',
            fontSize: '0.75rem',
            fontWeight: 700
          }}
        >
          {row.enabled !== false ? '● ACTIVE' : '○ DISABLED'}
        </span>
      )
    },
    {
      header: 'Registered',
      field: 'createdAt',
      render: (row) => (
        <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
          {row.createdAt ? new Date(row.createdAt).toLocaleDateString() : 'System Seed'}
        </span>
      )
    },
    {
      header: 'Manage RBAC & Status',
      render: (row) => {
        const currentRole = Array.isArray(row.roles) && row.roles.length > 0
          ? (typeof row.roles[0] === 'string' ? row.roles[0].replace('ROLE_', '') : row.roles[0].name?.replace('ROLE_', ''))
          : 'VIEWER';

        return (
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <select
              className="form-select"
              style={{
                fontSize: '0.75rem',
                padding: '3px 8px',
                borderRadius: '4px',
                background: 'var(--bg-primary)',
                color: '#fff',
                border: '1px solid var(--border-color)',
                width: 'auto'
              }}
              value={currentRole}
              disabled={actionLoading === row.id}
              onChange={(e) => handleRoleChange(row.id, e.target.value)}
            >
              <option value="ADMIN">ADMIN</option>
              <option value="RESPONSE_COORDINATOR">COORDINATOR</option>
              <option value="FIELD_OPERATOR">OPERATOR</option>
              <option value="VIEWER">VIEWER</option>
            </select>

            <button
              className={`btn btn-sm ${row.enabled !== false ? 'btn-secondary' : 'btn-primary'}`}
              style={{ fontSize: '0.75rem', padding: '3px 8px' }}
              disabled={actionLoading === row.id}
              onClick={() => handleToggleEnabled(row.id, row.enabled !== false)}
            >
              {actionLoading === row.id ? '...' : (row.enabled !== false ? 'Disable' : 'Enable')}
            </button>
          </div>
        );
      }
    }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Operator & User Directory</h1>
          <p className="page-subtitle">
            Manage system operators, role-based access control permissions, and emergency dispatch accounts
          </p>
        </div>
        <button className="btn btn-secondary" onClick={loadUsers}>
          🔄 Refresh
        </button>
      </div>

      {msg && (
        <div style={{
          background: 'rgba(34, 197, 94, 0.15)',
          border: '1px solid rgba(34, 197, 94, 0.4)',
          color: '#4ade80',
          padding: '10px 14px',
          borderRadius: '8px',
          fontSize: '0.85rem',
          marginBottom: '16px'
        }}>
          ✓ {msg}
        </div>
      )}

      <div className="card">
        <DataTable
          columns={columns}
          data={users}
          loading={loading}
          emptyMessage="No registered users found."
        />
      </div>
    </div>
  );
};
