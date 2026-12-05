import React, { useState, useEffect, useRef } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export const ResetPasswordPage = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const { resetPassword, forgotPassword } = useAuth();

  const queryParams = new URLSearchParams(location.search);
  const initialEmail = queryParams.get('email') || '';

  const [email, setEmail] = useState(initialEmail);
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  // 6 separate OTP boxes
  const [otpDigits, setOtpDigits] = useState(['', '', '', '', '', '']);
  const otpRefs = [useRef(), useRef(), useRef(), useRef(), useRef(), useRef()];

  const [resendCooldown, setResendCooldown] = useState(45);
  const [resendStatus, setResendStatus] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  // Resend cooldown timer
  useEffect(() => {
    let timer;
    if (resendCooldown > 0) {
      timer = setInterval(() => setResendCooldown((prev) => prev - 1), 1000);
    }
    return () => clearInterval(timer);
  }, [resendCooldown]);

  // Focus first OTP box on load
  useEffect(() => {
    if (otpRefs[0].current) {
      otpRefs[0].current.focus();
    }
  }, []);

  // Live password requirements check
  const passwordChecks = {
    length: newPassword.length >= 8,
    uppercase: /[A-Z]/.test(newPassword),
    lowercase: /[a-z]/.test(newPassword),
    number: /[0-9]/.test(newPassword),
    special: /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(newPassword)
  };

  const isPasswordValid = Object.values(passwordChecks).every(Boolean);

  const handleDigitChange = (index, value) => {
    if (value.length > 1) value = value.slice(-1);
    if (!/^\d*$/.test(value)) return;

    const newDigits = [...otpDigits];
    newDigits[index] = value;
    setOtpDigits(newDigits);
    setError('');

    if (value && index < 5) {
      otpRefs[index + 1].current?.focus();
    }
  };

  const handleKeyDown = (index, e) => {
    if (e.key === 'Backspace' && !otpDigits[index] && index > 0) {
      otpRefs[index - 1].current?.focus();
    }
  };

  const handlePaste = (e) => {
    e.preventDefault();
    const pastedData = e.clipboardData.getData('text').trim();
    if (/^\d{6}$/.test(pastedData)) {
      setOtpDigits(pastedData.split(''));
      otpRefs[5].current?.focus();
    }
  };

  const handleResetSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!email || !email.trim()) {
      setError('Please provide your email address.');
      return;
    }

    const fullCode = otpDigits.join('');
    if (fullCode.length !== 6) {
      setError('Please enter the full 6-digit verification code.');
      return;
    }

    if (!isPasswordValid) {
      setError('New password must satisfy all password requirements below.');
      return;
    }

    if (newPassword !== confirmPassword) {
      setError('New password and confirm password do not match.');
      return;
    }

    setLoading(true);
    try {
      const res = await resetPassword(email.trim(), fullCode, newPassword, confirmPassword);
      setSuccess(res.message || 'Password reset successfully! Redirecting to login...');
      setTimeout(() => {
        navigate('/login');
      }, 2500);
    } catch (err) {
      const serverMsg = err.response?.data?.message || err.response?.data?.details?.code || err.response?.data?.details?.newPassword;
      setError(serverMsg || 'Failed to reset password. Please check your verification code.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendCode = async () => {
    if (resendCooldown > 0 || !email) return;
    setError('');
    setResendStatus('Resending verification code...');

    try {
      await forgotPassword(email.trim());
      setResendStatus('A fresh verification code has been dispatched to your email.');
      setResendCooldown(45);
      setOtpDigits(['', '', '', '', '', '']);
      otpRefs[0].current?.focus();
      setTimeout(() => setResendStatus(''), 6000);
    } catch (err) {
      setError('Unable to resend code right now.');
      setResendStatus('');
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
        maxWidth: '480px',
        backgroundColor: '#1e293b',
        borderRadius: '16px',
        boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.7)',
        border: '1px solid #334155',
        overflow: 'hidden'
      }}>
        {/* Header */}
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
            SECURITY CREDENTIALS
          </div>
          <h1 style={{ margin: 0, fontSize: '24px', fontWeight: '800' }}>
            Set New Password
          </h1>
          <p style={{ margin: '6px 0 0 0', fontSize: '13px', color: '#e0f2fe' }}>
            Enter the 6-digit code received via email and choose your new password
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

          {resendStatus && (
            <div style={{
              backgroundColor: '#064e3b',
              border: '1px solid #065f46',
              color: '#6ee7b7',
              padding: '12px 16px',
              borderRadius: '8px',
              fontSize: '13px',
              marginBottom: '20px'
            }}>
              {resendStatus}
            </div>
          )}

          <form onSubmit={handleResetSubmit}>
            {/* Email Field */}
            <div style={{ marginBottom: '16px' }}>
              <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                Account Email
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@organization.com"
                required
                style={{
                  width: '100%',
                  padding: '10px 14px',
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

            {/* 6-Digit OTP */}
            <div style={{ marginBottom: '20px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
                <label style={{ fontSize: '13px', fontWeight: '600', color: '#cbd5e1' }}>
                  6-Digit Reset Code
                </label>
                <button
                  type="button"
                  onClick={handleResendCode}
                  disabled={resendCooldown > 0 || !email}
                  style={{
                    background: 'none',
                    border: 'none',
                    color: resendCooldown > 0 ? '#64748b' : '#38bdf8',
                    cursor: resendCooldown > 0 ? 'not-allowed' : 'pointer',
                    fontSize: '12px',
                    fontWeight: '600'
                  }}
                >
                  {resendCooldown > 0 ? `Resend (${resendCooldown}s)` : 'Resend Code'}
                </button>
              </div>
              <div
                onPaste={handlePaste}
                style={{ display: 'flex', justifyContent: 'center', gap: '8px' }}
              >
                {otpDigits.map((digit, index) => (
                  <input
                    key={index}
                    ref={otpRefs[index]}
                    type="text"
                    inputMode="numeric"
                    maxLength={1}
                    value={digit}
                    onChange={(e) => handleDigitChange(index, e.target.value)}
                    onKeyDown={(e) => handleKeyDown(index, e)}
                    style={{
                      width: '46px',
                      height: '52px',
                      backgroundColor: '#0f172a',
                      border: `2px solid ${digit ? '#38bdf8' : '#334155'}`,
                      borderRadius: '8px',
                      color: '#38bdf8',
                      fontSize: '22px',
                      fontWeight: '800',
                      textAlign: 'center',
                      outline: 'none',
                      boxSizing: 'border-box',
                      fontFamily: 'monospace'
                    }}
                  />
                ))}
              </div>
            </div>

            {/* New Password */}
            <div style={{ marginBottom: '14px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                <label style={{ fontSize: '13px', fontWeight: '600', color: '#cbd5e1' }}>
                  New Password
                </label>
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  style={{ background: 'none', border: 'none', color: '#38bdf8', fontSize: '12px', cursor: 'pointer' }}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
              <input
                type={showPassword ? 'text' : 'password'}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                placeholder="Enter new password"
                required
                style={{
                  width: '100%',
                  padding: '10px 14px',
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

            {/* Password checklist */}
            <div style={{
              backgroundColor: '#0f172a',
              border: '1px solid #334155',
              borderRadius: '8px',
              padding: '12px 14px',
              marginBottom: '14px',
              fontSize: '12px'
            }}>
              <div style={{ fontWeight: '600', color: '#94a3b8', marginBottom: '6px' }}>Requirements:</div>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '4px' }}>
                <span style={{ color: passwordChecks.length ? '#34d399' : '#94a3b8' }}>
                  {passwordChecks.length ? '✓' : '○'} 8+ characters
                </span>
                <span style={{ color: passwordChecks.uppercase ? '#34d399' : '#94a3b8' }}>
                  {passwordChecks.uppercase ? '✓' : '○'} Uppercase (A-Z)
                </span>
                <span style={{ color: passwordChecks.lowercase ? '#34d399' : '#94a3b8' }}>
                  {passwordChecks.lowercase ? '✓' : '○'} Lowercase (a-z)
                </span>
                <span style={{ color: passwordChecks.number ? '#34d399' : '#94a3b8' }}>
                  {passwordChecks.number ? '✓' : '○'} Number (0-9)
                </span>
                <span style={{ color: passwordChecks.special ? '#34d399' : '#94a3b8' }}>
                  {passwordChecks.special ? '✓' : '○'} Special char (!@#)
                </span>
              </div>
            </div>

            {/* Confirm Password */}
            <div style={{ marginBottom: '22px' }}>
              <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                Confirm New Password
              </label>
              <input
                type={showPassword ? 'text' : 'password'}
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                placeholder="Re-enter new password"
                required
                style={{
                  width: '100%',
                  padding: '10px 14px',
                  backgroundColor: '#0f172a',
                  border: `1px solid ${confirmPassword && newPassword !== confirmPassword ? '#ef4444' : '#334155'}`,
                  borderRadius: '8px',
                  color: '#ffffff',
                  fontSize: '14px',
                  outline: 'none',
                  boxSizing: 'border-box'
                }}
              />
              {confirmPassword && newPassword !== confirmPassword && (
                <p style={{ margin: '6px 0 0 0', fontSize: '12px', color: '#f87171' }}>
                  Passwords do not match
                </p>
              )}
            </div>

            <button
              type="submit"
              disabled={loading || !isPasswordValid || newPassword !== confirmPassword || otpDigits.join('').length !== 6}
              style={{
                width: '100%',
                padding: '12px',
                backgroundColor: loading || !isPasswordValid || newPassword !== confirmPassword || otpDigits.join('').length !== 6 ? '#334155' : '#2563eb',
                color: '#ffffff',
                border: 'none',
                borderRadius: '8px',
                fontSize: '14px',
                fontWeight: '700',
                cursor: loading || !isPasswordValid || newPassword !== confirmPassword || otpDigits.join('').length !== 6 ? 'not-allowed' : 'pointer'
              }}
            >
              {loading ? 'Updating Password...' : 'Reset Password & Proceed to Login'}
            </button>

            <div style={{ textAlign: 'center', marginTop: '20px' }}>
              <Link to="/login" style={{ fontSize: '13px', color: '#38bdf8', textDecoration: 'none' }}>
                ← Remember your password? Sign In
              </Link>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};
