import React, { useState, useEffect, useRef } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export const LoginPage = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [step, setStep] = useState('CREDENTIALS'); // 'CREDENTIALS' | 'OTP'

  // 6 separate OTP digits
  const [otpDigits, setOtpDigits] = useState(['', '', '', '', '', '']);
  const otpRefs = [useRef(), useRef(), useRef(), useRef(), useRef(), useRef()];

  // Timers
  const [countdown, setCountdown] = useState(300); // 5 minutes
  const [resendCooldown, setResendCooldown] = useState(45); // 45s resend cooldown
  const [resendStatus, setResendStatus] = useState('');

  const [emailError, setEmailError] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { login, verifyOtp, resendOtp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const from = location.state?.from?.pathname || '/';

  // Countdown timer for 5-minute validity
  useEffect(() => {
    let timer;
    if (step === 'OTP' && countdown > 0) {
      timer = setInterval(() => setCountdown((prev) => prev - 1), 1000);
    }
    return () => clearInterval(timer);
  }, [step, countdown]);

  // Resend cooldown timer
  useEffect(() => {
    let cooldownTimer;
    if (step === 'OTP' && resendCooldown > 0) {
      cooldownTimer = setInterval(() => setResendCooldown((prev) => prev - 1), 1000);
    }
    return () => clearInterval(cooldownTimer);
  }, [step, resendCooldown]);

  // Focus first OTP box on entering OTP step
  useEffect(() => {
    if (step === 'OTP' && otpRefs[0].current) {
      otpRefs[0].current.focus();
    }
  }, [step]);

  // Email format validation
  const validateEmailFormat = (val) => {
    if (!val || !val.trim()) {
      return 'Email address is required.';
    }
    const clean = val.trim();
    if (clean.includes(' ')) {
      return 'Email cannot contain spaces.';
    }
    if (clean.includes('..')) {
      return 'Email cannot contain consecutive dots.';
    }
    const basicRegex = /^[a-zA-Z0-9_+&*-]+(?:\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,7}$/;
    if (!basicRegex.test(clean)) {
      return 'Please enter a valid email address (e.g. user@gmail.com, user@example.org).';
    }
    return '';
  };

  const handleEmailChange = (e) => {
    const val = e.target.value;
    setEmail(val);
    if (val.length > 3) {
      setEmailError(validateEmailFormat(val));
    } else {
      setEmailError('');
    }
  };

  const handleCredentialsSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const formatErr = validateEmailFormat(email);
    if (formatErr) {
      setEmailError(formatErr);
      setError(formatErr);
      return;
    }

    if (!password) {
      setError('Password is required.');
      return;
    }

    setLoading(true);
    try {
      const res = await login(email.trim(), password);

      if (res && res.requireOtp) {
        setOtpDigits(['', '', '', '', '', '']);
        setCountdown(300);
        setResendCooldown(45);
        setStep('OTP');
      } else {
        navigate(from, { replace: true });
      }
    } catch (err) {
      const details = err.response?.data?.details;
      const detailMsg = details ? Object.values(details)[0] : null;
      const serverMsg = detailMsg || err.response?.data?.message;
      setError(serverMsg || 'Authentication failed. Please verify your email and password.');
    } finally {
      setLoading(false);
    }
  };

  // 6-digit OTP box handlers
  const handleDigitChange = (index, value) => {
    if (value.length > 1) {
      value = value.slice(-1);
    }

    if (!/^\d*$/.test(value)) {
      return;
    }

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
      const digits = pastedData.split('');
      setOtpDigits(digits);
      otpRefs[5].current?.focus();
    }
  };

  const handleOtpSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const fullCode = otpDigits.join('');
    if (fullCode.length !== 6) {
      setError('Please enter the complete 6-digit verification code.');
      return;
    }

    setLoading(true);
    try {
      await verifyOtp(email.trim(), fullCode);
      navigate(from, { replace: true });
    } catch (err) {
      const details = err.response?.data?.details;
      const detailMsg = details ? Object.values(details)[0] : null;
      const serverMsg = detailMsg || err.response?.data?.message;
      setError(serverMsg || 'Invalid or expired verification code. Please check your email.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    if (resendCooldown > 0) return;
    setError('');
    setResendStatus('Sending fresh verification code...');

    try {
      await resendOtp(email.trim());
      setResendStatus('A fresh 6-digit verification code has been dispatched to your email.');
      setCountdown(300);
      setResendCooldown(45);
      setOtpDigits(['', '', '', '', '', '']);
      otpRefs[0].current?.focus();
      setTimeout(() => setResendStatus(''), 6000);
    } catch (err) {
      const details = err.response?.data?.details;
      const detailMsg = details ? Object.values(details)[0] : null;
      const serverMsg = detailMsg || err.response?.data?.message;
      setError(serverMsg || 'Unable to resend verification code. Please try again shortly.');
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
        maxWidth: '460px',
        backgroundColor: '#1e293b',
        borderRadius: '16px',
        boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.7)',
        border: '1px solid #334155',
        overflow: 'hidden'
      }}>
        {/* Top Header */}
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
            DISASTER MANAGEMENT PORTAL
          </div>
          <h1 style={{ margin: 0, fontSize: '24px', fontWeight: '800' }}>
            {step === 'CREDENTIALS' ? 'Sign In to Command' : 'Two-Factor Verification'}
          </h1>
          <p style={{ margin: '6px 0 0 0', fontSize: '13px', color: '#e0f2fe' }}>
            {step === 'CREDENTIALS'
              ? 'Authorized emergency response and disaster coordination'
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
              marginBottom: '20px',
              lineHeight: 1.4
            }}>
              {error}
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
              marginBottom: '20px',
              lineHeight: 1.4
            }}>
              {resendStatus}
            </div>
          )}

          {step === 'CREDENTIALS' ? (
            <form onSubmit={handleCredentialsSubmit}>
              <div style={{ marginBottom: '18px' }}>
                <label style={{ display: 'block', fontSize: '13px', fontWeight: '600', color: '#cbd5e1', marginBottom: '6px' }}>
                  Email Address
                </label>
                <input
                  type="email"
                  value={email}
                  onChange={handleEmailChange}
                  placeholder="operator@organization.com"
                  required
                  autoFocus
                  style={{
                    width: '100%',
                    padding: '12px 14px',
                    backgroundColor: '#0f172a',
                    border: `1px solid ${emailError ? '#ef4444' : '#334155'}`,
                    borderRadius: '8px',
                    color: '#ffffff',
                    fontSize: '14px',
                    outline: 'none',
                    boxSizing: 'border-box'
                  }}
                />
                {emailError && (
                  <p style={{ margin: '6px 0 0 0', fontSize: '12px', color: '#f87171' }}>
                    {emailError}
                  </p>
                )}
              </div>

              <div style={{ marginBottom: '12px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                  <label style={{ fontSize: '13px', fontWeight: '600', color: '#cbd5e1' }}>
                    Password
                  </label>
                  <Link
                    to="/forgot-password"
                    style={{ fontSize: '12px', color: '#38bdf8', textDecoration: 'none' }}
                  >
                    Forgot Password?
                  </Link>
                </div>
                <div style={{ position: 'relative' }}>
                  <input
                    type={showPassword ? 'text' : 'password'}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Enter your account password"
                    required
                    style={{
                      width: '100%',
                      padding: '12px 42px 12px 14px',
                      backgroundColor: '#0f172a',
                      border: '1px solid #334155',
                      borderRadius: '8px',
                      color: '#ffffff',
                      fontSize: '14px',
                      outline: 'none',
                      boxSizing: 'border-box'
                    }}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    style={{
                      position: 'absolute',
                      right: '12px',
                      top: '50%',
                      transform: 'translateY(-50%)',
                      background: 'none',
                      border: 'none',
                      color: '#94a3b8',
                      cursor: 'pointer',
                      fontSize: '13px'
                    }}
                  >
                    {showPassword ? 'Hide' : 'Show'}
                  </button>
                </div>
              </div>

              <button
                type="submit"
                disabled={loading || !!emailError}
                style={{
                  width: '100%',
                  marginTop: '16px',
                  padding: '12px',
                  backgroundColor: loading || emailError ? '#334155' : '#2563eb',
                  color: '#ffffff',
                  border: 'none',
                  borderRadius: '8px',
                  fontSize: '14px',
                  fontWeight: '700',
                  cursor: loading || emailError ? 'not-allowed' : 'pointer',
                  transition: 'background-color 0.15s ease'
                }}
              >
                {loading ? 'Authenticating...' : 'Sign In & Request 2FA Code'}
              </button>

              <div style={{ textAlign: 'center', marginTop: '24px' }}>
                <span style={{ fontSize: '13px', color: '#94a3b8' }}>
                  Need a new account?{' '}
                </span>
                <Link
                  to="/register"
                  style={{ fontSize: '13px', color: '#38bdf8', fontWeight: '600', textDecoration: 'none' }}
                >
                  Register here
                </Link>
              </div>
            </form>
          ) : (
            <form onSubmit={handleOtpSubmit}>
              <div style={{
                backgroundColor: '#0f172a',
                border: '1px solid #334155',
                borderRadius: '10px',
                padding: '16px',
                marginBottom: '24px',
                textAlign: 'center'
              }}>
                <div style={{ fontSize: '12px', color: '#94a3b8', marginBottom: '4px' }}>
                  Check your inbox for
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
                  Enter 6-Digit Passcode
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
                {loading ? 'Verifying 2FA...' : 'Verify Code & Enter Command'}
              </button>

              {/* Resend and Back Buttons */}
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '20px' }}>
                <button
                  type="button"
                  onClick={() => {
                    setStep('CREDENTIALS');
                    setError('');
                  }}
                  style={{
                    background: 'none',
                    border: 'none',
                    color: '#94a3b8',
                    cursor: 'pointer',
                    fontSize: '13px',
                    padding: 0
                  }}
                >
                  ← Back to Login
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
                    fontWeight: '600',
                    padding: 0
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
