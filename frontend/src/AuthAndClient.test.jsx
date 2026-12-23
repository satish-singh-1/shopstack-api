import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import axios from 'axios';
import apiClient, {
  clearAuthTokens,
  getStoredRefreshToken,
  getStoredToken,
  saveAuthTokens,
} from './api/client';
import { AuthProvider, useAuth } from './context/AuthContext';
import { authApi, cartApi, notificationApi, userApi, wishlistApi } from './api/services';
import { addGuestItem, clearGuestCart, getGuestCart } from './utils/guestCart';

function AuthHarness() {
  const { user, isAuthenticated, cartCount, login } = useAuth();
  return (
    <div>
      <span data-testid="auth-status">{isAuthenticated ? user.email : 'guest'}</span>
      <span data-testid="cart-count">{cartCount}</span>
      <button
        onClick={() => login({ email: 'user@shopstack.com', password: 'Password123' })}
      >
        Trigger Login
      </button>
    </div>
  );
}

describe('AuthContext sync & Axios refresh interceptor', () => {
  beforeEach(() => {
    clearAuthTokens();
    clearGuestCart();
    vi.restoreAllMocks();
  });

  afterEach(() => {
    clearAuthTokens();
    clearGuestCart();
  });

  it('merges guest cart items into backend cart upon login', async () => {
    addGuestItem({ id: 7, name: 'Mechanical Keyboard', price: 120, stock: 5 }, 2);

    vi.spyOn(authApi, 'login').mockResolvedValue({
      token: 'jwt-access-1',
      refreshToken: 'rt-1',
      role: 'ROLE_USER',
    });
    vi.spyOn(userApi, 'getProfile').mockResolvedValue({
      id: 10,
      name: 'Aarav',
      email: 'user@shopstack.com',
      role: 'ROLE_USER',
    });
    const addSpy = vi.spyOn(cartApi, 'add').mockResolvedValue({});
    vi.spyOn(cartApi, 'get').mockResolvedValue({ totalItems: 2, items: [] });
    vi.spyOn(notificationApi, 'getUnread').mockResolvedValue([]);
    vi.spyOn(wishlistApi, 'getAll').mockResolvedValue([]);

    render(
      <AuthProvider>
        <AuthHarness />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('guest');
    expect(screen.getByTestId('cart-count')).toHaveTextContent('2');

    fireEvent.click(screen.getByText('Trigger Login'));

    await waitFor(() => {
      expect(screen.getByTestId('auth-status')).toHaveTextContent('user@shopstack.com');
    });

    expect(addSpy).toHaveBeenCalledWith({ productId: 7, quantity: 2 });
    expect(getGuestCart()).toEqual([]);
    expect(getStoredToken()).toBe('jwt-access-1');
  });

  it('refreshes expired JWT on 401 and retries original request', async () => {
    saveAuthTokens({ token: 'expired-jwt', refreshToken: 'valid-rt' });

    const originalAdapter = apiClient.defaults.adapter;
    let attempt = 0;
    apiClient.defaults.adapter = async (config) => {
      attempt += 1;
      if (attempt === 1) {
        return Promise.reject({
          config,
          response: { status: 401, data: { success: false, message: 'Expired' } },
        });
      }
      return {
        data: { success: true, data: [{ id: 1 }] },
        status: 200,
        statusText: 'OK',
        headers: {},
        config,
      };
    };

    const refreshSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: { accessToken: 'fresh-jwt', refreshToken: 'rotated-rt' },
    });

    try {
      const response = await apiClient.get('/api/orders/my');
      expect(response.status).toBe(200);
      expect(refreshSpy).toHaveBeenCalledWith('/api/auth/refresh', {
        refreshToken: 'valid-rt',
      });
      expect(getStoredToken()).toBe('fresh-jwt');
      expect(getStoredRefreshToken()).toBe('rotated-rt');
    } finally {
      apiClient.defaults.adapter = originalAdapter;
    }
  });

  it('clears tokens and dispatches shopstack:auth-expired when refresh fails', async () => {
    saveAuthTokens({ token: 'expired-jwt', refreshToken: 'revoked-rt' });

    const originalAdapter = apiClient.defaults.adapter;
    apiClient.defaults.adapter = async (config) =>
      Promise.reject({
        config,
        response: { status: 401, data: { success: false, message: 'Expired' } },
      });

    vi.spyOn(axios, 'post').mockRejectedValue(new Error('Refresh rejected'));

    const expiredListener = vi.fn();
    window.addEventListener('shopstack:auth-expired', expiredListener);

    try {
      await expect(apiClient.get('/api/orders/my')).rejects.toThrow('Refresh rejected');
      expect(getStoredToken()).toBeNull();
      expect(getStoredRefreshToken()).toBeNull();
      expect(expiredListener).toHaveBeenCalledTimes(1);
    } finally {
      window.removeEventListener('shopstack:auth-expired', expiredListener);
      apiClient.defaults.adapter = originalAdapter;
    }
  });
});
