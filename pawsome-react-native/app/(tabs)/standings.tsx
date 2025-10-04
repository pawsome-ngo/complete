// File: app/(tabs)/standings.tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import React, { useEffect, useState } from 'react';
import { ActivityIndicator, FlatList, StyleSheet, Text, View } from 'react-native';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type LeaderboardUser = {
  rank: number;
  firstName: string;
  points: number;
  hearts: number;
  distanceTraveled: number;
  casesCompleted: number;
};

const PodiumItem = ({ user, rank }: { user: LeaderboardUser, rank: 'gold' | 'silver' | 'bronze' }) => {
  const styles = podiumStyles[rank];
  return (
    <View style={styles.podiumItem}>
      {/* The only change is here: we use 'trophy' for all ranks */}
      <FontAwesome name="trophy" size={rank === 'gold' ? 30 : 24} color={styles.icon.color} />
      <Text style={styles.name}>{user.firstName}</Text>
      <Text style={styles.points}>{user.points} PTS</Text>
    </View>
  );
};

export default function StandingsScreen() {
  const [leaderboard, setLeaderboard] = useState<LeaderboardUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchLeaderboard = async () => {
      const token = await AsyncStorage.getItem('jwtToken');
      if (!token) return;

      try {
        const response = await fetch(`${API_BASE_URL}/api/standings/leaderboard`, {
          headers: { 'Authorization': `Bearer ${token}` },
        });
        if (!response.ok) throw new Error('Failed to fetch leaderboard.');
        const data = await response.json();
        setLeaderboard(data);
      } catch (err: any) {
        setError(err.message);
      } finally {
        setLoading(false);
      }
    };
    fetchLeaderboard();
  }, []);

  const renderItem = ({ item }: { item: LeaderboardUser }) => {
    if (item.rank > 3) {
      return (
        <View style={styles.userRow}>
          <Text style={styles.rank}>{item.rank}</Text>
          <Text style={styles.userName}>{item.firstName}</Text>
          <View style={styles.userStats}>
              <FontAwesome name="heart" color="#e74c3c" />
              <Text style={styles.statText}>{item.hearts}</Text>
          </View>
          <View style={styles.userStats}>
              <FontAwesome name="road" color="#9b59b6" />
              <Text style={styles.statText}>{item.distanceTraveled.toFixed(1)} km</Text>
          </View>
          <Text style={styles.points}>{item.points} PTS</Text>
        </View>
      );
    }
    return null; // Top 3 are rendered in the header
  };

  if (loading) {
    return <View style={styles.centered}><ActivityIndicator size="large" color="#3498db" /></View>;
  }
  
  const topThree = leaderboard.slice(0, 3);
  const others = leaderboard.slice(3);

  return (
    <View style={styles.container}>
      <Text style={styles.header}>Volunteer Standings</Text>
      
      {/* Podium for Top 3 */}
      <View style={styles.podiumContainer}>
        {topThree.find(u => u.rank === 2) && <PodiumItem user={topThree.find(u => u.rank === 2)!} rank="silver" />}
        {topThree.find(u => u.rank === 1) && <PodiumItem user={topThree.find(u => u.rank === 1)!} rank="gold" />}
        {topThree.find(u => u.rank === 3) && <PodiumItem user={topThree.find(u => u.rank === 3)!} rank="bronze" />}
      </View>

      <FlatList
        data={others}
        renderItem={renderItem}
        keyExtractor={(item) => item.rank.toString()}
      />
    </View>
  );
}

const styles = StyleSheet.create({
    container: { flex: 1, backgroundColor: '#f0f2f5', paddingTop: 60 },
    centered: { flex: 1, justifyContent: 'center', alignItems: 'center' },
    header: { fontSize: 32, fontWeight: 'bold', textAlign: 'center', color: '#2c3e50', marginBottom: 20 },
    podiumContainer: { flexDirection: 'row', justifyContent: 'center', alignItems: 'flex-end', marginBottom: 30, paddingHorizontal: 10 },
    userRow: { flexDirection: 'row', alignItems: 'center', backgroundColor: 'white', padding: 15, marginHorizontal: 15, marginBottom: 10, borderRadius: 10, elevation: 2 },
    rank: { fontSize: 16, fontWeight: 'bold', color: '#7f8c8d', width: 30 },
    userName: { flex: 1, fontSize: 16, fontWeight: '600', color: '#34495e' },
    userStats: { flexDirection: 'row', alignItems: 'center', marginRight: 15, },
    statText: { marginLeft: 5, fontSize: 14, color: '#7f8c8d' },
    points: { fontSize: 16, fontWeight: 'bold', color: '#3498db' },
});

const podiumStyles = {
    gold: StyleSheet.create({
        podiumItem: { alignItems: 'center', paddingHorizontal: 10, transform: [{ translateY: 0 }] },
        name: { fontSize: 18, fontWeight: 'bold', color: '#d4af37', marginVertical: 4 },
        points: { fontSize: 16, color: '#d4af37' },
        icon: { color: '#d4af37' },
    }),
    silver: StyleSheet.create({
        podiumItem: { alignItems: 'center', paddingHorizontal: 10, transform: [{ translateY: 20 }] },
        name: { fontSize: 16, fontWeight: 'bold', color: '#c0c0c0', marginVertical: 4 },
        points: { fontSize: 14, color: '#c0c0c0' },
        icon: { color: '#c0c0c0' },
    }),
    bronze: StyleSheet.create({
        podiumItem: { alignItems: 'center', paddingHorizontal: 10, transform: [{ translateY: 25 }] },
        name: { fontSize: 16, fontWeight: 'bold', color: '#cd7f32', marginVertical: 4 },
        points: { fontSize: 14, color: '#cd7f32' },
        icon: { color: '#cd7f32' },
    }),
};