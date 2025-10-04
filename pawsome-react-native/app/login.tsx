// File: app/login.tsx

import React, { useState } from 'react';
import { ActivityIndicator, KeyboardAvoidingView, Platform, StyleSheet, Text, TextInput, TouchableOpacity, View } from 'react-native';
import { useAuth } from '../context/Auth'; // Import the useAuth hook


const API_BASE_URL = 'https://characterized-midlands-outlet-calcium.trycloudflare.com';

export default function LoginScreen() {
  const [formData, setFormData] = useState({ username: '', password: '' });
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const { signIn } = useAuth(); // Use the signIn function from context

  const handleChange = (name: string, value: string) => {
    setFormData(prevState => ({ ...prevState, [name]: value }));
  };

  const handleSubmit = async () => {
    setError('');
    setIsLoading(true);
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(formData),
      });
      if (response.ok) {
        const loginData = await response.json();
        await signIn(loginData.token); // Call signIn from the context
      } else {
        const errorData = await response.json();
        setError(errorData.message || 'Login failed.');
      }
    } catch (err) {
      setError('Could not connect to the server.');
    } finally {
      setIsLoading(false);
    }
  };
  return (
    // Use a standard View here
    <View style={styles.loginContainer}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={styles.loginBox}
      >
        {/* ... The rest of the JSX is identical ... */}
        <View style={styles.loginHeader}>
          <Text style={styles.headerTitle}>Welcome Back</Text>
          <Text style={styles.headerText}>Please enter your details to log in.</Text>
        </View>
        <View style={styles.loginForm}>
          <View style={styles.formGroup}>
            <Text style={styles.formLabel}>Username</Text>
            <TextInput
              style={styles.formInput}
              value={formData.username}
              onChangeText={text => handleChange('username', text)}
              autoCapitalize="none"
            />
          </View>
          <View style={styles.formGroup}>
            <Text style={styles.formLabel}>Password</Text>
            <TextInput
              style={styles.formInput}
              value={formData.password}
              onChangeText={text => handleChange('password', text)}
              secureTextEntry
            />
          </View>
          {error ? <Text style={styles.errorMessage}>{error}</Text> : null}
          <TouchableOpacity style={styles.loginButton} onPress={handleSubmit} disabled={isLoading}>
            {isLoading ? <ActivityIndicator color="#fff" /> : <Text style={styles.loginButtonText}>Log In</Text>}
          </TouchableOpacity>
        </View>
      </KeyboardAvoidingView>
    </View>
  );
}

// ... (styles are identical)
const styles = StyleSheet.create({
    loginContainer: { flex: 1, justifyContent: 'center', alignItems: 'center', backgroundColor: '#f4f7f6' },
    loginBox: { backgroundColor: '#fff', paddingVertical: 40, paddingHorizontal: 30, borderRadius: 12, shadowColor: '#000', shadowOffset: { width: 0, height: 10 }, shadowOpacity: 0.1, shadowRadius: 40, elevation: 5, width: '90%', maxWidth: 450 },
    loginHeader: { alignItems: 'center', marginBottom: 32 },
    headerTitle: { fontSize: 32, fontWeight: 'bold', color: '#2c3e50', marginBottom: 8 },
    headerText: { color: '#7f8c8d', fontSize: 16, },
    loginForm: { gap: 20, },
    formGroup: { width: '100%', },
    formLabel: { fontWeight: '600', color: '#34495e', marginBottom: 8, fontSize: 16, },
    formInput: { width: '100%', paddingVertical: 12, paddingHorizontal: 16, borderWidth: 1, borderColor: '#dcdcdc', borderRadius: 8, fontSize: 16, backgroundColor: '#fdfdfd', color: '#2c3e50', },
    errorMessage: { color: '#e74c3c', backgroundColor: '#fbeae5', borderWidth: 1, borderColor: '#e74c3c', borderRadius: 8, padding: 12, textAlign: 'center', fontSize: 14, },
    loginButton: { padding: 16, borderRadius: 8, backgroundColor: '#3498db', marginTop: 16, alignItems: 'center', },
    loginButtonText: { color: 'white', fontSize: 18, fontWeight: '600', },
  });