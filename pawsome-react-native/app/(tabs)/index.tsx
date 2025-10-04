// File: app/(tabs)/index.tsx

import { FontAwesome } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { Link, useFocusEffect } from 'expo-router';
import React, { useCallback, useRef, useState } from 'react';
import { ActivityIndicator, FlatList, Pressable, ScrollView, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { useAuth } from '../../context/Auth';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

type Incident = {
  id: number;
  informerName: string;
  location: string;
  status: string;
  animalType: string;
  caseCount: number;
  reportedAt: string;
};

const statusGradients: { [key: string]: string[] } = {
  REPORTED: ['#e74c3c', '#c0392b'],
  ASSIGNED: ['#3498db', '#2980b9'],
  IN_PROGRESS: ['#f39c12', '#e67e22'],
  ONGOING: ['#9b59b6', '#8e44ad'],
  RESOLVED: ['#2ecc71', '#27ae60'],
  CLOSED: ['#95a5a6', '#7f8c8d'],
};

const AnimalIcon = ({ type }: { type: string }) => {
    let iconName: React.ComponentProps<typeof FontAwesome>['name'] = 'paw';
    if (type === 'DOG') iconName = 'paw';
    if (type === 'CAT') iconName = 'paw';
    if (type === 'BIRD') iconName = 'twitter';
    return <FontAwesome name={iconName} size={28} color="white" style={{ opacity: 0.9}} />;
};

const truncateLocation = (location: string | null) => {
    if (!location) return 'Location not available';
    const words = location.split(' ');
    if (words.length > 4) {
        return words.slice(0, 4).join(' ') + '...';
    }
    return location;
};

const statusOptions = ['LIVE', 'ALL', 'REPORTED', 'ASSIGNED', 'IN_PROGRESS', 'ONGOING', 'RESOLVED', 'CLOSED'];

export default function LiveScreen() {
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState('LIVE');
  const { token } = useAuth();
  const isScrolling = useRef(false);

  useFocusEffect(
    useCallback(() => {
      const fetchIncidents = async () => {
        if (!token) return;
        setLoading(true);

        const endpoint = statusFilter === 'LIVE'
            ? `${API_BASE_URL}/api/incidents/live`
            : `${API_BASE_URL}/api/incidents/summary`;

        try {
          const response = await fetch(endpoint, {
            headers: { 'Authorization': `Bearer ${token}` },
          });
          if (response.ok) {
            let data = await response.json();

            if (statusFilter === 'LIVE') {
                data.sort((a: Incident, b: Incident) => {
                    if (a.status === 'REPORTED' && b.status !== 'REPORTED') return -1;
                    if (a.status !== 'REPORTED' && b.status === 'REPORTED') return 1;
                    return new Date(b.reportedAt).getTime() - new Date(a.reportedAt).getTime();
                });
                setIncidents(data);
            } else if (statusFilter !== 'ALL') {
                setIncidents(data.filter((inc: Incident) => inc.status === statusFilter));
            } else {
                setIncidents(data);
            }
            setError(null);
          } else {
            setError('Failed to fetch incidents.');
          }
        } catch (err) {
          setError('Could not connect to the server.');
        } finally {
          setLoading(false);
        }
      };
      fetchIncidents();
    }, [token, statusFilter])
  );

  const renderItem = ({ item }: { item: Incident }) => (
    <Link href={`/incident/${item.id}`} asChild>
      <Pressable onPress={() => { if (isScrolling.current) return; }}>
        <LinearGradient
          colors={statusGradients[item.status] || ['#95a5a6', '#7f8c8d']}
          style={styles.card}
        >
          {item.caseCount > 0 && (
              <View style={styles.caseCount}>
                  <Text style={styles.caseCountText}>{item.caseCount}</Text>
              </View>
          )}
          <View style={styles.cardIcon}>
              <AnimalIcon type={item.animalType} />
          </View>
          <View style={styles.cardContent}>
              <View style={styles.cardHeader}>
                  <Text style={styles.cardTitle}>Incident #{item.id}</Text>
                  <View style={styles.statusTag}>
                      <Text style={styles.statusTagText}>{item.status.replace('_', ' ')}</Text>
                  </View>
              </View>
              <Text style={styles.cardText}>Informer: {item.informerName}</Text>
              <Text style={styles.locationText}>{truncateLocation(item.location)}</Text>
          </View>
        </LinearGradient>
      </Pressable>
    </Link>
  );

  return (
    <View style={styles.container}>
        <View style={styles.header}>
            <Text style={styles.pageTitle}>Incidents</Text>
        </View>

        <View>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.filterContainer}>
                {statusOptions.map(status => (
                    <TouchableOpacity 
                        key={status} 
                        style={[styles.filterButton, statusFilter === status && styles.filterActiveButton]}
                        onPress={() => setStatusFilter(status)}
                    >
                        <Text style={[styles.filterText, statusFilter === status && styles.filterActiveText]}>
                            {status.replace('_', ' ')}
                        </Text>
                    </TouchableOpacity>
                ))}
            </ScrollView>
        </View>

      {loading ? (
        <View style={styles.centered}><ActivityIndicator size="large" color="#3498db" /></View>
      ) : error ? (
        <View style={styles.centered}><Text style={styles.errorText}>{error}</Text></View>
      ) : (
        <FlatList
          data={incidents}
          renderItem={renderItem}
          keyExtractor={(item) => item.id.toString()}
          contentContainerStyle={styles.listContainer}
          onScrollBeginDrag={() => { isScrolling.current = true; }}
          onScrollEndDrag={() => { isScrolling.current = false; }}
          ListEmptyComponent={() => (
            <View style={styles.emptyState}>
              <FontAwesome name="check-circle" size={60} color="#bdc3c7" />
              <Text style={styles.emptyStateText}>No incidents found for this filter.</Text>
            </View>
          )}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
    container: {
        flex: 1,
        backgroundColor: '#f0f2f5',
    },
    header: {
        backgroundColor: 'white',
        paddingTop: 60,
        paddingBottom: 20,
        paddingHorizontal: 20,
    },
    pageTitle: {
        fontSize: 34,
        fontWeight: 'bold',
        color: '#1c1c1e',
        textAlign: 'center',
    },
    centered: {
        flex: 1,
        justifyContent: 'center',
        alignItems: 'center',
    },
    errorText: {
        color: 'red',
        fontSize: 16,
    },
    filterContainer: {
        paddingVertical: 15,
        paddingHorizontal: 15,
    },
    filterButton: {
        paddingVertical: 8,
        paddingHorizontal: 16,
        backgroundColor: 'white',
        borderRadius: 20,
        marginRight: 10,
        borderWidth: 1,
        borderColor: '#e0e0e0',
    },
    filterActiveButton: {
        backgroundColor: '#3498db',
        borderColor: '#3498db',
    },
    filterText: {
        color: '#34495e',
        fontWeight: '600',
    },
    filterActiveText: {
        color: 'white',
    },
    listContainer: {
        paddingHorizontal: 15,
        paddingTop: 5,
        paddingBottom: 20,
    },
    emptyState: {
        alignItems: 'center',
        marginTop: '30%',
    },
    emptyStateText: {
        marginTop: 15,
        fontSize: 16,
        color: '#7f8c8d',
    },
    card: {
        borderRadius: 16,
        padding: 20,
        marginBottom: 15,
        shadowColor: "#000",
        shadowOffset: { width: 0, height: 8 },
        shadowOpacity: 0.3,
        shadowRadius: 15,
        elevation: 10,
    },
    caseCount: {
        position: 'absolute',
        top: 10,
        right: 10,
        backgroundColor: 'rgba(0, 0, 0, 0.25)',
        borderRadius: 12,
        width: 24,
        height: 24,
        justifyContent: 'center',
        alignItems: 'center',
        zIndex: 2,
    },
    caseCountText: {
        color: 'white',
        fontWeight: 'bold',
        fontSize: 12,
    },
    cardIcon: {
        position: 'absolute',
        bottom: 15,
        right: 15,
    },
    cardContent: {},
    cardHeader: {
        flexDirection: 'row',
        justifyContent: 'space-between',
        alignItems: 'flex-start',
        marginBottom: 10,
    },
    cardTitle: {
        fontSize: 20,
        fontWeight: '700',
        color: 'white',
        textShadowColor: 'rgba(0, 0, 0, 0.2)',
        textShadowOffset: {width: 1, height: 1},
        textShadowRadius: 3,
    },
    statusTag: {
        backgroundColor: 'rgba(255, 255, 255, 0.2)',
        borderRadius: 20,
        paddingVertical: 4,
        paddingHorizontal: 10,
    },
    statusTagText: {
        color: 'white',
        fontSize: 11,
        fontWeight: '700',
        textTransform: 'uppercase',
    },
    cardText: {
        fontSize: 16,
        color: 'rgba(255, 255, 255, 0.9)',
        marginBottom: 5,
    },
    locationText: {
        fontSize: 14,
        color: 'rgba(255, 255, 255, 0.8)',
        fontStyle: 'italic',
        marginTop: 5,
    },
});