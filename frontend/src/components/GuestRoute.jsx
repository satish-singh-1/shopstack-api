import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function GuestRoute({ children }) {
  const { isAuthenticated, isAdmin, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
      </div>
    );
  }

  if (isAuthenticated) {
    const fromPath = location.state?.from?.pathname;
    const savedRedirect = sessionStorage.getItem('shopstack_post_login_redirect');
    if (savedRedirect) {
      sessionStorage.removeItem('shopstack_post_login_redirect');
    }
    const destination = fromPath || savedRedirect || (isAdmin ? '/admin' : '/');
    return <Navigate to={destination} replace />;
  }

  return children;
}
