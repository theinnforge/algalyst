import { useCallback, useEffect, useState } from 'react';
import type { Profile } from '@algalyst/shared';
import { authApi, AuthError, authMessage } from './api/auth';
import { AccountSecurity } from './AccountSecurity';
import { PhoneVerification } from './PhoneVerification';
import { ConnectionStatus } from './ConnectionStatus';

export function App() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const signedOut = useCallback(() => setProfile(null), []);
  useEffect(() => {
    const controller = new AbortController();
    void authApi.current(controller.signal).then(
      (value) => {
        if (!controller.signal.aborted) {
          setProfile(value);
          setLoading(false);
        }
      },
      (failure: unknown) => {
        if (!controller.signal.aborted) {
          setError(authMessage(failure));
          setLoading(false);
        }
      },
    );
    return () => controller.abort();
  }, [attempt]);

  async function logout() {
    setBusy(true);
    setError('');
    try {
      await authApi.logout();
      setProfile(null);
    } catch (failure) {
      if (failure instanceof AuthError && failure.status === 401)
        setProfile(null);
      else setError(authMessage(failure));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-shell">
      <header className="app-header">
        <a className="brand" href="/" aria-label="Algalyst home">
          algalyst<span aria-hidden="true">.</span>
        </a>
        {profile && (
          <button
            type="button"
            className="secondary"
            disabled={busy}
            onClick={() => {
              void logout();
            }}
          >
            Sign out
          </button>
        )}
      </header>
      {loading ? (
        <section>
          <output>Checking your session…</output>
        </section>
      ) : error && !profile ? (
        <section>
          <p className="form-error" role="alert">
            {error}
          </p>
          <button
            type="button"
            onClick={() => {
              setError('');
              setLoading(true);
              setAttempt((value) => value + 1);
            }}
          >
            Try again
          </button>
        </section>
      ) : profile ? (
        <>
          <section className="account-intro">
            <p className="eyebrow">Your account</p>
            <h1>You’re signed in.</h1>
            <p className="intro">
              Manage your phone number and keep your account secure.
            </p>
            {error && (
              <p className="form-error" role="alert">
                {error}
              </p>
            )}
          </section>
          <AccountSecurity
            profile={profile}
            onProfile={setProfile}
            onSignedOut={signedOut}
          />
        </>
      ) : (
        <section className="sign-in" aria-labelledby="login-heading">
          <p className="eyebrow">A little more clarity, every day</p>
          <h1 id="login-heading">Welcome to Algalyst.</h1>
          <p className="intro">
            Sign in with a verification code sent to your phone. No password to
            remember.
          </p>
          <PhoneVerification onVerified={setProfile} />
        </section>
      )}
      <footer>
        <ConnectionStatus />
        <p>Thoughtfully organized. Simply managed.</p>
      </footer>
    </main>
  );
}
