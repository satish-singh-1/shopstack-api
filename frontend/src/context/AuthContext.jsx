import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  clearAuthTokens,
  getStoredRefreshToken,
  getStoredToken,
  ROLE_KEY,
  saveAuthTokens,
} from '../api/client';
import { authApi, cartApi, notificationApi, userApi, wishlistApi } from '../api/services';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [role, setRole] = useState(() => localStorage.getItem(ROLE_KEY));
  const [loading, setLoading] = useState(Boolean(getStoredToken()));
  const [cartCount, setCartCount] = useState(0);
  const [unreadCount, setUnreadCount] = useState(0);
  const [wishlistIds, setWishlistIds] = useState([]);

  const refreshCounts = useCallback(async () => {
    if (!getStoredToken()) {
      setCartCount(0);
      setUnreadCount(0);
      setWishlistIds([]);
      return;
    }
    try {
      const [cartRes, unreadRes, wishRes] = await Promise.allSettled([
        cartApi.get(),
        notificationApi.getUnread(),
        wishlistApi.getAll(),
      ]);
      if (cartRes.status === 'fulfilled') {
        setCartCount(cartRes.value?.totalItems || 0);
      } else {
        setCartCount(0);
      }
      if (unreadRes.status === 'fulfilled') {
        setUnreadCount(Array.isArray(unreadRes.value) ? unreadRes.value.length : 0);
      }
      if (wishRes.status === 'fulfilled') {
        setWishlistIds((wishRes.value || []).map((w) => w.productId));
      }
    } catch {
      // Ignore transient errors
    }
  }, []);

  const loadSession = useCallback(async () => {
    if (!getStoredToken()) {
      setUser(null);
      setRole(null);
      setLoading(false);
      return;
    }
    try {
      const profile = await userApi.getProfile();
      setUser(profile);
      setRole(profile.role);
      localStorage.setItem(ROLE_KEY, profile.role);
      await refreshCounts();
    } catch {
      clearAuthTokens();
      setUser(null);
      setRole(null);
    } finally {
      setLoading(false);
    }
  }, [refreshCounts]);

  useEffect(() => {
    loadSession();
  }, [loadSession]);

  useEffect(() => {
    const handleExpired = () => {
      setUser(null);
      setRole(null);
      setCartCount(0);
      setUnreadCount(0);
      setWishlistIds([]);
    };
    window.addEventListener('shopstack:auth-expired', handleExpired);
    return () => window.removeEventListener('shopstack:auth-expired', handleExpired);
  }, []);

  const login = async (credentials) => {
    const data = await authApi.login(credentials);
    saveAuthTokens({
      token: data.token,
      refreshToken: data.refreshToken,
      role: data.role,
    });
    await loadSession();
    return data;
  };

  const register = async (payload) => {
    return authApi.register(payload);
  };

  const logout = async () => {
    const rt = getStoredRefreshToken();
    try {
      if (rt) await authApi.logout(rt);
    } catch {
      // Clear local state regardless
    } finally {
      clearAuthTokens();
      setUser(null);
      setRole(null);
      setCartCount(0);
      setUnreadCount(0);
      setWishlistIds([]);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        role,
        isAuthenticated: Boolean(user),
        isAdmin: role === 'ROLE_ADMIN',
        loading,
        cartCount,
        unreadCount,
        wishlistIds,
        login,
        register,
        logout,
        refreshCounts,
        reloadProfile: loadSession,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
