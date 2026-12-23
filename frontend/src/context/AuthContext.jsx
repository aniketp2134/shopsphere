import React, { createContext, useContext, useState } from 'react';
import { AuthAPI } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('user');
    return saved ? JSON.parse(saved) : null;
  });

  const saveSession = (data) => {
    localStorage.setItem('accessToken', data.accessToken);
    localStorage.setItem('refreshToken', data.refreshToken);
    const userObj = {
      userId: data.userId,
      fullName: data.fullName,
      email: data.email,
      roles: data.roles || []
    };
    localStorage.setItem('user', JSON.stringify(userObj));
    setUser(userObj);
  };

  const login = async (email, password) => {
    const res = await AuthAPI.login({ email, password });
    saveSession(res.data);
    return res.data;
  };

  const register = async (payload) => {
    const res = await AuthAPI.register(payload);
    saveSession(res.data);
    return res.data;
  };

  const logout = () => {
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');
    setUser(null);
  };

  const isAdmin = user?.roles?.includes('ROLE_ADMIN') || false;

  return (
    <AuthContext.Provider value={{ user, isAdmin, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
