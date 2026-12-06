import { useEffect, useState } from 'react';
import Constants from 'expo-constants';
import {
  ActivityIndicator,
  Button,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { getHealth } from './src/api/health';

type Connection = 'checking' | 'connected' | 'failed';

export default function App() {
  const [requestState, setRequestState] = useState<Connection>('checking');
  const [attempt, setAttempt] = useState(0);
  const apiUrl: unknown = Constants.expoConfig?.extra?.apiUrl;
  const connection = typeof apiUrl === 'string' ? requestState : 'failed';

  useEffect(() => {
    const controller = new AbortController();
    if (typeof apiUrl !== 'string') {
      return () => controller.abort();
    }
    void getHealth(apiUrl, controller.signal).then(
      () => {
        if (!controller.signal.aborted) setRequestState('connected');
      },
      () => {
        if (!controller.signal.aborted) setRequestState('failed');
      },
    );
    return () => controller.abort();
  }, [apiUrl, attempt]);

  return (
    <View style={styles.page}>
      <View style={styles.card}>
        <Text accessibilityRole="header" style={styles.title}>
          Algalyst
        </Text>
        <Text accessibilityLiveRegion="polite" style={styles.message}>
          {connection === 'checking'
            ? 'Connecting to Algalyst…'
            : connection === 'connected'
              ? 'Connected to Algalyst.'
              : 'Unable to connect. Please try again.'}
        </Text>
        {connection === 'checking' && (
          <ActivityIndicator accessibilityLabel="Connecting" />
        )}
        {connection === 'failed' && (
          <Button
            title="Try again"
            onPress={() => {
              setRequestState('checking');
              setAttempt((value) => value + 1);
            }}
          />
        )}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  page: {
    flex: 1,
    justifyContent: 'center',
    padding: 24,
    backgroundColor: '#f4f7f5',
  },
  card: { padding: 24, borderRadius: 16, backgroundColor: '#ffffff', gap: 20 },
  title: { fontSize: 32, fontWeight: '700', color: '#153b2c' },
  message: { fontSize: 18, color: '#243b31' },
});
