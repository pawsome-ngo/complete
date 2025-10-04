// File: app/volunteer/_layout.tsx

import { Stack } from 'expo-router';
import React from 'react';

export default function VolunteerStackLayout() {
  return (
    <Stack>
      <Stack.Screen
        name="[id]"
        options={{
          headerTitle: 'Volunteer Profile',
          headerBackTitle: 'Back', // iOS back button text
        }}
      />
    </Stack>
  );
}