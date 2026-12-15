import { useEffect, useState } from 'react';
import { authApi } from '../api/services';

export default function SocialAuthButtons() {
  const [providers, setProviders] = useState({ google: false, github: false });
  const [setupHint, setSetupHint] = useState('');

  useEffect(() => {
    let mounted = true;
    authApi
      .getOAuthProviders()
      .then((res) => {
        if (mounted && res) {
          setProviders({
            google: Boolean(res.google),
            github: Boolean(res.github),
          });
        }
      })
      .catch(() => {
        // Keep defaults if backend is unreachable
      });
    return () => {
      mounted = false;
    };
  }, []);

  const startOAuth = (provider) => {
    const enabled = providers[provider];
    if (!enabled) {
      const prefix = provider === 'google' ? 'GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET' : 'GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET';
      setSetupHint(
        `${provider === 'google' ? 'Google' : 'GitHub'} OAuth2 credentials are not configured yet. Add ${prefix} to e-commers/.env and restart the backend.`
      );
      return;
    }
    setSetupHint('');
    const base = import.meta.env.VITE_API_BASE_URL || '';
    window.location.assign(`${base}/oauth2/authorization/${provider}`);
  };

  return (
    <div className="space-y-3">
      <div className="relative flex items-center py-1">
        <div className="flex-grow border-t border-slate-200 dark:border-slate-800" />
        <span className="mx-3 shrink text-xs font-medium text-slate-400 uppercase tracking-wider">
          Or continue with
        </span>
        <div className="flex-grow border-t border-slate-200 dark:border-slate-800" />
      </div>

      <div className="grid grid-cols-2 gap-3">
        <button
          type="button"
          onClick={() => startOAuth('google')}
          className="btn-secondary w-full justify-center py-2.5 text-sm font-semibold"
        >
          <GoogleIcon />
          Google
        </button>
        <button
          type="button"
          onClick={() => startOAuth('github')}
          className="btn-secondary w-full justify-center py-2.5 text-sm font-semibold"
        >
          <GitHubIcon />
          GitHub
        </button>
      </div>

      {setupHint && (
        <p className="rounded-xl border border-amber-200 dark:border-amber-800 bg-amber-50 dark:bg-amber-950/50 p-2.5 text-xs text-amber-800 dark:text-amber-200">
          {setupHint}
        </p>
      )}
    </div>
  );
}

function GoogleIcon() {
  return (
    <svg className="h-4 w-4" viewBox="0 0 24 24" aria-hidden="true">
      <path
        fill="#4285F4"
        d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z"
      />
      <path
        fill="#34A853"
        d="M12 24c3.3 0 6.08-1.09 8.1-2.96l-3.88-3.05c-1.09.73-2.48 1.16-4.22 1.16-3.24 0-5.99-2.19-6.97-5.13H1.03v3.14C3.04 21.14 7.21 24 12 24Z"
      />
      <path
        fill="#FBBC05"
        d="M5.03 14.02A7.18 7.18 0 0 1 4.65 12c0-.7.13-1.38.38-2.02V6.84H1.03A11.98 11.98 0 0 0 0 12c0 1.94.46 3.77 1.03 5.16l4-3.14Z"
      />
      <path
        fill="#EA4335"
        d="M12 4.85c1.8 0 3.41.62 4.68 1.84l3.51-3.51C18.07 1.19 15.3 0 12 0 7.21 0 3.04 2.86 1.03 6.84l4 3.14c.98-2.94 3.73-5.13 6.97-5.13Z"
      />
    </svg>
  );
}

function GitHubIcon() {
  return (
    <svg className="h-4 w-4 fill-current" viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 .5a12 12 0 0 0-3.79 23.39c.6.11.82-.26.82-.58v-2.04c-3.34.73-4.04-1.61-4.04-1.61-.55-1.38-1.33-1.75-1.33-1.75-1.09-.74.08-.73.08-.73 1.2.09 1.84 1.24 1.84 1.24 1.07 1.83 2.81 1.3 3.5.99.11-.78.42-1.3.76-1.6-2.67-.3-5.47-1.33-5.47-5.93 0-1.31.47-2.38 1.24-3.22-.12-.3-.54-1.52.12-3.18 0 0 1.01-.32 3.3 1.23a11.5 11.5 0 0 1 6 0c2.29-1.55 3.3-1.23 3.3-1.23.66 1.66.24 2.88.12 3.18.77.84 1.24 1.91 1.24 3.22 0 4.61-2.81 5.63-5.48 5.92.43.37.81 1.1.81 2.22v3.29c0 .32.22.7.82.58A12 12 0 0 0 12 .5Z" />
    </svg>
  );
}
