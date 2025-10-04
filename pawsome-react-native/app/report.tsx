// File: app/report.tsx

import { FontAwesome } from '@expo/vector-icons';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as ImagePicker from 'expo-image-picker';
import * as Location from 'expo-location';
import { Stack, useRouter } from 'expo-router';
import React, { useState } from 'react';
import {
    ActivityIndicator, Alert,
    ScrollView,
    StyleSheet,
    Text,
    TextInput, TouchableOpacity,
    View
} from 'react-native';

const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

export default function ReportIncidentScreen() {
    const router = useRouter();
    const [formData, setFormData] = useState({
        informerName: '',
        contactNumber: '',
        animalType: 'DOG', // Default value
        description: '',
        location: '',
    });
    const [mediaFiles, setMediaFiles] = useState<ImagePicker.ImagePickerAsset[]>([]);
    const [locationStatus, setLocationStatus] = useState('');
    const [isSubmitting, setIsSubmitting] = useState(false);
    let locationData: Location.LocationObject | null = null;


    const handleChange = (name: string, value: string) => {
        setFormData(prevState => ({ ...prevState, [name]: value }));
    };

    const handleGetLocation = async () => {
        setLocationStatus('Fetching location...');
        let { status } = await Location.requestForegroundPermissionsAsync();
        if (status !== 'granted') {
            setLocationStatus('Permission to access location was denied.');
            return;
        }

        try {
            const location = await Location.getCurrentPositionAsync({});
            locationData = location; // Store location data
            
            // Reverse geocode to get an address
            const addressResult = await Location.reverseGeocodeAsync(location.coords);
            if(addressResult.length > 0) {
                const { street, city, region, postalCode } = addressResult[0];
                const formattedAddress = [street, city, region, postalCode].filter(Boolean).join(', ');
                setFormData(prevState => ({...prevState, location: formattedAddress}));
                setLocationStatus('Location captured!');
            } else {
                 setLocationStatus(`Location captured: ${location.coords.latitude.toFixed(4)}, ${location.coords.longitude.toFixed(4)}`);
            }
        } catch(error) {
             setLocationStatus('Unable to retrieve your location.');
        }
    };

    const handlePickImage = async () => {
        let result = await ImagePicker.launchImageLibraryAsync({
            mediaTypes: ImagePicker.MediaTypeOptions.All,
            allowsMultipleSelection: true,
            quality: 0.7,
        });

        if (!result.canceled) {
            setMediaFiles(prev => [...prev, ...result.assets]);
        }
    };

    const handleSubmit = async () => {
        setIsSubmitting(true);
        const token = await AsyncStorage.getItem('jwtToken');

        const data = new FormData();

        const incidentDetails = {
            ...formData,
            latitude: locationData?.coords.latitude,
            longitude: locationData?.coords.longitude,
        };
        data.append('incident', new Blob([JSON.stringify(incidentDetails)], { type: 'application/json' }));

        mediaFiles.forEach(asset => {
            const uriParts = asset.uri.split('.');
            const fileType = uriParts[uriParts.length - 1];
            
            // A cast is needed here because the types are slightly different
            const file = {
              uri: asset.uri,
              name: asset.fileName || `upload.${fileType}`,
              type: `${asset.type}/${fileType}`,
            } as any;
            data.append('media', file);
        });

        try {
            const response = await fetch(`${API_BASE_URL}/api/incidents/report`, {
                method: 'POST',
                headers: { 'Authorization': `Bearer ${token}` },
                body: data,
            });

            if (response.ok) {
                Alert.alert("Success", "Incident reported successfully!", [{ text: "OK", onPress: () => router.back() }]);
            } else {
                const errorData = await response.json();
                throw new Error(errorData.message || 'Failed to report incident.');
            }
        } catch (error: any) {
            Alert.alert("Error", error.message || 'An error occurred.');
        } finally {
            setIsSubmitting(false);
        }
    };
    
    return (
        <ScrollView style={styles.container} contentContainerStyle={{ paddingBottom: 50}}>
            <Stack.Screen options={{ title: "Report an Incident", presentation: 'modal' }} />

            <View style={styles.formGroup}>
                <Text style={styles.formLabel}>Your Name</Text>
                <TextInput style={styles.formInput} value={formData.informerName} onChangeText={(val) => handleChange('informerName', val)} required />
            </View>
            <View style={styles.formGroup}>
                <Text style={styles.formLabel}>Contact Number</Text>
                <TextInput style={styles.formInput} value={formData.contactNumber} onChangeText={(val) => handleChange('contactNumber', val)} keyboardType="phone-pad" required />
            </View>
            <View style={styles.formGroup}>
                <Text style={styles.formLabel}>Location Description (e.g., street, landmark)</Text>
                <TextInput style={styles.formInput} value={formData.location} onChangeText={(val) => handleChange('location', val)} placeholder="Near City Park..." required />
            </View>
            <View style={styles.formGroup}>
                <Text style={styles.formLabel}>Description of Incident</Text>
                <TextInput style={styles.formTextarea} value={formData.description} onChangeText={(val) => handleChange('description', val)} multiline required placeholder="Animal's condition, injuries, etc." />
            </View>

            <TouchableOpacity style={styles.actionButton} onPress={handleGetLocation}>
                <FontAwesome name="map-marker" size={20} color="#3498db" />
                <Text style={styles.actionButtonText}>Use My Current Location</Text>
            </TouchableOpacity>
            {locationStatus ? <Text style={styles.locationStatus}>{locationStatus}</Text> : null}
            
            <TouchableOpacity style={styles.actionButton} onPress={handlePickImage}>
                <FontAwesome name="image" size={20} color="#9b59b6" />
                <Text style={styles.actionButtonText}>Upload Photos/Videos</Text>
            </TouchableOpacity>
            {mediaFiles.map((file, index) => (
                <Text key={index} style={styles.fileName}>{file.fileName || `file_${index+1}`}</Text>
            ))}

            <TouchableOpacity style={styles.submitButton} onPress={handleSubmit} disabled={isSubmitting}>
                {isSubmitting ? <ActivityIndicator color="white" /> : <Text style={styles.submitButtonText}>Submit Emergency Report</Text>}
            </TouchableOpacity>
        </ScrollView>
    );
}

const styles = StyleSheet.create({
    container: { flex: 1, padding: 20, backgroundColor: 'white' },
    formGroup: { marginBottom: 20 },
    formLabel: { fontSize: 16, fontWeight: '600', color: '#34495e', marginBottom: 8 },
    formInput: { borderWidth: 1, borderColor: '#dcdcdc', borderRadius: 8, padding: 12, fontSize: 16, backgroundColor: '#fdfdfd' },
    formTextarea: { borderWidth: 1, borderColor: '#dcdcdc', borderRadius: 8, padding: 12, fontSize: 16, minHeight: 100, textAlignVertical: 'top', backgroundColor: '#fdfdfd' },
    actionButton: { flexDirection: 'row', alignItems: 'center', backgroundColor: '#ecf0f1', padding: 15, borderRadius: 8, marginTop: 10 },
    actionButtonText: { fontSize: 16, color: '#34495e', marginLeft: 10, fontWeight: '500' },
    locationStatus: { marginTop: 10, color: '#27ae60', textAlign: 'center' },
    fileName: { padding: 5, color: '#7f8c8d' },
    submitButton: { backgroundColor: '#e74c3c', padding: 18, borderRadius: 8, alignItems: 'center', marginTop: 30 },
    submitButtonText: { color: 'white', fontSize: 18, fontWeight: 'bold' },
});