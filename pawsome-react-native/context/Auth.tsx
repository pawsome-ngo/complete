// File: context/Auth.tsx

import AsyncStorage from '@react-native-async-storage/async-storage';
import React, { createContext, useContext, useEffect, useState } from 'react';

interface AuthContextType {
  signIn: (token: string) => Promise<void>;
  signOut: () => Promise<void>;
  token: string | null;
  isLoading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

// This hook can be used to access the user info.
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}

// This component will wrap our app
export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [token, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const loadToken = async () => {
      const storedToken = await AsyncStorage.getItem('jwtToken');
      setToken(storedToken);
      setIsLoading(false);
    };
    loadToken();
  }, []);

  const signIn = async (newToken: string) => {
    setToken(newToken);
    await AsyncStorage.setItem('jwtToken', newToken);
  };

  const signOut = async () => {
    setToken(null);
    await AsyncStorage.removeItem('jwtToken');
  };

  return (
    <AuthContext.Provider value={{ signIn, signOut, token, isLoading }}>
      {children}
    </AuthContext.Provider>
  );
}