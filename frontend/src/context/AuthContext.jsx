import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, registerAuthHandlers } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [authNotice, setAuthNotice] = useState(null);

  const loadSession = useCallback(async () => {
    try {
      const profile = await authApi.me();
      setUser(profile);
    } catch {
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    registerAuthHandlers({
      onUnauthorized: () => {
        setUser(null);
        setAuthNotice('Your session expired. Please sign in again.');
      },
      onForbidden: (msg) => {
        setAuthNotice(msg);
      },
    });
    loadSession();
  }, [loadSession]);

  const login = async (email, password) => {
    setAuthNotice(null);
    const data = await authApi.login({ email, password });
    setUser(data.user);
    return data;
  };

  const register = async (fullName, email, password) => {
    setAuthNotice(null);
    return authApi.register({ fullName, email, password });
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
    }
  };

  const clearNotice = () => setAuthNotice(null);

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: Boolean(user),
        isAdmin: user?.role === 'ADMIN',
        authNotice,
        clearNotice,
        login,
        register,
        logout,
        refreshSession: loadSession,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
