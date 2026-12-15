import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import LoginPage from './pages/LoginPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import CartPage from './pages/CartPage';
import NotFoundPage from './pages/NotFoundPage';
import ProtectedRoute from './components/ProtectedRoute';
import { ToastProvider } from './context/ToastContext';
import {
  addGuestItem,
  buildGuestCartResponse,
  clearGuestCart,
  updateGuestItemQty,
} from './utils/guestCart';
import {
  clearGuestWishlist,
  getGuestWishlistIds,
  toggleGuestWishlistItem,
} from './utils/guestWishlist';

const mockNavigate = vi.fn();
vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom');
  return { ...actual, useNavigate: () => mockNavigate };
});

const authState = {
  user: null,
  login: vi.fn(),
  isAuthenticated: false,
  isAdmin: false,
  loading: false,
  refreshCounts: vi.fn(),
  reloadProfile: vi.fn(),
};

vi.mock('./context/AuthContext', () => ({
  useAuth: () => authState,
}));

vi.mock('./api/services', () => ({
  authApi: {
    getOAuthProviders: vi.fn(() => Promise.resolve({ google: true, github: true })),
    exchangeOAuthCode: vi.fn(),
  },
}));

describe('Frontend smoke tests', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    authState.isAuthenticated = false;
    authState.isAdmin = false;
    authState.loading = false;
  });

  it('renders LoginPage with email, password, and forgot password link', () => {
    render(
      <MemoryRouter>
        <ToastProvider>
          <LoginPage />
        </ToastProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Sign in to ShopStack')).toBeInTheDocument();
    expect(screen.getByText('Forgot password?')).toBeInTheDocument();
    expect(screen.getByText('Create an account')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /google/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /github/i })).toBeInTheDocument();
  });

  it('renders ForgotPasswordPage step 1', () => {
    render(
      <MemoryRouter>
        <ToastProvider>
          <ForgotPasswordPage />
        </ToastProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Reset your password')).toBeInTheDocument();
    expect(screen.getByText('Send Reset Code')).toBeInTheDocument();
  });

  it('renders 403 Forbidden screen when non-admin accesses admin route', () => {
    authState.isAuthenticated = true;
    authState.isAdmin = false;

    render(
      <MemoryRouter>
        <ProtectedRoute adminOnly>
          <div>Admin Secret</div>
        </ProtectedRoute>
      </MemoryRouter>
    );

    expect(screen.getByText('Administrator Access Required')).toBeInTheDocument();
    expect(screen.queryByText('Admin Secret')).not.toBeInTheDocument();
  });

  it('renders NotFoundPage for unknown routes', () => {
    render(
      <MemoryRouter>
        <NotFoundPage />
      </MemoryRouter>
    );

    expect(screen.getByText('404')).toBeInTheDocument();
    expect(screen.getByText('Page not found')).toBeInTheDocument();
  });

  it('persists guest cart items, updates quantities, and calculates totals', () => {
    clearGuestCart();
    addGuestItem({ id: 101, name: 'Mechanical Keyboard', price: 99.5, stock: 5 }, 2);
    let state = updateGuestItemQty(101, 3);
    expect(state.totalItems).toBe(3);
    expect(state.totalAmount).toBe(298.5);
    state = clearGuestCart();
    expect(buildGuestCartResponse().totalItems).toBe(0);
  });

  it('persists guest wishlist items without requiring login', () => {
    clearGuestWishlist();
    const res = toggleGuestWishlistItem({ id: 55, name: 'ANC Headphones', price: 149 });
    expect(res.added).toBe(true);
    expect(getGuestWishlistIds()).toEqual([55]);
    clearGuestWishlist();
  });

  it('redirects guest to /login only when clicking Place Order on CartPage', () => {
    clearGuestCart();
    addGuestItem({ id: 101, name: 'Mechanical Keyboard', price: 99.5, stock: 5 }, 1);

    render(
      <MemoryRouter>
        <ToastProvider>
          <CartPage />
        </ToastProvider>
      </MemoryRouter>
    );

    const placeOrderBtn = screen.getByRole('button', { name: /place order/i });
    fireEvent.click(placeOrderBtn);

    expect(mockNavigate).toHaveBeenCalledWith('/login', {
      state: { from: { pathname: '/cart' } },
    });
    clearGuestCart();
  });
});
