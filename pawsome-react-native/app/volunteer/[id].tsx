// File: app/volunteer/[id].tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { useLocalSearchParams } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, StyleSheet, Text, View } from 'react-native';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type VolunteerDetails = {
  id: number;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  experienceLevel: string;
  position: string;
  roles: string[];
  joinedSince: string; // This will be a date string
  hasMedicineBox: boolean;
};

export default function VolunteerProfileScreen() {
  const { id } = useLocalSearchParams(); // Gets the [id] from the URL
  const [details, setDetails] = useState<VolunteerDetails | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;

    const fetchDetails = async () => {
      const token = await AsyncStorage.getItem('jwtToken');
      if (!token) {
        setError("Authentication failed.");
        setLoading(false);
        return;
      }

      try {
        const response = await fetch(`${API_BASE_URL}/api/volunteers/${id}`, {
          headers: { 'Authorization': `Bearer ${token}` },
        });
        if (!response.ok) throw new Error("Failed to fetch volunteer details.");
        const data = await response.json();
        setDetails(data);
      } catch (err: any) {
        setError(err.message);
      } finally {
        setLoading(false);
      }
    };

    fetchDetails();
  }, [id]);

  if (loading) {
    return <View style={styles.centered}><ActivityIndicator size="large" color="#3498db" /></View>;
  }

  if (error || !details) {
    return <View style={styles.centered}><Text style={styles.errorText}>{error || "Could not load profile."}</Text></View>;
  }

  const fullName = `${details.firstName} ${details.lastName}`;
  const avatarLetter = fullName.charAt(0).toUpperCase();

  return (
    <ScrollView style={styles.container}>
      <View style={styles.profileHeader}>
        <View style={styles.avatar}>
          <Text style={styles.avatarText}>{avatarLetter}</Text>
        </View>
        <Text style={styles.name}>{fullName}</Text>
        <Text style={styles.position}>{(details.position || 'MEMBER').replace(/_/g, ' ')}</Text>
      </View>

      <View style={styles.card}>
        <Text style={styles.cardTitle}>Details</Text>
        <View style={styles.detailRow}>
            <FontAwesome name="phone" size={20} color="#3498db" style={styles.icon} />
            <Text style={styles.detailText}>{details.phoneNumber || 'N/A'}</Text>
        </View>
        <View style={styles.detailRow}>
            <FontAwesome name="star" size={20} color="#f1c40f" style={styles.icon} />
            <Text style={styles.detailText}>{(details.experienceLevel || 'N/A').replace('_', ' ')}</Text>
        </View>
         <View style={styles.detailRow}>
            <FontAwesome name="calendar" size={20} color="#2ecc71" style={styles.icon} />
            <Text style={styles.detailText}>Joined on {new Date(details.joinedSince).toLocaleDateString()}</Text>
        </View>
      </View>

       <View style={styles.card}>
            <Text style={styles.cardTitle}>Roles</Text>
            <View style={styles.rolesContainer}>
                {details.roles.map(role => (
                    <View key={role} style={styles.roleTag}>
                        <Text style={styles.roleText}>{role.replace('ROLE_', '').replace('_', ' ')}</Text>
                    </View>
                ))}
            </View>
       </View>

    </ScrollView>
  );
}

const styles = StyleSheet.create({
    container: { flex: 1, backgroundColor: '#f0f2f5' },
    centered: { flex: 1, justifyContent: 'center', alignItems: 'center', backgroundColor: '#f0f2f5' },
    errorText: { color: '#e74c3c' },
    profileHeader: { alignItems: 'center', paddingVertical: 30, backgroundColor: 'white', borderBottomWidth: 1, borderBottomColor: '#e8e8e8'},
    avatar: { width: 100, height: 100, borderRadius: 50, backgroundColor: '#3498db', justifyContent: 'center', alignItems: 'center', marginBottom: 15 },
    avatarText: { color: 'white', fontSize: 40, fontWeight: 'bold' },
    name: { fontSize: 26, fontWeight: 'bold', color: '#2c3e50' },
    position: { fontSize: 16, color: '#7f8c8d', marginTop: 4, textTransform: 'capitalize' },
    card: { backgroundColor: 'white', borderRadius: 12, padding: 20, marginHorizontal: 15, marginTop: 20 },
    cardTitle: { fontSize: 18, fontWeight: 'bold', color: '#34495e', marginBottom: 15 },
    detailRow: { flexDirection: 'row', alignItems: 'center', marginBottom: 15 },
    icon: { width: 30, textAlign: 'center' },
    detailText: { fontSize: 16, color: '#2c3e50', marginLeft: 10 },
    rolesContainer: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
    roleTag: { backgroundColor: '#eaf4ff', borderRadius: 20, paddingVertical: 5, paddingHorizontal: 12 },
    roleText: { color: '#3498db', fontWeight: '600' },
});