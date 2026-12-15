import { Link, Navigate, useLocation } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function ProtectedRoute({ children, adminOnly = false }) {
  const { isAuthenticated, isAdmin, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (adminOnly && !isAdmin) {
    return (
      <div className="mx-auto flex min-h-[70vh] max-w-md items-center px-4 py-12">
        <div className="card w-full p-8 text-center space-y-4">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-rose-100 dark:bg-rose-950 text-rose-600 dark:text-rose-400">
            <ShieldAlert className="h-6 w-6" />
          </div>
          <div className="space-y-1">
            <p className="text-xs font-semibold uppercase tracking-wider text-rose-600">
              403 · Forbidden
            </p>
            <h1 className="text-xl font-bold">Administrator Access Required</h1>
            <p className="text-sm text-slate-500 dark:text-slate-400">
              Your current account does not have permission to open this admin area.
            </p>
          </div>
          <div className="flex items-center justify-center gap-3 pt-2">
            <Link to="/" className="btn-primary py-2 px-4 text-sm">
              Back to Storefront
            </Link>
            <Link to="/profile" className="btn-secondary py-2 px-4 text-sm">
              My Account
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return children;
}
