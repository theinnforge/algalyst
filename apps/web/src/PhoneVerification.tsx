import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import type { Challenge, Profile } from '@algalyst/shared';
import { authApi, AuthError, authMessage } from './api/auth';
import type { Channel } from './api/auth';

interface Props {
  changing?: boolean;
  onVerified: (profile: Profile) => void;
}

export function PhoneVerification({ changing = false, onVerified }: Props) {
  const [phone, setPhone] = useState('');
  const [code, setCode] = useState('');
  const [challenge, setChallenge] = useState<Challenge | null>(null);
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState<unknown>(null);
  const [blockedUntil, setBlockedUntil] = useState(0);
  const [blockedPhone, setBlockedPhone] = useState<string | null>(null);
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    if (!challenge && !blockedUntil) return;
    const interval = setInterval(() => {
      const current = Date.now();
      setNow(current);
      if (blockedUntil && current >= blockedUntil) {
        setBlockedUntil(0);
        setFailure((previous: unknown) =>
          previous instanceof AuthError &&
          previous.retryAt !== null &&
          previous.retryAt <= current
            ? null
            : previous,
        );
      }
    }, 1000);
    return () => clearInterval(interval);
  }, [challenge, blockedUntil]);
  const activeBlock =
    blockedPhone === null || blockedPhone === phone ? blockedUntil : 0;
  const retrySeconds = Math.max(
    0,
    Math.ceil((Math.max(challenge?.retryAt ?? 0, activeBlock) - now) / 1000),
  );
  const error = failure ? authMessage(failure) : '';
  const expired = challenge !== null && now >= challenge.expiresAt;

  async function send(channel: Channel) {
    if (retrySeconds > 0) return;
    setBusy(true);
    setFailure(null);
    try {
      const value = await authApi.requestCode(phone, channel, changing);
      setChallenge(value);
      setBlockedUntil(value.retryAt);
      setBlockedPhone(phone);
      setCode('');
      setNow(Date.now());
    } catch (failure) {
      setFailure(failure);
      if (failure instanceof AuthError && failure.retryAt !== null) {
        setBlockedUntil(failure.retryAt);
        setBlockedPhone(failure.phoneSpecific ? phone : null);
        setNow(Date.now());
      }
    } finally {
      setBusy(false);
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!challenge) {
      await send('SMS');
      return;
    }
    setBusy(true);
    setFailure(null);
    try {
      onVerified(await authApi.verify(challenge.id, code, changing));
    } catch (failure) {
      setFailure(failure);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form
      className="verification-form"
      onSubmit={(event) => {
        void submit(event);
      }}
    >
      <label htmlFor={changing ? 'new-phone' : 'phone'}>
        {changing ? 'New phone number' : 'Phone number'}
      </label>
      <input
        id={changing ? 'new-phone' : 'phone'}
        type="tel"
        autoComplete="tel"
        maxLength={40}
        placeholder="+91 98765 43210"
        value={phone}
        required
        disabled={busy || challenge !== null}
        onChange={(event) => {
          setPhone(event.target.value);
          setFailure(null);
        }}
      />
      <p className="field-help">
        Include your country code. Indian mobile numbers can use 10 digits.
      </p>
      {challenge && (
        <>
          <output>
            {expired
              ? 'This code has expired. Request a new one.'
              : 'A verification code was sent. It expires in five minutes.'}
          </output>
          <label htmlFor={changing ? 'new-phone-code' : 'code'}>
            Verification code
          </label>
          <input
            id={changing ? 'new-phone-code' : 'code'}
            inputMode="numeric"
            autoComplete="one-time-code"
            pattern="[0-9]{6}"
            minLength={6}
            maxLength={6}
            required
            value={code}
            disabled={busy}
            onChange={(event) =>
              setCode(event.target.value.replace(/[^0-9]/g, ''))
            }
          />
        </>
      )}
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <button
        type="submit"
        disabled={busy || expired || (!challenge && retrySeconds > 0)}
      >
        {busy
          ? 'Please wait…'
          : challenge
            ? changing
              ? 'Verify and change phone'
              : 'Verify and sign in'
            : retrySeconds > 0
              ? `Try again in ${retrySeconds}s`
              : 'Send code by SMS'}
      </button>
      {challenge && (
        <div className="form-actions">
          <button
            type="button"
            className="secondary"
            disabled={busy || retrySeconds > 0}
            onClick={() => {
              void send('SMS');
            }}
          >
            {retrySeconds > 0 ? `Resend in ${retrySeconds}s` : 'Resend SMS'}
          </button>
          <button
            type="button"
            className="secondary"
            disabled={busy || retrySeconds > 0}
            onClick={() => {
              void send('WHATSAPP');
            }}
          >
            Send via WhatsApp instead
          </button>
          <button
            type="button"
            className="text-button"
            disabled={busy}
            onClick={() => {
              setChallenge(null);
              setCode('');
              setFailure(null);
            }}
          >
            Use a different number
          </button>
        </div>
      )}
      {!challenge && (
        <button
          type="button"
          className="text-button"
          disabled={busy || retrySeconds > 0 || !phone.trim()}
          onClick={() => {
            void send('WHATSAPP');
          }}
        >
          Use WhatsApp instead
        </button>
      )}
    </form>
  );
}
