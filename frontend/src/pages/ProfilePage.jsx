import { useCallback, useEffect, useState } from 'react';
import {
  Bell,
  CheckCheck,
  User as UserIcon,
  ChevronLeft,
  ChevronRight,
  Eye,
  EyeOff,
  ShieldCheck,
  ShieldAlert,
  KeyRound,
  Laptop,
  LogOut,
  Trash2,
} from 'lucide-react';
import { authApi, notificationApi, userApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import PasswordStrength, { evaluatePassword } from '../components/PasswordStrength';

export default function ProfilePage() {
  const { user, refreshCounts, reloadProfile, logout, logoutAll } = useAuth();
  const toast = useToast();

  // Profile & verification
  const [nameInput, setNameInput] = useState(user?.name || '');
  const [savingName, setSavingName] = useState(false);
  const [verifyOtp, setVerifyOtp] = useState('');
  const [devVerifyCode, setDevVerifyCode] = useState('');
  const [verifying, setVerifying] = useState(false);

  // Change password
  const [pwdForm, setPwdForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });
  const [showPwd, setShowPwd] = useState(false);
  const [changingPwd, setChangingPwd] = useState(false);

  // Active sessions
  const [sessions, setSessions] = useState([]);

  // Notifications
  const [notifications, setNotifications] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setNameInput(user?.name || '');
  }, [user]);

  const loadNotifications = useCallback(
    async (page = 0) => {
      setLoading(true);
      try {
        const data = await notificationApi.getAll({ page, size: 6 });
        setNotifications(data.content || []);
        setPageInfo({
          page: data.number ?? 0,
          totalPages: Math.max(1, data.totalPages ?? 1),
        });
      } catch (err) {
        toast.error(extractErrorMessage(err));
      } finally {
        setLoading(false);
      }
    },
    [toast]
  );

  const loadSessions = useCallback(async () => {
    try {
      const list = await authApi.getSessions();
      setSessions(list || []);
    } catch {
      setSessions([]);
    }
  }, []);

  useEffect(() => {
    loadNotifications(0);
    loadSessions();
  }, [loadNotifications, loadSessions]);

  const handleSaveName = async (e) => {
    e.preventDefault();
    setSavingName(true);
    try {
      await userApi.updateProfile({ name: nameInput });
      await reloadProfile();
      toast.success('Profile updated');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSavingName(false);
    }
  };

  const handleResendVerification = async () => {
    try {
      const res = await authApi.resendVerification();
      if (res?.devPreviewOtp) {
        setDevVerifyCode(res.devPreviewOtp);
      }
      toast.info(res?.message || 'Verification code sent');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleVerifyEmail = async (e) => {
    e.preventDefault();
    setVerifying(true);
    try {
      await authApi.verifyEmail(verifyOtp.trim());
      await reloadProfile();
      setVerifyOtp('');
      setDevVerifyCode('');
      toast.success('Email verified successfully');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setVerifying(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    if (!evaluatePassword(pwdForm.newPassword).isStrong) {
      toast.error('Please satisfy all password strength requirements');
      return;
    }
    if (pwdForm.newPassword !== pwdForm.confirmPassword) {
      toast.error('New passwords do not match');
      return;
    }
    setChangingPwd(true);
    try {
      await authApi.changePassword({
        currentPassword: pwdForm.currentPassword,
        newPassword: pwdForm.newPassword,
      });
      toast.success('Password updated. Please sign in again.');
      await logout();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setChangingPwd(false);
    }
  };

  const handleRevokeSession = async (id) => {
    try {
      await authApi.revokeSession(id);
      await loadSessions();
      toast.info('Device session revoked');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleLogoutAll = async () => {
    try {
      await logoutAll();
      toast.info('Signed out of all devices');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleMarkRead = async (id) => {
    try {
      await notificationApi.markRead(id);
      await Promise.all([loadNotifications(pageInfo.page), refreshCounts()]);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationApi.markAllRead();
      await Promise.all([loadNotifications(pageInfo.page), refreshCounts()]);
      toast.success('All notifications marked as read');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 space-y-6">
      {/* User Summary + Email Verification */}
      <div className="card p-6 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            {user?.avatarUrl ? (
              <img
                src={user.avatarUrl}
                alt={user.name}
                className="h-14 w-14 rounded-2xl object-cover ring-2 ring-indigo-500/20"
              />
            ) : (
              <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-indigo-100 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400">
                <UserIcon className="h-7 w-7" />
              </div>
            )}
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-xl font-bold">{user?.name}</h1>
                {user?.emailVerified ? (
                  <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 dark:bg-emerald-950 px-2.5 py-0.5 text-xs font-semibold text-emerald-700 dark:text-emerald-300">
                    <ShieldCheck className="h-3.5 w-3.5" />
                    Verified
                  </span>
                ) : (
                  <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 dark:bg-amber-950 px-2.5 py-0.5 text-xs font-semibold text-amber-700 dark:text-amber-300">
                    <ShieldAlert className="h-3.5 w-3.5" />
                    Unverified
                  </span>
                )}
                {user?.authProvider && user.authProvider !== 'LOCAL' && (
                  <span className="rounded-full bg-indigo-50 dark:bg-indigo-950 px-2.5 py-0.5 text-xs font-semibold text-indigo-700 dark:text-indigo-300">
                    {user.authProvider} Sign-In
                  </span>
                )}
              </div>
              <p className="text-sm text-slate-500">{user?.email}</p>
            </div>
          </div>

          <form onSubmit={handleSaveName} className="flex items-center gap-2">
            <input
              type="text"
              required
              minLength={2}
              value={nameInput}
              onChange={(e) => setNameInput(e.target.value)}
              className="input-field py-2 w-48"
              placeholder="Display name"
            />
            <button type="submit" disabled={savingName} className="btn-secondary py-2">
              {savingName ? 'Saving...' : 'Save Name'}
            </button>
          </form>
        </div>

        {!user?.emailVerified && (
          <div className="rounded-xl border border-amber-200 dark:border-amber-800 bg-amber-50 dark:bg-amber-950/40 p-4 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="text-sm font-medium text-amber-900 dark:text-amber-200">
                Verify your email address to secure your account.
              </p>
              <button
                type="button"
                onClick={handleResendVerification}
                className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
              >
                Send new code
              </button>
            </div>
            {devVerifyCode && (
              <p className="text-xs text-amber-800 dark:text-amber-300">
                Local dev code: <strong className="font-mono">{devVerifyCode}</strong>
              </p>
            )}
            <form onSubmit={handleVerifyEmail} className="flex flex-wrap gap-2">
              <input
                type="text"
                required
                maxLength={6}
                value={verifyOtp}
                onChange={(e) => setVerifyOtp(e.target.value)}
                placeholder="Enter 6-digit code"
                className="input-field w-44 font-mono"
              />
              <button type="submit" disabled={verifying} className="btn-primary py-2">
                {verifying ? 'Verifying...' : 'Verify Email'}
              </button>
            </form>
          </div>
        )}
      </div>

      {/* Security Grid: Change Password + Active Sessions */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Change Password */}
        <form onSubmit={handleChangePassword} className="card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold flex items-center gap-2">
              <KeyRound className="h-4 w-4 text-indigo-600" />
              Change Password
            </h2>
            <button
              type="button"
              onClick={() => setShowPwd((s) => !s)}
              className="inline-flex items-center gap-1 text-xs font-medium text-slate-500 hover:text-indigo-600"
            >
              {showPwd ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
              {showPwd ? 'Hide' : 'Show'}
            </button>
          </div>
          <input
            type={showPwd ? 'text' : 'password'}
            required
            placeholder="Current password"
            value={pwdForm.currentPassword}
            onChange={(e) => setPwdForm({ ...pwdForm, currentPassword: e.target.value })}
            className="input-field"
          />
          <div>
            <input
              type={showPwd ? 'text' : 'password'}
              required
              minLength={8}
              placeholder="New password (8+ chars, upper, lower, number)"
              value={pwdForm.newPassword}
              onChange={(e) => setPwdForm({ ...pwdForm, newPassword: e.target.value })}
              className="input-field"
            />
            <PasswordStrength password={pwdForm.newPassword} />
          </div>
          <input
            type={showPwd ? 'text' : 'password'}
            required
            placeholder="Confirm new password"
            value={pwdForm.confirmPassword}
            onChange={(e) => setPwdForm({ ...pwdForm, confirmPassword: e.target.value })}
            className="input-field"
          />
          <button type="submit" disabled={changingPwd} className="btn-primary w-full">
            {changingPwd ? 'Updating...' : 'Update Password'}
          </button>
        </form>

        {/* Active Sessions */}
        <div className="card p-6 space-y-4 flex flex-col justify-between">
          <div className="space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold flex items-center gap-2">
                <Laptop className="h-4 w-4 text-indigo-600" />
                Active Sessions ({sessions.length})
              </h2>
              {sessions.length > 0 && (
                <button
                  onClick={handleLogoutAll}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-rose-600 hover:underline"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Sign out all devices
                </button>
              )}
            </div>

            {sessions.length === 0 ? (
              <p className="text-sm text-slate-500 py-4">No active refresh sessions.</p>
            ) : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800 max-h-56 overflow-y-auto">
                {sessions.map((s) => (
                  <div key={s.id} className="py-2.5 flex items-center justify-between gap-3 text-xs">
                    <div className="min-w-0">
                      <p className="font-medium truncate">{s.deviceInfo || 'Web Browser'}</p>
                      <p className="text-slate-400">
                        IP: {s.ipAddress || '—'} · Signed in{' '}
                        {s.createdAt ? new Date(s.createdAt).toLocaleDateString() : ''}
                      </p>
                    </div>
                    <button
                      onClick={() => handleRevokeSession(s.id)}
                      className="p-1.5 text-slate-400 hover:text-rose-600 shrink-0"
                      title="Revoke session"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Notifications */}
      <div className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <Bell className="h-5 w-5 text-indigo-600" />
            Notifications
          </h2>
          <button onClick={handleMarkAllRead} className="btn-secondary py-1.5 px-3 text-xs">
            <CheckCheck className="h-4 w-4" />
            Mark all read
          </button>
        </div>

        {loading ? (
          <div className="h-32 animate-pulse rounded-xl bg-slate-100 dark:bg-slate-800" />
        ) : notifications.length === 0 ? (
          <p className="py-8 text-center text-sm text-slate-500">No notifications yet.</p>
        ) : (
          <div className="divide-y divide-slate-100 dark:divide-slate-800">
            {notifications.map((n) => (
              <div
                key={n.id}
                className={`py-3 flex items-start justify-between gap-4 ${
                  n.isRead ? 'opacity-65' : ''
                }`}
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="rounded bg-indigo-50 dark:bg-indigo-950 px-2 py-0.5 text-[11px] font-semibold text-indigo-600 dark:text-indigo-300">
                      {n.type}
                    </span>
                    <span className="text-xs text-slate-400">
                      {n.createdAt ? new Date(n.createdAt).toLocaleString() : ''}
                    </span>
                  </div>
                  <p className="text-sm">{n.message}</p>
                </div>
                {!n.isRead && (
                  <button
                    onClick={() => handleMarkRead(n.id)}
                    className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline shrink-0"
                  >
                    Mark read
                  </button>
                )}
              </div>
            ))}
          </div>
        )}

        {pageInfo.totalPages > 1 && (
          <div className="flex items-center justify-center gap-3 pt-2">
            <button
              disabled={pageInfo.page <= 0}
              onClick={() => loadNotifications(pageInfo.page - 1)}
              className="btn-secondary py-1.5 px-3 text-xs"
            >
              <ChevronLeft className="h-4 w-4" /> Prev
            </button>
            <span className="text-xs">
              Page {pageInfo.page + 1} of {pageInfo.totalPages}
            </span>
            <button
              disabled={pageInfo.page + 1 >= pageInfo.totalPages}
              onClick={() => loadNotifications(pageInfo.page + 1)}
              className="btn-secondary py-1.5 px-3 text-xs"
            >
              Next <ChevronRight className="h-4 w-4" />
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
