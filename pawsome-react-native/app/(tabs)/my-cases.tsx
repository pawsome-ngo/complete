// File: app/(tabs)/my-cases.tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Link } from 'expo-router';
import React, { useEffect, useState } from 'react';
import { ActivityIndicator, FlatList, StyleSheet, Text, TouchableOpacity, View } from 'react-native';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type Case = {
  id: number;
  informerName: string;
  description: string;
  status: string;
  animalType: string;
};

const AnimalIcon = ({ type }: { type: string }) => {
    // A simple icon mapping
    const iconName = type === 'DOG' ? 'paw' : type === 'CAT' ? 'paw' : 'question-circle';
    return <FontAwesome name={iconName} size={24} color="white" />;
};

export default function MyCasesScreen() {
  const [cases, setCases] = useState<Case[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  
  useEffect(() => {
    const fetchMyCases = async () => {
      const token = await AsyncStorage.getItem('jwtToken');
      if (!token) {
        setError("Token not found.");
        setLoading(false);
        return;
      }

      try {
        const response = await fetch(`${API_BASE_URL}/api/cases/my-cases`, {
          headers: { 'Authorization': `Bearer ${token}` },
        });
        if (!response.ok) throw new Error('Failed to fetch your assigned cases.');
        const data = await response.json();
        setCases(data);
      } catch (err: any) {
        setError(err.message || 'Could not connect to the server.');
      } finally {
        setLoading(false);
      }
    };

    fetchMyCases();
  }, []);

  if (loading) {
    return (
      <View style={styles.centered}>
        <ActivityIndicator size="large" color="#3498db" />
      </View>
    );
  }

  if (error) {
    return (
      <View style={styles.centered}>
        <Text style={styles.errorText}>{error}</Text>
      </View>
    );
  }

  const renderItem = ({ item }: { item: Case }) => (
    <Link href={`/incident/${item.id}`} asChild>
        <TouchableOpacity style={[styles.card, styles[item.status.toLowerCase() as keyof typeof styles]]}>
            <View style={styles.cardHeader}>
                <View style={styles.cardIcon}>
                    <AnimalIcon type={item.animalType} />
                </View>
                <View style={styles.headerText}>
                    <Text style={styles.cardTitle}>{item.animalType} - Incident #{item.id}</Text>
                    <View style={styles.statusTag}>
                        <Text style={styles.statusTagText}>{item.status.replace('_', ' ')}</Text>
                    </View>
                </View>
            </View>
            <View style={styles.cardBody}>
                <Text style={styles.infoText}>Informer: {item.informerName}</Text>
                <Text style={styles.infoText} numberOfLines={2}>{item.description}</Text>
            </View>
            <View style={styles.cardFooter}>
                <Text style={styles.footerText}>View Details</Text>
                <FontAwesome name="angle-right" size={24} color="white" />
            </View>
        </TouchableOpacity>
    </Link>
  );

  return (
    <View style={styles.container}>
      <Text style={styles.pageHeader}>My Active Cases</Text>
      {cases.length > 0 ? (
        <FlatList
          data={cases}
          renderItem={renderItem}
          keyExtractor={(item) => item.id.toString()}
          contentContainerStyle={styles.listContainer}
        />
      ) : (
        <View style={styles.emptyState}>
            <FontAwesome name="inbox" size={60} color="#b0c4de" />
            <Text style={styles.emptyStateTitle}>No Active Cases</Text>
            <Text style={styles.emptyStateText}>You're all caught up!</Text>
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
    container: {
        flex: 1,
        backgroundColor: '#f8f9fa',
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
    pageHeader: {
        fontSize: 32,
        fontWeight: 'bold',
        color: '#2c3e50',
        textAlign: 'center',
        marginBottom: 24,
    },
    listContainer: {
        paddingHorizontal: 20,
    },
    card: {
        borderRadius: 16,
        padding: 20,
        marginBottom: 20,
        shadowColor: "#000",
        shadowOffset: { width: 0, height: 5 },
        shadowOpacity: 0.15,
        shadowRadius: 10,
        elevation: 8,
    },
    // Status colors
    assigned: { backgroundColor: '#3498db' },
    in_progress: { backgroundColor: '#f39c12' },
    ongoing: { backgroundColor: '#9b59b6' },
    // Card sections
    cardHeader: {
        flexDirection: 'row',
        alignItems: 'center',
        marginBottom: 12,
    },
    cardIcon: {
        marginRight: 15,
    },
    headerText: {
        flex: 1,
    },
    cardTitle: {
        fontSize: 18,
        fontWeight: 'bold',
        color: 'white',
    },
    statusTag: {
        backgroundColor: 'rgba(255, 255, 255, 0.25)',
        borderRadius: 12,
        paddingVertical: 4,
        paddingHorizontal: 8,
        alignSelf: 'flex-start',
        marginTop: 4,
    },
    statusTagText: {
        color: 'white',
        fontSize: 12,
        fontWeight: '600',
        textTransform: 'uppercase',
    },
    cardBody: {
        marginBottom: 15,
    },
    infoText: {
        color: 'white',
        fontSize: 15,
        opacity: 0.9,
        marginBottom: 5,
    },
    cardFooter: {
        flexDirection: 'row',
        justifyContent: 'flex-end',
        alignItems: 'center',
        marginTop: 10,
    },
    footerText: {
        color: 'white',
        fontWeight: '600',
        marginRight: 8,
        opacity: 0.8,
    },
    emptyState: {
        flex: 1,
        justifyContent: 'center',
        alignItems: 'center',
        padding: 20,
    },
    emptyStateTitle: {
        fontSize: 22,
        fontWeight: 'bold',
        color: '#2c3e50',
        marginTop: 20,
    },
    emptyStateText: {
        fontSize: 16,
        color: '#7f8c8d',
        marginTop: 8,
    }
});