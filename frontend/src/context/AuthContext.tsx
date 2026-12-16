import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  apiClient,
  registerUnauthorizedHandler,
  setAuthToken,
} from '../api/client';
import type { AuthResponse, User } from '../types/api';

interface AuthContextValue {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  isAdmin: boolean;
  login: (username: string, password: string) => Promise<void>;
  registerStaff: (username: string, fullName: string, password: string) => Promise<void>;
  bootstrapAdmin: (username: string, fullName: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const navigate = useNavigate();

  const logout = useCallback(() => {
    setAuthToken(null);
    setToken(null);
    setUser(null);
    navigate('/login', { replace: true });
  }, [navigate]);

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      setToken(null);
      setUser(null);
      navigate('/login', { replace: true });
    });
  }, [navigate]);

  const applyAuth = useCallback((data: AuthResponse) => {
    setAuthToken(data.token);
    setToken(data.token);
    setUser(data.user);
  }, []);

  const login = useCallback(
    async (username: string, password: string) => {
      const res = await apiClient.post<AuthResponse>('/auth/login', {
        username,
        password,
      });
      applyAuth(res.data);
    },
    [applyAuth]
  );

  const registerStaff = useCallback(
    async (username: string, fullName: string, password: string) => {
      const res = await apiClient.post<AuthResponse>('/auth/register', {
        username,
        fullName,
        password,
      });
      applyAuth(res.data);
    },
    [applyAuth]
  );

  const bootstrapAdmin = useCallback(
    async (username: string, fullName: string, password: string) => {
      const res = await apiClient.post<AuthResponse>('/auth/bootstrap', {
        username,
        fullName,
        password,
      });
      applyAuth(res.data);
    },
    [applyAuth]
  );

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        login,
        registerStaff,
        bootstrapAdmin,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
