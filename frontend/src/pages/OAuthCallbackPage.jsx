import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { AlertCircle, Loader2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage } from '../api/client';

export default function OAuthCallbackPage() {
  const [searchParams] = useSearchParams();
  const { loginWithOAuthCode } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [error, setError] = useState('');
  const exchangedRef = useRef(false);

  useEffect(() => {
    if (exchangedRef.current) return;
    exchangedRef.current = true;

    const oauthError = searchParams.get('error');
    const code = searchParams.get('code');

    if (oauthError) {
      setError(oauthError);
      return;
    }

    if (!code) {
      setError('Missing authorization code from social sign-in.');
      return;
    }

    loginWithOAuthCode(code)
      .then((data) => {
        toast.success('Signed in successfully!');
        const savedRedirect = sessionStorage.getItem('shopstack_post_login_redirect');
        if (savedRedirect) {
          sessionStorage.removeItem('shopstack_post_login_redirect');
        }
        const dest = savedRedirect || (data.role === 'ROLE_ADMIN' ? '/admin' : '/');
        navigate(dest, { replace: true });
      })
      .catch((err) => {
        setError(extractErrorMessage(err));
      });
  }, [loginWithOAuthCode, navigate, searchParams, toast]);

  if (error) {
    return (
      <div className="mx-auto flex min-h-[75vh] max-w-md items-center px-4 py-12">
        <div className="card w-full p-8 text-center space-y-4">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-rose-100 dark:bg-rose-950 text-rose-600 dark:text-rose-400">
            <AlertCircle className="h-6 w-6" />
          </div>
          <h1 className="text-xl font-bold">Social Sign-In Failed</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">{error}</p>
          <Link to="/login" className="btn-primary inline-flex px-5 py-2.5 text-sm">
            Back to Sign In
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto flex min-h-[75vh] max-w-md items-center justify-center px-4">
      <div className="card p-8 text-center space-y-3">
        <Loader2 className="mx-auto h-8 w-8 animate-spin text-indigo-600" />
        <p className="text-sm font-medium text-slate-600 dark:text-slate-300">
          Completing secure sign-in...
        </p>
      </div>
    </div>
  );
}
