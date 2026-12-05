import React, { useState, useEffect } from 'react';
import { useAuth } from '../auth/AuthContext';
import { notificationApi } from '../api';

export const Navbar = () => {
  const { user, logout } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [showNotifs, setShowNotifs] = useState(false);

  useEffect(() => {
    loadNotifications();
    const interval = setInterval(loadNotifications, 15000);
    return () => clearInterval(interval);
  }, []);

  const loadNotifications = () => {
    notificationApi.list()
      .then((res) => setNotifications(res.data || []))
      .catch(() => {});
  };

  const handleMarkAllRead = () => {
    notificationApi.markAllRead().then(() => {
      setNotifications(prev => prev.map(n => ({ ...n, read: true })));
    });
  };

  const unreadCount = notifications.filter(n => !n.read).length;

  return (
    <header style={{
      height: 'var(--navbar-height)',
      backgroundColor: 'var(--bg-secondary)',
      borderBottom: '1px solid var(--border-color)',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      padding: '0 28px',
      position: 'sticky',
      top: 0,
      zIndex: 100
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
        <span style={{ fontSize: '1.2rem', fontWeight: '800', color: '#fff', letterSpacing: '-0.5px' }}>
          CRISIS RESPONSE SYSTEM
        </span>
        <span style={{
          fontSize: '0.75rem',
          backgroundColor: '#3b82f6',
          color: '#fff',
          padding: '2px 8px',
          borderRadius: '4px',
          fontWeight: '700'
        }}>
          PHASE 8 LIVE
        </span>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: '20px' }}>
        {/* Notification Bell */}
        <div style={{ position: 'relative' }}>
          <button
            onClick={() => setShowNotifs(!showNotifs)}
            style={{
              background: 'none',
              border: 'none',
              color: 'var(--text-secondary)',
              cursor: 'pointer',
              fontSize: '1.2rem',
              display: 'flex',
              alignItems: 'center',
              position: 'relative',
              padding: '6px'
            }}
            title="Notifications"
          >
            🔔
            {unreadCount > 0 && (
              <span style={{
                position: 'absolute',
                top: 0,
                right: 0,
                background: 'var(--sev-critical)',
                color: '#fff',
                fontSize: '0.65rem',
                fontWeight: 'bold',
                borderRadius: '9999px',
                padding: '1px 5px'
              }}>
                {unreadCount}
              </span>
            )}
          </button>

          {showNotifs && (
            <div style={{
              position: 'absolute',
              right: 0,
              top: '40px',
              width: '320px',
              backgroundColor: 'var(--bg-secondary)',
              border: '1px solid var(--border-color)',
              borderRadius: 'var(--radius-md)',
              boxShadow: '0 10px 25px -5px rgba(0,0,0,0.5)',
              zIndex: 200,
              overflow: 'hidden'
            }}>
              <div style={{
                padding: '12px 16px',
                borderBottom: '1px solid var(--border-color)',
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center'
              }}>
                <span style={{ fontWeight: '600', fontSize: '0.85rem' }}>Notifications</span>
                {unreadCount > 0 && (
                  <button
                    onClick={handleMarkAllRead}
                    style={{ background: 'none', border: 'none', color: 'var(--primary)', fontSize: '0.75rem', cursor: 'pointer' }}
                  >
                    Mark all read
                  </button>
                )}
              </div>
              <div style={{ maxHeight: '260px', overflowY: 'auto' }}>
                {notifications.length > 0 ? (
                  notifications.slice(0, 6).map((n) => (
                    <div
                      key={n.id}
                      style={{
                        padding: '10px 16px',
                        borderBottom: '1px solid rgba(51,65,85,0.4)',
                        backgroundColor: n.read ? 'transparent' : 'rgba(59,130,246,0.08)',
                        fontSize: '0.8rem'
                      }}
                    >
                      <div style={{ fontWeight: '600', color: '#fff', marginBottom: '2px' }}>{n.type}</div>
                      <div style={{ color: 'var(--text-secondary)' }}>{n.message}</div>
                    </div>
                  ))
                ) : (
                  <div style={{ padding: '20px', textAlign: 'center', color: 'var(--text-muted)', fontSize: '0.85rem' }}>
                    No notifications
                  </div>
                )}
              </div>
            </div>
          )}
        </div>

        {/* User Info & Role */}
        <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
          <div style={{ textAlign: 'right' }}>
            <div style={{ fontSize: '0.85rem', fontWeight: '600', color: '#fff' }}>
              {user ? user.fullName : 'Guest'}
            </div>
            <div style={{ fontSize: '0.7rem', color: 'var(--text-muted)' }}>
              {user && user.roles ? user.roles[0] : 'VIEWER'}
            </div>
          </div>
          <button
            onClick={logout}
            className="btn btn-secondary btn-sm"
            style={{ padding: '5px 12px' }}
          >
            Logout
          </button>
        </div>
      </div>
    </header>
  );
};
