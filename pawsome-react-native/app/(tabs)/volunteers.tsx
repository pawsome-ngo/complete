// File: app/(tabs)/volunteers.tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { useRouter } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { ActivityIndicator, FlatList, StyleSheet, Text, TouchableOpacity, View } from 'react-native';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type Volunteer = {
  id: number;
  fullName: string;
  position: string;
  availabilityStatus: 'Available' | 'Unavailable';
};

export default function VolunteersScreen() {
  const [volunteers, setVolunteers] = useState<Volunteer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const router = useRouter();

  useEffect(() => {
    const fetchVolunteers = async () => {
      const token = await AsyncStorage.getItem('jwtToken');
      if (!token) {
        setError("Authentication failed.");
        setLoading(false);
        return;
      }

      try {
        const response = await fetch(`${API_BASE_URL}/api/volunteers`, {
          headers: { 'Authorization': `Bearer ${token}` },
        });
        if (!response.ok) throw new Error('Failed to fetch volunteers.');
        const data = await response.json();
        setVolunteers(data);
      } catch (err: any) {
        setError(err.message || 'Could not connect to the server.');
      } finally {
        setLoading(false);
      }
    };

    fetchVolunteers();
  }, []);

  const handleVolunteerPress = (volunteerId: number) => {
    router.push(`/volunteer/${volunteerId}`);
  };

  if (loading) {
    return <View style={styles.centered}><ActivityIndicator size="large" color="#3498db" /></View>;
  }

  if (error) {
    return <View style={styles.centered}><Text style={styles.errorText}>{error}</Text></View>;
  }

  const renderItem = ({ item }: { item: Volunteer }) => (
    <TouchableOpacity style={styles.userCard} onPress={() => handleVolunteerPress(item.id)}>
      <View style={styles.statusIndicatorWrapper}>
        <View style={[
          styles.statusIndicator,
          item.availabilityStatus === 'Available' ? styles.available : styles.unavailable
        ]} />
      </View>
      <View style={styles.userInfo}>
        <Text style={styles.userName}>{item.fullName}</Text>
        <Text style={styles.userPosition}>{(item.position || 'MEMBER').replace('_', ' ')}</Text>
      </View>
      <FontAwesome name="chevron-right" size={16} color="#c8c7cc" />
    </TouchableOpacity>
  );

  return (
    <View style={styles.container}>
      <Text style={styles.header}>Our Volunteers</Text>
      <FlatList
        data={volunteers}
        renderItem={renderItem}
        keyExtractor={(item) => item.id.toString()}
        contentContainerStyle={styles.listContainer}
        ListEmptyComponent={() => (
          <View style={styles.centered}>
            <Text>No volunteers found.</Text>
          </View>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#fff',
    paddingTop: 60,
  },
  centered: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  errorText: {
    color: '#e74c3c',
    fontSize: 16,
  },
  header: {
    fontSize: 34,
    fontWeight: 'bold',
    color: '#1c1c1e',
    paddingHorizontal: 20,
    marginBottom: 20,
  },
  listContainer: {
    paddingHorizontal: 20,
  },
  userCard: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 20,
    borderBottomWidth: 1,
    borderBottomColor: '#e8e8e8',
  },
  statusIndicatorWrapper: {
    marginRight: 15,
    justifyContent: 'center',
    alignItems: 'center'
  },
  statusIndicator: {
    width: 12,
    height: 12,
    borderRadius: 6,
  },
  available: {
    backgroundColor: '#2ecc71',
  },
  unavailable: {
    backgroundColor: '#f39c12',
  },
  userInfo: {
    flex: 1,
  },
  userName: {
    fontSize: 17,
    fontWeight: '600',
    color: '#1c1c1e',
    marginBottom: 2,
  },
  userPosition: {
    fontSize: 15,
    color: '#8e8e93',
    textTransform: 'capitalize',
  },
});