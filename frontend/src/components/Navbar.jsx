import { useState, useEffect, useRef } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  ShoppingBag,
  Heart,
  Bell,
  Sun,
  Moon,
  User,
  LogOut,
  ShieldCheck,
  Package,
  Menu,
  X,
  CheckCheck,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { notificationApi } from '../api/services';

export default function Navbar() {
  const { user, isAuthenticated, isAdmin, cartCount, unreadCount, logout, refreshCounts } = useAuth();
  const { dark, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const [mobileOpen, setMobileOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [unreadList, setUnreadList] = useState([]);
  const notifRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (notifRef.current && !notifRef.current.contains(e.target)) {
        setNotifOpen(false);
      }
    };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const toggleNotifications = async () => {
    const next = !notifOpen;
    setNotifOpen(next);
    if (next && isAuthenticated) {
      try {
        const list = await notificationApi.getUnread();
        setUnreadList(list || []);
      } catch {
        setUnreadList([]);
      }
    }
  };

  const handleMarkAllRead = async () => {
    await notificationApi.markAllRead();
    setUnreadList([]);
    await refreshCounts();
  };

  const handleMarkOneRead = async (id) => {
    await notificationApi.markRead(id);
    setUnreadList((prev) => prev.filter((n) => n.id !== id));
    await refreshCounts();
  };

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const navLinkClass = ({ isActive }) =>
    `text-sm font-medium transition ${
      isActive
        ? 'text-indigo-600 dark:text-indigo-400'
        : 'text-slate-600 dark:text-slate-300 hover:text-slate-900 dark:hover:text-white'
    }`;

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/80 dark:border-slate-800 bg-white/85 dark:bg-slate-950/85 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        {/* Brand */}
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-sm">
            <ShoppingBag className="h-5 w-5" />
          </div>
          <span className="text-lg font-bold tracking-tight text-slate-900 dark:text-white">
            Shop<span className="text-indigo-600 dark:text-indigo-400">Stack</span>
          </span>
        </Link>

        {/* Desktop Nav */}
        <nav className="hidden md:flex items-center gap-6">
          <NavLink to="/" className={navLinkClass}>
            Storefront
          </NavLink>
          {isAuthenticated && (
            <>
              <NavLink to="/orders" className={navLinkClass}>
                My Orders
              </NavLink>
              <NavLink to="/wishlist" className={navLinkClass}>
                Wishlist
              </NavLink>
            </>
          )}
          {isAdmin && (
            <NavLink
              to="/admin"
              className={({ isActive }) =>
                `inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-sm font-semibold transition ${
                  isActive
                    ? 'bg-indigo-600 text-white'
                    : 'bg-indigo-50 dark:bg-indigo-950/70 text-indigo-700 dark:text-indigo-300 hover:bg-indigo-100 dark:hover:bg-indigo-900/60'
                }`
              }
            >
              <ShieldCheck className="h-4 w-4" />
              Admin
            </NavLink>
          )}
        </nav>

        {/* Actions */}
        <div className="flex items-center gap-2">
          <button
            onClick={toggleTheme}
            className="rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
            aria-label="Toggle theme"
            title={dark ? 'Switch to light mode' : 'Switch to dark mode'}
          >
            {dark ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
          </button>

          {isAuthenticated ? (
            <>
              <Link
                to="/wishlist"
                className="hidden sm:inline-flex rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                title="Wishlist"
              >
                <Heart className="h-5 w-5" />
              </Link>

              {/* Notifications Dropdown */}
              <div className="relative" ref={notifRef}>
                <button
                  onClick={toggleNotifications}
                  className="relative rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                  title="Notifications"
                >
                  <Bell className="h-5 w-5" />
                  {unreadCount > 0 && (
                    <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-[1rem] items-center justify-center rounded-full bg-rose-500 px-1 text-[10px] font-bold text-white">
                      {unreadCount}
                    </span>
                  )}
                </button>

                {notifOpen && (
                  <div className="absolute right-0 mt-2 w-80 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-3 shadow-xl">
                    <div className="flex items-center justify-between pb-2 border-b border-slate-100 dark:border-slate-800">
                      <span className="text-sm font-semibold">Unread Notifications</span>
                      {unreadList.length > 0 && (
                        <button
                          onClick={handleMarkAllRead}
                          className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 dark:text-indigo-400 hover:underline"
                        >
                          <CheckCheck className="h-3.5 w-3.5" />
                          Mark all read
                        </button>
                      )}
                    </div>
                    <div className="max-h-64 overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800">
                      {unreadList.length === 0 ? (
                        <p className="py-6 text-center text-xs text-slate-500">
                          You're all caught up!
                        </p>
                      ) : (
                        unreadList.map((n) => (
                          <div key={n.id} className="py-2.5 flex items-start justify-between gap-2">
                            <div>
                              <span className="inline-block rounded bg-indigo-50 dark:bg-indigo-950 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-600 dark:text-indigo-300">
                                {n.type}
                              </span>
                              <p className="mt-1 text-xs text-slate-700 dark:text-slate-300">
                                {n.message}
                              </p>
                            </div>
                            <button
                              onClick={() => handleMarkOneRead(n.id)}
                              className="text-[11px] font-medium text-indigo-600 dark:text-indigo-400 hover:underline shrink-0"
                            >
                              Read
                            </button>
                          </div>
                        ))
                      )}
                    </div>
                    <Link
                      to="/profile"
                      onClick={() => setNotifOpen(false)}
                      className="mt-2 block rounded-xl bg-slate-50 dark:bg-slate-800/70 py-1.5 text-center text-xs font-medium text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
                    >
                      View all notifications
                    </Link>
                  </div>
                )}
              </div>

              <Link
                to="/cart"
                className="relative rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                title="Shopping Cart"
              >
                <ShoppingBag className="h-5 w-5" />
                {cartCount > 0 && (
                  <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-[1rem] items-center justify-center rounded-full bg-indigo-600 px-1 text-[10px] font-bold text-white">
                    {cartCount}
                  </span>
                )}
              </Link>

              <Link
                to="/profile"
                className="hidden sm:inline-flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-800 px-3 py-1.5 text-sm font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-900 transition"
              >
                <User className="h-4 w-4 text-indigo-600 dark:text-indigo-400" />
                <span className="max-w-[110px] truncate">{user?.name}</span>
              </Link>

              <button
                onClick={handleLogout}
                className="hidden sm:inline-flex rounded-xl p-2 text-slate-500 hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 transition"
                title="Sign out"
              >
                <LogOut className="h-5 w-5" />
              </button>
            </>
          ) : (
            <div className="flex items-center gap-2">
              <Link
                to="/wishlist"
                className="hidden sm:inline-flex rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                title="Wishlist"
              >
                <Heart className="h-5 w-5" />
              </Link>
              <Link
                to="/cart"
                className="relative rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
                title="Shopping Cart"
              >
                <ShoppingBag className="h-5 w-5" />
                {cartCount > 0 && (
                  <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-[1rem] items-center justify-center rounded-full bg-indigo-600 px-1 text-[10px] font-bold text-white">
                    {cartCount}
                  </span>
                )}
              </Link>
              <Link to="/login" className="btn-secondary py-2 px-3.5">
                Sign In
              </Link>
              <Link to="/register" className="btn-primary py-2 px-3.5 hidden sm:inline-flex">
                Create Account
              </Link>
            </div>
          )}

          <button
            onClick={() => setMobileOpen((o) => !o)}
            className="md:hidden rounded-xl p-2 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
            aria-label="Toggle menu"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {/* Mobile Nav Drawer */}
      {mobileOpen && (
        <div className="md:hidden border-t border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 px-4 py-3 space-y-2">
          <Link to="/" onClick={() => setMobileOpen(false)} className="block py-2 text-sm font-medium">
            Storefront
          </Link>
          {isAuthenticated ? (
            <>
              <Link to="/orders" onClick={() => setMobileOpen(false)} className="flex items-center gap-2 py-2 text-sm font-medium">
                <Package className="h-4 w-4" /> My Orders
              </Link>
              <Link to="/wishlist" onClick={() => setMobileOpen(false)} className="block py-2 text-sm font-medium">
                Wishlist
              </Link>
              <Link to="/profile" onClick={() => setMobileOpen(false)} className="block py-2 text-sm font-medium">
                Profile & Notifications
              </Link>
              {isAdmin && (
                <Link to="/admin" onClick={() => setMobileOpen(false)} className="block py-2 text-sm font-semibold text-indigo-600">
                  Admin Dashboard
                </Link>
              )}
              <button
                onClick={() => {
                  setMobileOpen(false);
                  handleLogout();
                }}
                className="w-full text-left py-2 text-sm font-medium text-rose-600"
              >
                Sign Out
              </button>
            </>
          ) : (
            <div className="space-y-2">
              <Link to="/wishlist" onClick={() => setMobileOpen(false)} className="block py-2 text-sm font-medium">
                Wishlist
              </Link>
              <Link to="/cart" onClick={() => setMobileOpen(false)} className="block py-2 text-sm font-medium">
                Cart {cartCount > 0 ? `(${cartCount})` : ''}
              </Link>
              <div className="flex items-center gap-2 pt-2">
                <Link to="/login" onClick={() => setMobileOpen(false)} className="btn-secondary flex-1 py-2 text-center text-sm">
                  Sign In
                </Link>
                <Link to="/register" onClick={() => setMobileOpen(false)} className="btn-primary flex-1 py-2 text-center text-sm">
                  Create Account
                </Link>
              </div>
            </div>
          )}
        </div>
      )}
    </header>
  );
}
