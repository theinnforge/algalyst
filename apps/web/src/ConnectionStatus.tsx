import { useEffect, useState } from 'react';
import { getHealth } from './api/health';

type Connection = 'checking' | 'connected' | 'unavailable';
const messages: Record<Connection, string> = {
  checking: 'Connecting to Algalyst…',
  connected: 'Connected to Algalyst.',
  unavailable: 'Unable to connect. Please try again.',
};

export function ConnectionStatus() {
  const [connection, setConnection] = useState<Connection>('checking');
  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    void getHealth(controller.signal).then(
      () => {
        if (!controller.signal.aborted) setConnection('connected');
      },
      () => {
        if (!controller.signal.aborted) setConnection('unavailable');
      },
    );
    return () => controller.abort();
  }, [attempt]);
  return (
    <>
      <output className={`connection ${connection}`} aria-live="polite">
        <span className="indicator" aria-hidden="true" />
        {messages[connection]}
      </output>
      {connection === 'unavailable' && (
        <button
          type="button"
          onClick={() => {
            setConnection('checking');
            setAttempt((previous) => previous + 1);
          }}
        >
          Try again
        </button>
      )}
    </>
  );
}
