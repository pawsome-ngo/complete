// File: app/(tabs)/_layout.tsx

import { FontAwesome } from '@expo/vector-icons';
import { Tabs } from 'expo-router';
import React from 'react';

export default function TabLayout() {
  return (
    <Tabs
      screenOptions={{
        tabBarActiveTintColor: '#3498db',
        headerShown: false,
      }}>
      <Tabs.Screen
        name="index" // app/(tabs)/index.tsx
        options={{
          title: 'Live',
          tabBarIcon: ({ color }) => <FontAwesome size={28} name="flash" color={color} />,
        }}
      />
      <Tabs.Screen
        name="my-cases" // app/(tabs)/my-cases.tsx
        options={{
          title: 'My Cases',
          tabBarIcon: ({ color }) => <FontAwesome size={28} name="briefcase" color={color} />,
        }}
      />
      <Tabs.Screen
        name="standings" // New Screen
        options={{
          title: 'Standings',
          tabBarIcon: ({ color }) => <FontAwesome size={28} name="star" color={color} />,
        }}
      />
      <Tabs.Screen
        name="volunteers" // New Screen
        options={{
          title: 'Volunteers',
          tabBarIcon: ({ color }) => <FontAwesome size={28} name="users" color={color} />,
        }}
      />
      <Tabs.Screen
        name="profile" // app/(tabs)/profile.tsx
        options={{
          title: 'Profile',
          tabBarIcon: ({ color }) => <FontAwesome size={28} name="user" color={color} />,
        }}
      />
    </Tabs>
  );
}