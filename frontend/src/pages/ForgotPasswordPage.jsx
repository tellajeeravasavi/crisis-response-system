import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export const ForgotPasswordPage = () => {
  const [email, setEmail] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const { forgotPassword } = useAuth();
  const navigate = useNavigate();

  const validateEmailFormat = (val) => {
    if (!val || !val.trim()) return 'Email address is required.';
    const clean = val.trim();
    if (clean.includes(' ')) return 'Email cannot contain spaces.';
    if (clean.includes('..')) return 'Email cannot contain consecutive dots.';
    const regex = /^[a-zA-Z0-9_+&*-]+(?:\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,7}$/;
    if (!regex.test(clean)) return 'Please provide a valid email address.';
    return '';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    const emailErr = validateEmailFormat(email);
    if (emailErr) {
      setError(emailErr);
      return;
    }

    setLoading(true);
    try {
      const res = await forgotPassword(email.trim());
      setSuccess(res.message || 'If an account exists, a 6-digit password reset code has been sent to your email.');
      setTimeout(() => {
        navigate(`/reset-password?email=${encodeURIComponent(email.trim())}`);
      }, 1500);
    } catch (err) {
      const serverMsg = err.response?.data?.message || err.response?.data?.details?.email;
      setError(serverMsg || 'Unable to process password reset request. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      minHeight: '100vh',
      backgroundColor: '#0b1120',
      padding: '24px',
      fontFamily: 'system-ui, -apple-system, sans-serif'
    }}>
      <div style={{
        width: '100%',
        maxWidth: '460px',
        backgroundColor: '#1e293b',
        borderRadius: '16px',
        boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.7)',
        border: '1px solid #334155',
        overflow: 'hidden'
      }}>
        <div style={{
          background: 'linear-gradient(135deg, #0284c7, #2563eb)',
          padding: '28px 32px',
          color: '#ffffff'
        }}>
          <div style={{
            display: 'inline-block',
            backgroundColor: 'rgba(255, 255, 255, 0.2)',
            padding: '4px 10px',
            borderRadius: '20px',
            fontSize: '11px',
            fontWeight: '700',
            letterSpacing: '1px',
            marginBottom: '10px'
          }}>
            ACCOUNT RECOVERY
          </div>
          <h1 style={{ margin: 0, fontSize: '24px', fontWeight: '800' }}>
            Forgot Password
          </h1>
          <p style={{ margin: '6px 0 0 0', fontSize: '13px', color: '#e0f2fe' }}>
            Enter your registered email to receive a 6-digit verification code
          </p>
        </div>

        <div style={{ padding: '32px' }}>
          {error && (
            <div style={{
              backgroundColor: '#451a1a',
              border: '1px solid #7f1d1d',
              color: '#fca5a5',
              padding: '12px 16px',
              borderRadius: '8px',
              fontSize: '13px',
              marginBottom: '20px'
            }}>
              {error}
            </div>
          )}

          {success && (
            <div style={{
              backgroundColor: '#064e3b',
              border: '1px solid #065f46',
              color: '#6ee7b7',
              padding: '12px 16px',
              borderRadius: '8px',
              fontSize: '13px',
              marginBottom: '20px'
            }}>
              {success}
            </div>
          )}

          <form onSubmit={handleSubmit}>
            <div style={{ marginBottom: '20px' }}>
              <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                Account Email Address
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@organization.com"
                required
                autoFocus
                style={{
                  width: '100%',
                  padding: '12px 14px',
                  backgroundColor: '#0f172a',
                  border: '1px solid #334155',
                  borderRadius: '8px',
                  color: '#ffffff',
                  fontSize: '14px',
                  outline: 'none',
                  boxSizing: 'border-box'
                }}
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              style={{
                width: '100%',
                padding: '12px',
                backgroundColor: loading ? '#334155' : '#2563eb',
                color: '#ffffff',
                border: 'none',
                borderRadius: '8px',
                fontSize: '14px',
                fontWeight: '700',
                cursor: loading ? 'not-allowed' : 'pointer'
              }}
            >
              {loading ? 'Sending Code...' : 'Send Password Reset Code'}
            </button>

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '24px' }}>
              <Link to="/login" style={{ fontSize: '13px', color: '#94a3b8', textDecoration: 'none' }}>
                ← Back to Login
              </Link>
              <Link to="/register" style={{ fontSize: '13px', color: '#38bdf8', fontWeight: '600', textDecoration: 'none' }}>
                Create an account
              </Link>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};
