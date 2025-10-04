// File: app/incident/_layout.tsx

import { Stack } from 'expo-router';
import React from 'react';

export default function IncidentStackLayout() {
  return (
    <Stack>
      <Stack.Screen
        name="[id]"
        options={{
          headerTitle: 'Incident Details',
          headerBackTitle: 'Back', // iOS back button text
        }}
      />
    </Stack>
  );
}