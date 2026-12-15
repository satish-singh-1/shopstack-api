import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  clearAuthTokens,
  getStoredRefreshToken,
  getStoredToken,
  saveAuthTokens,
  TOKEN_KEY,
} from '../api/client';
import { authApi, cartApi, notificationApi, userApi, wishlistApi } from '../api/services';
import { buildGuestCartResponse, clearGuestCart, getGuestCart } from '../utils/guestCart';
import {
  clearGuestWishlist,
  getGuestWishlist,
  getGuestWishlistIds,
} from '../utils/guestWishlist';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(getStoredToken()));
  const [cartCount, setCartCount] = useState(0);
  const [unreadCount, setUnreadCount] = useState(0);
  const [wishlistIds, setWishlistIds] = useState([]);

  const resetLocalAuth = useCallback(() => {
    clearAuthTokens();
    setUser(null);
    setCartCount(0);
    setUnreadCount(0);
    setWishlistIds([]);
  }, []);

  const refreshCounts = useCallback(async () => {
    if (!getStoredToken()) {
      setCartCount(buildGuestCartResponse().totalItems);
      setUnreadCount(0);
      setWishlistIds(getGuestWishlistIds());
      return;
    }
    try {
      const [cartRes, unreadRes, wishRes] = await Promise.allSettled([
        cartApi.get(),
        notificationApi.getUnread(),
        wishlistApi.getAll(),
      ]);
      setCartCount(cartRes.status === 'fulfilled' ? cartRes.value?.totalItems || 0 : 0);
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

  const syncGuestDataToServer = useCallback(async () => {
    const guestItems = getGuestCart();
    if (guestItems.length) {
      await Promise.allSettled(
        guestItems.map((item) =>
          cartApi.add({ productId: item.productId, quantity: item.quantity })
        )
      );
      clearGuestCart();
    }
    const guestWish = getGuestWishlist();
    if (guestWish.length) {
      await Promise.allSettled(
        guestWish.map((item) => wishlistApi.add(item.productId))
      );
      clearGuestWishlist();
    }
  }, []);

  const loadSession = useCallback(
    async ({ throwOnError = false } = {}) => {
      if (!getStoredToken()) {
        resetLocalAuth();
        setCartCount(buildGuestCartResponse().totalItems);
        setWishlistIds(getGuestWishlistIds());
        setLoading(false);
        return null;
      }
      try {
        const profile = await userApi.getProfile();
        setUser(profile);
        await syncGuestDataToServer();
        await refreshCounts();
        return profile;
      } catch (err) {
        resetLocalAuth();
        if (throwOnError) {
          throw err;
        }
        return null;
      } finally {
        setLoading(false);
      }
    },
    [refreshCounts, resetLocalAuth, syncGuestDataToServer]
  );

  useEffect(() => {
    loadSession();
  }, [loadSession]);

  useEffect(() => {
    const handleExpired = () => {
      resetLocalAuth();
    };
    const handleStorageChange = (event) => {
      if (event.key === TOKEN_KEY) {
        if (!event.newValue) {
          resetLocalAuth();
        } else {
          loadSession();
        }
      }
    };
    window.addEventListener('shopstack:auth-expired', handleExpired);
    window.addEventListener('storage', handleStorageChange);
    return () => {
      window.removeEventListener('shopstack:auth-expired', handleExpired);
      window.removeEventListener('storage', handleStorageChange);
    };
  }, [loadSession, resetLocalAuth]);

  const login = async (credentials) => {
    const data = await authApi.login(credentials);
    saveAuthTokens({
      token: data.token,
      refreshToken: data.refreshToken,
    });
    const profile = await loadSession({ throwOnError: true });
    return { ...data, role: profile?.role || data.role };
  };

  const loginWithOAuthCode = async (code) => {
    const data = await authApi.exchangeOAuthCode(code);
    saveAuthTokens({
      token: data.token,
      refreshToken: data.refreshToken,
    });
    const profile = await loadSession({ throwOnError: true });
    return { ...data, role: profile?.role || data.role };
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
      resetLocalAuth();
    }
  };

  const logoutAll = async () => {
    try {
      await authApi.logoutAll();
    } finally {
      resetLocalAuth();
    }
  };

  const role = user?.role || null;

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
        loginWithOAuthCode,
        register,
        logout,
        logoutAll,
        refreshCounts,
        reloadProfile: loadSession,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
