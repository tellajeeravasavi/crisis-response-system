import React, { useState, useEffect, useRef } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export const RegisterPage = () => {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const [step, setStep] = useState('FORM'); // 'FORM' | 'VERIFY_EMAIL'
  const [otpDigits, setOtpDigits] = useState(['', '', '', '', '', '']);
  const otpRefs = [useRef(), useRef(), useRef(), useRef(), useRef(), useRef()];

  const [countdown, setCountdown] = useState(300);
  const [resendCooldown, setResendCooldown] = useState(45);
  const [resendStatus, setResendStatus] = useState('');

  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');
  const [loading, setLoading] = useState(false);

  const { register, verifyEmail, resendOtp } = useAuth();
  const navigate = useNavigate();

  // Countdown timer for 5-minute validity
  useEffect(() => {
    let timer;
    if (step === 'VERIFY_EMAIL' && countdown > 0) {
      timer = setInterval(() => setCountdown((prev) => prev - 1), 1000);
    }
    return () => clearInterval(timer);
  }, [step, countdown]);

  // Resend cooldown timer
  useEffect(() => {
    let cooldownTimer;
    if (step === 'VERIFY_EMAIL' && resendCooldown > 0) {
      cooldownTimer = setInterval(() => setResendCooldown((prev) => prev - 1), 1000);
    }
    return () => clearInterval(cooldownTimer);
  }, [step, resendCooldown]);

  // Auto focus first OTP box on entering verification step
  useEffect(() => {
    if (step === 'VERIFY_EMAIL' && otpRefs[0].current) {
      otpRefs[0].current.focus();
    }
  }, [step]);

  // Live password requirements
  const passwordChecks = {
    length: password.length >= 8,
    uppercase: /[A-Z]/.test(password),
    lowercase: /[a-z]/.test(password),
    number: /[0-9]/.test(password),
    special: /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(password)
  };

  const isPasswordValid = Object.values(passwordChecks).every(Boolean);

  const validateEmailFormat = (val) => {
    if (!val || !val.trim()) return 'Email address is required.';
    const clean = val.trim();
    if (clean.includes(' ')) return 'Email cannot contain spaces.';
    if (clean.includes('..')) return 'Email cannot contain consecutive dots.';
    const regex = /^[a-zA-Z0-9_+&*-]+(?:\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,7}$/;
    if (!regex.test(clean)) return 'Please provide a valid email (e.g. user@gmail.com, user@example.org).';
    return '';
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const emailErr = validateEmailFormat(email);
    if (emailErr) {
      setError(emailErr);
      return;
    }

    if (!isPasswordValid) {
      setError('Please ensure your password satisfies all security requirements.');
      return;
    }

    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      await register(fullName.trim(), email.trim(), password);
      setStep('VERIFY_EMAIL');
      setCountdown(300);
      setResendCooldown(45);
      setSuccessMsg(`A 6-digit verification code has been dispatched to ${email}.`);
    } catch (err) {
      const details = err.response?.data?.details;
      const detailMsg = details ? Object.values(details)[0] : null;
      const serverMsg = detailMsg || err.response?.data?.message;
      setError(serverMsg || 'Registration failed. An account with this email may already exist.');
    } finally {
      setLoading(false);
    }
  };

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

  const handleVerifyEmailSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const fullCode = otpDigits.join('');
    if (fullCode.length !== 6) {
      setError('Please enter the full 6-digit verification code.');
      return;
    }

    setLoading(true);
    try {
      await verifyEmail(email.trim(), fullCode);
      setSuccessMsg('Email verified successfully! Redirecting to login...');
      setTimeout(() => navigate('/login'), 2000);
    } catch (err) {
      const serverMsg = err.response?.data?.message || err.response?.data?.details?.code;
      setError(serverMsg || 'Invalid or expired verification code.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    if (resendCooldown > 0) return;
    setError('');
    setResendStatus('Sending fresh code...');

    try {
      await resendOtp(email.trim());
      setResendStatus('A fresh verification code has been dispatched to your email.');
      setCountdown(300);
      setResendCooldown(45);
      setOtpDigits(['', '', '', '', '', '']);
      otpRefs[0].current?.focus();
      setTimeout(() => setResendStatus(''), 6000);
    } catch (err) {
      const serverMsg = err.response?.data?.message || err.response?.data?.details?.cooldown;
      setError(serverMsg || 'Unable to resend verification code right now.');
      setResendStatus('');
    }
  };

  const formatTimer = (seconds) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}:${secs < 10 ? '0' : ''}${secs}`;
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
            OPERATOR REGISTRATION
          </div>
          <h1 style={{ margin: 0, fontSize: '24px', fontWeight: '800' }}>
            {step === 'FORM' ? 'Create Disaster Access Account' : 'Verify Email Ownership'}
          </h1>
          <p style={{ margin: '6px 0 0 0', fontSize: '13px', color: '#e0f2fe' }}>
            {step === 'FORM'
              ? 'Join the crisis coordination and disaster telemetry team'
              : `Security code sent to ${email}`}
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
              <div>{error}</div>
              {error.toLowerCase().includes('already exist') && (
                <div style={{ marginTop: '8px' }}>
                  <Link to="/login" style={{ color: '#93c5fd', textDecoration: 'underline', fontWeight: '600' }}>
                    Go to Sign In &rarr;
                  </Link>
                </div>
              )}
            </div>
          )}

          {successMsg && (
            <div style={{
              backgroundColor: '#064e3b',
              border: '1px solid #065f46',
              color: '#6ee7b7',
              padding: '12px 16px',
              borderRadius: '8px',
              fontSize: '13px',
              marginBottom: '20px'
            }}>
              {successMsg}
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

          {step === 'FORM' ? (
            <form onSubmit={handleRegisterSubmit}>
              <div style={{ marginBottom: '16px' }}>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                  Full Name
                </label>
                <input
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Officer Jane Doe"
                  required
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

              <div style={{ marginBottom: '16px' }}>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                  Email Address
                </label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="name@organization.com"
                  required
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

              <div style={{ marginBottom: '16px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                  <label style={{ fontSize: '13px', fontWeight: '600', color: '#cbd5e1' }}>
                    Password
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
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Min 8 chars, uppercase, lowercase, number, symbol"
                  required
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

              {/* Password checklist */}
              <div style={{
                backgroundColor: '#0f172a',
                border: '1px solid #334155',
                borderRadius: '8px',
                padding: '12px 14px',
                marginBottom: '16px',
                fontSize: '12px'
              }}>
                <div style={{ fontWeight: '600', color: '#94a3b8', marginBottom: '6px' }}>Password Security Requirements:</div>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '4px' }}>
                  <span style={{ color: passwordChecks.length ? '#34d399' : '#94a3b8' }}>
                    {passwordChecks.length ? '✓' : '○'} At least 8 characters
                  </span>
                  <span style={{ color: passwordChecks.uppercase ? '#34d399' : '#94a3b8' }}>
                    {passwordChecks.uppercase ? '✓' : '○'} One uppercase letter (A-Z)
                  </span>
                  <span style={{ color: passwordChecks.lowercase ? '#34d399' : '#94a3b8' }}>
                    {passwordChecks.lowercase ? '✓' : '○'} One lowercase letter (a-z)
                  </span>
                  <span style={{ color: passwordChecks.number ? '#34d399' : '#94a3b8' }}>
                    {passwordChecks.number ? '✓' : '○'} One number (0-9)
                  </span>
                  <span style={{ color: passwordChecks.special ? '#34d399' : '#94a3b8' }}>
                    {passwordChecks.special ? '✓' : '○'} One special symbol (!@#$)
                  </span>
                </div>
              </div>

              <div style={{ marginBottom: '20px' }}>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                  Confirm Password
                </label>
                <input
                  type={showPassword ? 'text' : 'password'}
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Re-enter password"
                  required
                  style={{
                    width: '100%',
                    padding: '12px 14px',
                    backgroundColor: '#0f172a',
                    border: `1px solid ${confirmPassword && password !== confirmPassword ? '#ef4444' : '#334155'}`,
                    borderRadius: '8px',
                    color: '#ffffff',
                    fontSize: '14px',
                    outline: 'none',
                    boxSizing: 'border-box'
                  }}
                />
                {confirmPassword && password !== confirmPassword && (
                  <p style={{ margin: '6px 0 0 0', fontSize: '12px', color: '#f87171' }}>
                    Passwords do not match
                  </p>
                )}
              </div>

              <button
                type="submit"
                disabled={loading || !isPasswordValid || password !== confirmPassword}
                style={{
                  width: '100%',
                  padding: '12px',
                  backgroundColor: loading || !isPasswordValid || password !== confirmPassword ? '#334155' : '#2563eb',
                  color: '#ffffff',
                  border: 'none',
                  borderRadius: '8px',
                  fontSize: '14px',
                  fontWeight: '700',
                  cursor: loading || !isPasswordValid || password !== confirmPassword ? 'not-allowed' : 'pointer'
                }}
              >
                {loading ? 'Creating Account...' : 'Register & Send Verification Code'}
              </button>

              <div style={{ textAlign: 'center', marginTop: '20px' }}>
                <span style={{ fontSize: '13px', color: '#94a3b8' }}>Already have an account? </span>
                <Link to="/login" style={{ fontSize: '13px', color: '#38bdf8', fontWeight: '600', textDecoration: 'none' }}>
                  Sign in
                </Link>
              </div>
            </form>
          ) : (
            <form onSubmit={handleVerifyEmailSubmit}>
              <div style={{
                backgroundColor: '#0f172a',
                border: '1px solid #334155',
                borderRadius: '10px',
                padding: '16px',
                marginBottom: '24px',
                textAlign: 'center'
              }}>
                <div style={{ fontSize: '12px', color: '#94a3b8', marginBottom: '4px' }}>
                  Verification code sent to
                </div>
                <div style={{ fontSize: '14px', fontWeight: '700', color: '#38bdf8', wordBreak: 'break-all' }}>
                  {email}
                </div>
                <div style={{
                  display: 'inline-block',
                  marginTop: '10px',
                  padding: '4px 10px',
                  borderRadius: '6px',
                  backgroundColor: countdown < 60 ? '#451a1a' : '#1e293b',
                  color: countdown < 60 ? '#fca5a5' : '#cbd5e1',
                  fontSize: '12px',
                  fontWeight: '600'
                }}>
                  ⏱ Code expires in: {formatTimer(countdown)}
                </div>
              </div>

              {/* 6 Digit Input Boxes */}
              <div style={{ marginBottom: '24px' }}>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '12px', textAlign: 'center' }}>
                  Enter 6-Digit Verification Code
                </label>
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
                        height: '54px',
                        backgroundColor: '#0f172a',
                        border: `2px solid ${digit ? '#38bdf8' : '#334155'}`,
                        borderRadius: '8px',
                        color: '#38bdf8',
                        fontSize: '24px',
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

              <button
                type="submit"
                disabled={loading || otpDigits.join('').length !== 6 || countdown <= 0}
                style={{
                  width: '100%',
                  padding: '12px',
                  backgroundColor: loading || otpDigits.join('').length !== 6 || countdown <= 0 ? '#334155' : '#2563eb',
                  color: '#ffffff',
                  border: 'none',
                  borderRadius: '8px',
                  fontSize: '14px',
                  fontWeight: '700',
                  cursor: loading || otpDigits.join('').length !== 6 || countdown <= 0 ? 'not-allowed' : 'pointer'
                }}
              >
                {loading ? 'Verifying...' : 'Verify Email & Complete Registration'}
              </button>

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '20px' }}>
                <button
                  type="button"
                  onClick={() => {
                    setStep('FORM');
                    setError('');
                  }}
                  style={{ background: 'none', border: 'none', color: '#94a3b8', cursor: 'pointer', fontSize: '13px' }}
                >
                  ← Edit details
                </button>

                <button
                  type="button"
                  onClick={handleResendOtp}
                  disabled={resendCooldown > 0}
                  style={{
                    background: 'none',
                    border: 'none',
                    color: resendCooldown > 0 ? '#64748b' : '#38bdf8',
                    cursor: resendCooldown > 0 ? 'not-allowed' : 'pointer',
                    fontSize: '13px',
                    fontWeight: '600'
                  }}
                >
                  {resendCooldown > 0 ? `Resend Code in ${resendCooldown}s` : 'Resend Code'}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
