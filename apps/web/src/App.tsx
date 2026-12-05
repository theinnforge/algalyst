import { useEffect, useState } from 'react';
import { getHealth } from './api/health';

type Connection = 'checking' | 'connected' | 'unavailable';

const messages: Record<Connection, string> = {
  checking: 'Connecting to Algalyst…',
  connected: 'Connected to Algalyst.',
  unavailable: 'Unable to connect. Please try again.',
};

export function App() {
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

  function retry() {
    setConnection('checking');
    setAttempt((previous) => previous + 1);
  }

  return (
    <main>
      <a className="brand" href="/" aria-label="Algalyst home">
        algalyst<span aria-hidden="true">.</span>
      </a>
      <section aria-labelledby="welcome">
        <p className="eyebrow">A little more clarity, every day</p>
        <h1 id="welcome">Make room for better days.</h1>
        <p className="intro">
          Your properties, people, and everyday operations. Together in one
          place.
        </p>
        <output className={`connection ${connection}`} aria-live="polite">
          <span className="indicator" aria-hidden="true" />
          {messages[connection]}
        </output>
        {connection === 'unavailable' && (
          <button type="button" onClick={retry}>
            Try again
          </button>
        )}
      </section>
      <footer>Thoughtfully organized. Simply managed.</footer>
    </main>
  );
}
