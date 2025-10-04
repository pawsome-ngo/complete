// File: app/_layout.tsx

import { Slot, useRouter, useSegments } from 'expo-router';
import React, { useEffect } from 'react';
import { ActivityIndicator, View } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { AuthProvider, useAuth } from '../context/Auth';

const InitialLayout = () => {
  const { token, isLoading } = useAuth();
  const segments = useSegments();
  const router = useRouter();

  useEffect(() => {
    if (isLoading) return;

    const inAuthGroup = segments.length > 0; // Check if we are in any route.

    // This is the corrected logic
    if (!token && inAuthGroup) {
      // If the user is not signed in and is trying to access a protected route,
      // redirect them to the login screen.
      router.replace('/login');
    } else if (token && segments[0] === 'login') {
      // If the user is signed in and on the login page,
      // redirect them to the main app screen.
      router.replace('/');
    }
  }, [token, isLoading, segments]);


  if (isLoading) {
    return (
      <View style={{ flex: 1, justifyContent: 'center', alignItems: 'center' }}>
        <ActivityIndicator size="large" />
      </View>
    );
  }

  // This Slot renders the page.
  return <Slot />;
};

export default function RootLayout() {
  return (
    <AuthProvider>
      <SafeAreaProvider>
        <InitialLayout />
      </SafeAreaProvider>
    </AuthProvider>
  );
}