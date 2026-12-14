import { useEffect, useState } from 'react';
import type { Profile, SessionPage } from '@algalyst/shared';
import { authApi, AuthError, authMessage } from './api/auth';
import { PhoneVerification } from './PhoneVerification';

interface Props {
  profile: Profile;
  onProfile: (profile: Profile) => void;
  onSignedOut: () => void;
}
const date = (value: number) =>
  new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(value);

export function AccountSecurity({ profile, onProfile, onSignedOut }: Props) {
  const [sessions, setSessions] = useState<SessionPage | null>(null);
  const [page, setPage] = useState(0);
  const [attempt, setAttempt] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [changing, setChanging] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    void authApi.sessions(page, controller.signal).then(
      (value) => {
        if (!controller.signal.aborted) setSessions(value);
      },
      (failure: unknown) => {
        if (!controller.signal.aborted) {
          if (failure instanceof AuthError && failure.status === 401)
            onSignedOut();
          else setError(authMessage(failure));
        }
      },
    );
    return () => controller.abort();
  }, [page, attempt, profile.version, onSignedOut]);

  async function revoke(id: string, current: boolean) {
    setBusy(true);
    setError('');
    try {
      await authApi.revoke(id);
      if (current) onSignedOut();
      else setAttempt((value) => value + 1);
    } catch (failure) {
      if (failure instanceof AuthError && failure.status === 401) onSignedOut();
      else setError(authMessage(failure));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="security-content">
      <section aria-labelledby="phone-heading">
        <h2 id="phone-heading">Your phone number</h2>
        <p>{profile.phone}</p>
        <button
          type="button"
          className="secondary"
          onClick={() => setChanging((value) => !value)}
        >
          {changing ? 'Cancel phone change' : 'Change phone number'}
        </button>
        {changing && (
          <>
            <p className="field-help">
              Verify the new number to keep this account. Other signed-in
              browsers will be signed out. A recent sign-in is required.
            </p>
            <PhoneVerification
              changing
              onVerified={(value) => {
                onProfile(value);
                setChanging(false);
                setPage(0);
              }}
            />
          </>
        )}
      </section>
      <section aria-labelledby="sessions-heading">
        <h2 id="sessions-heading">Signed-in sessions</h2>
        <p className="field-help">Sign out any session you don’t recognize.</p>
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
        {!sessions && !error && <output>Loading sessions…</output>}
        {sessions?.items.length === 0 && <p>No sessions on this page.</p>}
        {sessions && (
          <ul className="session-list">
            {sessions.items.map((session) => (
              <li key={session.id}>
                <div>
                  <strong>
                    {session.current ? 'This browser' : 'Browser session'}
                  </strong>
                  <p>Signed in {date(session.createdAt)}</p>
                  <p>Expires {date(session.expiresAt)}</p>
                </div>
                <button
                  type="button"
                  className="secondary"
                  disabled={busy}
                  onClick={() => {
                    void revoke(session.id, session.current);
                  }}
                >
                  Sign out{session.current ? '' : ' session'}
                </button>
              </li>
            ))}
          </ul>
        )}
        <div className="form-actions">
          <button
            type="button"
            className="secondary"
            disabled={page === 0 || busy}
            onClick={() => setPage((value) => value - 1)}
          >
            Previous
          </button>
          <button
            type="button"
            className="secondary"
            disabled={
              !sessions || (page + 1) * sessions.size >= sessions.total || busy
            }
            onClick={() => setPage((value) => value + 1)}
          >
            Next
          </button>
          {error && (
            <button
              type="button"
              onClick={() => {
                setError('');
                setAttempt((value) => value + 1);
              }}
            >
              Try again
            </button>
          )}
        </div>
      </section>
    </div>
  );
}
