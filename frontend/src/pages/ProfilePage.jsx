import { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck, User as UserIcon, ChevronLeft, ChevronRight } from 'lucide-react';
import { notificationApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function ProfilePage() {
  const { user, refreshCounts } = useAuth();
  const toast = useToast();

  const [notifications, setNotifications] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);

  const loadNotifications = useCallback(
    async (page = 0) => {
      setLoading(true);
      try {
        const data = await notificationApi.getAll({ page, size: 8 });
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

  useEffect(() => {
    loadNotifications(0);
  }, [loadNotifications]);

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
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 space-y-8">
      {/* User Card */}
      <div className="card p-6 flex items-center gap-4">
        <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-indigo-100 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400">
          <UserIcon className="h-7 w-7" />
        </div>
        <div>
          <h1 className="text-xl font-bold">{user?.name}</h1>
          <p className="text-sm text-slate-500">{user?.email}</p>
          <span className="mt-1 inline-block rounded-full bg-slate-100 dark:bg-slate-800 px-2.5 py-0.5 text-xs font-semibold">
            {user?.role}
          </span>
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
