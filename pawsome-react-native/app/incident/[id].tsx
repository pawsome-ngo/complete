// File: app/incident/[id].tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { useLocalSearchParams } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { ActivityIndicator, Linking, ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type IncidentDetails = {
  id: number;
  informerName: string;
  contactNumber: string;
  location: string;
  description: string;
  status: string;
  animalType: string;
  reportedAt: string;
  latitude: number | null;
  longitude: number | null;
  mediaFiles: any[];
};

// A small helper component for detail items
const DetailItem = ({ icon, label, value, onCopy }: { icon: any, label: string, value: string, onCopy?: () => void }) => (
    <View style={styles.detailCard}>
        <FontAwesome name={icon} size={20} color="#3498db" style={styles.icon} />
        <View style={styles.cardContent}>
            <Text style={styles.cardLabel}>{label}</Text>
            <Text style={styles.cardValue}>{value}</Text>
        </View>
        {onCopy && (
            <TouchableOpacity onPress={onCopy}>
                <FontAwesome name="copy" size={20} color="#7f8c8d" />
            </TouchableOpacity>
        )}
    </View>
);

export default function IncidentDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [incident, setIncident] = useState<IncidentDetails | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    const fetchDetails = async () => {
      const token = await AsyncStorage.getItem('jwtToken');
      if (!token) return;
      try {
        const response = await fetch(`${API_BASE_URL}/api/incidents/${id}`, {
          headers: { 'Authorization': `Bearer ${token}` },
        });
        if (!response.ok) throw new Error("Failed to fetch incident details.");
        const data = await response.json();
        setIncident(data);
      } catch (err: any) {
        setError(err.message);
      } finally {
        setLoading(false);
      }
    };
    fetchDetails();
  }, [id]);

  if (loading) {
    return <View style={styles.centered}><ActivityIndicator size="large" /></View>;
  }
  if (error || !incident) {
    return <View style={styles.centered}><Text style={styles.errorText}>{error || "Incident not found."}</Text></View>;
  }

  return (
    <ScrollView style={styles.container}>
        <View style={styles.header}>
            <Text style={styles.headerTitle}>Incident #{incident.id}</Text>
            <View style={styles.tags}>
                <Text style={[styles.tag, styles.statusTag]}>{incident.status.replace('_', ' ')}</Text>
                <Text style={[styles.tag, styles.animalTag]}>{incident.animalType}</Text>
            </View>
        </View>

        <DetailItem icon="user" label="Informer" value={incident.informerName} />
        <DetailItem icon="phone" label="Contact" value={incident.contactNumber} onCopy={() => {/* Add copy logic later */}} />
        <DetailItem icon="clock-o" label="Reported At" value={new Date(incident.reportedAt).toLocaleString()} />
        <DetailItem icon="map-marker" label="Location" value={incident.location || 'Not provided'} />
        <DetailItem icon="info-circle" label="Description" value={incident.description} />

        <View style={styles.actionsContainer}>
            {incident.latitude && incident.longitude && (
                <TouchableOpacity style={[styles.actionButton, styles.mapButton]} onPress={() => Linking.openURL(`https://www.google.com/maps/search/?api=1&query=${incident.latitude},${incident.longitude}`)}>
                    <FontAwesome name="map" size={20} color="white" />
                    <Text style={styles.actionButtonText}>View on Map</Text>
                </TouchableOpacity>
            )}
             <TouchableOpacity style={[styles.actionButton, styles.assignButton]}>
                <FontAwesome name="users" size={20} color="white" />
                <Text style={styles.actionButtonText}>Assign Team</Text>
            </TouchableOpacity>
             <TouchableOpacity style={[styles.actionButton, styles.mediaButton]}>
                <FontAwesome name="image" size={20} color="white" />
                <Text style={styles.actionButtonText}>View Media ({incident.mediaFiles.length})</Text>
            </TouchableOpacity>
        </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
    container: { flex: 1, backgroundColor: '#f0f2f5' },
    centered: { flex: 1, justifyContent: 'center', alignItems: 'center' },
    errorText: { color: 'red' },
    header: { backgroundColor: 'white', padding: 20, alignItems: 'center', borderBottomWidth: 1, borderBottomColor: '#e8e8e8' },
    headerTitle: { fontSize: 28, fontWeight: 'bold', color: '#2c3e50' },
    tags: { flexDirection: 'row', marginTop: 10 },
    tag: { fontSize: 12, fontWeight: 'bold', paddingVertical: 4, paddingHorizontal: 10, borderRadius: 15, overflow: 'hidden' },
    statusTag: { backgroundColor: '#3498db', color: 'white', marginRight: 10 },
    animalTag: { backgroundColor: '#9b59b6', color: 'white' },
    detailCard: { flexDirection: 'row', alignItems: 'center', backgroundColor: 'white', padding: 15, marginHorizontal: 15, marginTop: 15, borderRadius: 12 },
    icon: { marginRight: 15 },
    cardContent: { flex: 1 },
    cardLabel: { fontSize: 14, color: '#7f8c8d' },
    cardValue: { fontSize: 16, color: '#2c3e50', fontWeight: '500', marginTop: 2 },
    actionsContainer: { padding: 15, marginTop: 10 },
    actionButton: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', paddingVertical: 15, borderRadius: 12, marginBottom: 10 },
    actionButtonText: { color: 'white', fontSize: 16, fontWeight: 'bold', marginLeft: 10 },
    mapButton: { backgroundColor: '#2ecc71' },
    assignButton: { backgroundColor: '#3498db' },
    mediaButton: { backgroundColor: '#8e44ad' },
});