import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export const Sidebar = () => {
  const { hasRole } = useAuth();

  const navItems = [
    { to: '/', label: 'Dashboard', icon: '📊' },
    { to: '/incidents', label: 'Incidents & Zones', icon: '🚨' },
    { to: '/resources', label: 'Resources & Stock', icon: '🚑' },
    { to: '/facilities', label: 'Hospitals & Shelters', icon: '🏥' },
    { to: '/network', label: 'Road Network', icon: '🛣️' },
    { to: '/plans', label: 'Response Plans', icon: '📋' },
    { to: '/simulations', label: 'What-If Simulations', icon: '🧪' },
    { to: '/ai', label: 'AI Assistant & RAG', icon: '🤖' },
  ];

  const adminItems = [
    { to: '/audit-logs', label: 'Audit Trail', icon: '📜' },
    { to: '/users', label: 'User Admin', icon: '👥' },
  ];

  return (
    <aside style={{
      width: 'var(--sidebar-width)',
      backgroundColor: 'var(--bg-secondary)',
      borderRight: '1px solid var(--border-color)',
      position: 'fixed',
      top: 0,
      bottom: 0,
      left: 0,
      display: 'flex',
      flexDirection: 'column',
      zIndex: 110,
    }}>
      <div style={{
        height: 'var(--navbar-height)',
        display: 'flex',
        alignItems: 'center',
        padding: '0 24px',
        borderBottom: '1px solid var(--border-color)',
        gap: '10px'
      }}>
        <div style={{
          width: '32px',
          height: '32px',
          borderRadius: '8px',
          backgroundColor: '#ef4444',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: '#fff',
          fontWeight: 'bold'
        }}>
          CR
        </div>
        <div>
          <div style={{ fontWeight: '700', fontSize: '0.95rem', color: '#fff' }}>CrisisHub</div>
          <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>Disaster Response</div>
        </div>
      </div>

      <nav style={{ padding: '20px 14px', flex: 1, overflowY: 'auto' }}>
        <div style={{ fontSize: '0.7rem', fontWeight: '700', color: 'var(--text-muted)', textTransform: 'uppercase', padding: '0 12px 10px' }}>
          Operations
        </div>
        {navItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === '/'}
            style={({ isActive }) => ({
              display: 'flex',
              alignItems: 'center',
              gap: '12px',
              padding: '10px 14px',
              borderRadius: 'var(--radius-sm)',
              fontSize: '0.9rem',
              fontWeight: '500',
              marginBottom: '4px',
              color: isActive ? '#fff' : 'var(--text-secondary)',
              backgroundColor: isActive ? 'var(--primary-light)' : 'transparent',
              borderLeft: isActive ? '3px solid var(--primary)' : '3px solid transparent',
              textDecoration: 'none',
              transition: 'all var(--transition-fast)'
            })}
          >
            <span>{item.icon}</span>
            <span>{item.label}</span>
          </NavLink>
        ))}

        {hasRole('ADMIN') && (
          <>
            <div style={{ fontSize: '0.7rem', fontWeight: '700', color: 'var(--text-muted)', textTransform: 'uppercase', padding: '24px 12px 10px' }}>
              Administration
            </div>
            {adminItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                style={({ isActive }) => ({
                  display: 'flex',
                  alignItems: 'center',
                  gap: '12px',
                  padding: '10px 14px',
                  borderRadius: 'var(--radius-sm)',
                  fontSize: '0.9rem',
                  fontWeight: '500',
                  marginBottom: '4px',
                  color: isActive ? '#fff' : 'var(--text-secondary)',
                  backgroundColor: isActive ? 'var(--primary-light)' : 'transparent',
                  borderLeft: isActive ? '3px solid var(--primary)' : '3px solid transparent',
                  textDecoration: 'none',
                  transition: 'all var(--transition-fast)'
                })}
              >
                <span>{item.icon}</span>
                <span>{item.label}</span>
              </NavLink>
            ))}
          </>
        )}
      </nav>

      <div style={{ padding: '16px 20px', borderTop: '1px solid var(--border-color)', fontSize: '0.75rem', color: 'var(--text-muted)' }}>
        Demo Mode &bull; Simulated Konaseema Network
      </div>
    </aside>
  );
};
