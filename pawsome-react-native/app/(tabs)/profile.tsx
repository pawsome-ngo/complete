// File: app/(tabs)/profile.tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { useRouter } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { useAuth } from '../../context/Auth';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type Profile = {
  firstName: string;
  lastName: string;
  username: string;
  casesCompleted: number;
  hearts: number;
  distanceTraveled: number;
};

// A reusable button component for our menu
const MenuButton = ({ title, icon, onPress }: { title: string, icon: React.ComponentProps<typeof FontAwesome>['name'], onPress: () => void }) => (
    <TouchableOpacity style={styles.menuButton} onPress={onPress}>
        <View style={styles.menuIconContainer}>
            <FontAwesome name={icon} size={20} color="#3498db" />
        </View>
        <Text style={styles.menuButtonText}>{title}</Text>
        <FontAwesome name="chevron-right" size={16} color="#c8c7cc" />
    </TouchableOpacity>
);

export default function ProfileScreen() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const router = useRouter();
  const { signOut } = useAuth();

  useEffect(() => {
    const fetchProfile = async () => {
      const token = await AsyncStorage.getItem('jwtToken');
      if (!token) return;
      try {
        const response = await fetch(`${API_BASE_URL}/api/profile`, {
          headers: { 'Authorization': `Bearer ${token}` },
        });
        if (!response.ok) throw new Error('Failed to fetch profile.');
        const data = await response.json();
        setProfile(data);
      } catch (err: any) {
        setError(err.message);
      } finally {
        setLoading(false);
      }
    };
    fetchProfile();
  }, []);

  if (loading) {
    return <View style={styles.centered}><ActivityIndicator size="large" color="#3498db" /></View>;
  }

  if (error || !profile) {
    return <View style={styles.centered}><Text style={styles.errorText}>{error || "Could not load profile."}</Text></View>;
  }

  return (
    <ScrollView style={styles.container}>
      <View style={styles.profileHeader}>
        <View style={styles.avatar}>
          <Text style={styles.avatarText}>{profile.firstName.charAt(0)}</Text>
        </View>
        <Text style={styles.name}>{profile.firstName} {profile.lastName}</Text>
        <Text style={styles.username}>@{profile.username}</Text>
      </View>

      {/* Stats Card */}
      <View style={styles.card}>
        <Text style={styles.cardTitle}>My Stats</Text>
        <View style={styles.statsGrid}>
          <View style={styles.statItem}>
            <Text style={styles.statValue}>{profile.casesCompleted}</Text>
            <Text style={styles.statLabel}>Cases</Text>
          </View>
          <View style={styles.statItem}>
            <Text style={styles.statValue}>{profile.hearts}</Text>
            <Text style={styles.statLabel}>Hearts</Text>
          </View>
          <View style={styles.statItem}>
            <Text style={styles.statValue}>{profile.distanceTraveled.toFixed(1)} km</Text>
            <Text style={styles.statLabel}>Traveled</Text>
          </View>
        </View>
      </View>

      {/* Menu Card */}
      <View style={styles.card}>
        <MenuButton title="Standings" icon="star" onPress={() => router.push('/standings')} />
        <MenuButton title="Volunteers" icon="users" onPress={() => router.push('/volunteers')} />
        <MenuButton title="Change Password" icon="lock" onPress={() => { /* We can implement this later */ }} />
      </View>
      
      {/* Logout Card */}
      <View style={styles.card}>
        <MenuButton title="Logout" icon="sign-out" onPress={signOut} />
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
    container: {
        flex: 1,
        backgroundColor: '#f0f2f5',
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
    profileHeader: {
        alignItems: 'center',
        paddingVertical: 30,
        backgroundColor: 'white',
    },
    avatar: {
        width: 100,
        height: 100,
        borderRadius: 50,
        backgroundColor: '#3498db',
        justifyContent: 'center',
        alignItems: 'center',
        marginBottom: 15,
    },
    avatarText: {
        color: 'white',
        fontSize: 40,
        fontWeight: 'bold',
    },
    name: {
        fontSize: 26,
        fontWeight: 'bold',
        color: '#2c3e50',
    },
    username: {
        fontSize: 16,
        color: '#7f8c8d',
        marginTop: 4,
    },
    card: {
        backgroundColor: 'white',
        borderRadius: 12,
        marginHorizontal: 15,
        marginTop: 20,
    },
    cardTitle: {
        fontSize: 18,
        fontWeight: 'bold',
        color: '#34495e',
        marginBottom: 10,
        paddingHorizontal: 20,
        paddingTop: 20,
    },
    statsGrid: {
        flexDirection: 'row',
        justifyContent: 'space-around',
        paddingBottom: 20,
    },
    statItem: {
        alignItems: 'center',
    },
    statValue: {
        fontSize: 22,
        fontWeight: 'bold',
        color: '#3498db',
    },
    statLabel: {
        fontSize: 14,
        color: '#7f8c8d',
        marginTop: 5,
    },
    menuButton: {
        flexDirection: 'row',
        alignItems: 'center',
        paddingVertical: 15,
        paddingHorizontal: 20,
        borderBottomWidth: 1,
        borderBottomColor: '#f0f2f5',
    },
    menuIconContainer: {
        width: 30,
        alignItems: 'center',
    },
    menuButtonText: {
        flex: 1,
        fontSize: 16,
        color: '#34495e',
        marginLeft: 15,
        fontWeight: '600',
    },
});