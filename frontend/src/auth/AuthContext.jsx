import React, { createContext, useContext, useState, useEffect } from 'react';
import { authApi } from '../api';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [token, setToken] = useState(() => localStorage.getItem('token'));
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('user');
    return saved ? JSON.parse(saved) : null;
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (token) {
      authApi.me()
        .then((res) => {
          setUser(res.data);
          localStorage.setItem('user', JSON.stringify(res.data));
        })
        .catch(() => {
          logout();
        })
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
  }, [token]);

  const login = async (email, password) => {
    const res = await authApi.login({ email, password });
    const data = res.data;

    // Check if 2FA OTP is required
    if (data.require_otp || data.requireOtp) {
      return {
        requireOtp: true,
        email: data.email,
        message: data.message
      };
    }

    // Direct token received (if any fallback)
    if (data.token) {
      localStorage.setItem('token', data.token);
      setToken(data.token);

      const meRes = await authApi.me();
      setUser(meRes.data);
      localStorage.setItem('user', JSON.stringify(meRes.data));
      return meRes.data;
    }

    return data;
  };

  const verifyOtp = async (email, code) => {
    const res = await authApi.verifyLoginOtp({ email, code });
    const data = res.data;

    localStorage.setItem('token', data.token);
    setToken(data.token);

    if (data.user) {
      setUser(data.user);
      localStorage.setItem('user', JSON.stringify(data.user));
    } else {
      const meRes = await authApi.me();
      setUser(meRes.data);
      localStorage.setItem('user', JSON.stringify(meRes.data));
    }

    return data.user;
  };

  const resendOtp = async (email) => {
    const res = await authApi.resendLoginOtp({ email });
    return res.data;
  };

  const register = async (fullName, email, password) => {
    const res = await authApi.register({ fullName, email, password });
    return res.data;
  };

  const verifyEmail = async (email, code) => {
    const res = await authApi.verifyEmail({ email, code });
    return res.data;
  };

  const forgotPassword = async (email) => {
    const res = await authApi.forgotPassword({ email });
    return res.data;
  };

  const verifyResetOtp = async (email, code) => {
    const res = await authApi.verifyResetOtp({ email, code });
    return res.data;
  };

  const resetPassword = async (email, code, newPassword, confirmPassword) => {
    const res = await authApi.resetPassword({ email, code, newPassword, confirmPassword });
    return res.data;
  };

  const logout = () => {
    authApi.logout().catch(() => {});
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    setToken(null);
    setUser(null);
  };

  const hasRole = (role) => {
    if (!user || !user.roles) return false;
    return user.roles.includes(role) || user.roles.includes(`ROLE_${role}`);
  };

  const hasAnyRole = (...roles) => {
    return roles.some(role => hasRole(role));
  };

  return (
    <AuthContext.Provider value={{
      token,
      user,
      loading,
      login,
      verifyOtp,
      verifyLoginOtp: verifyOtp,
      resendOtp,
      resendLoginOtp: resendOtp,
      register,
      verifyEmail,
      forgotPassword,
      verifyResetOtp,
      resetPassword,
      logout,
      hasRole,
      hasAnyRole,
      isAuthenticated: !!token && !!user
    }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
