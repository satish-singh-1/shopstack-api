import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { CreditCard, Package, Receipt, XCircle, ChevronLeft, ChevronRight } from 'lucide-react';
import { orderApi, paymentApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const STATUS_BADGE = {
  PENDING: 'bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-300',
  CONFIRMED: 'bg-sky-100 text-sky-800 dark:bg-sky-950 dark:text-sky-300',
  PROCESSING: 'bg-indigo-100 text-indigo-800 dark:bg-indigo-950 dark:text-indigo-300',
  SHIPPED: 'bg-purple-100 text-purple-800 dark:bg-purple-950 dark:text-purple-300',
  DELIVERED: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300',
  CANCELLED: 'bg-rose-100 text-rose-800 dark:bg-rose-950 dark:text-rose-300',
};

export default function OrdersPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const { refreshCounts } = useAuth();
  const toast = useToast();

  const [orders, setOrders] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);

  // Payment modal
  const [payOrder, setPayOrder] = useState(null);
  const [paymentMethod, setPaymentMethod] = useState('CARD');
  const [transactionId, setTransactionId] = useState('');
  const [paying, setPaying] = useState(false);

  // Receipt modal
  const [receipt, setReceipt] = useState(null);

  const loadOrders = useCallback(
    async (page = 0) => {
      setLoading(true);
      try {
        const data = await orderApi.getMy({ page, size: 6 });
        setOrders(data.content || []);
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
    loadOrders(0);
  }, [loadOrders]);

  useEffect(() => {
    const payOrderId = Number(searchParams.get('pay'));
    if (!payOrderId || orders.length === 0) return;
    const match = orders.find(
      (o) => o.id === payOrderId && o.orderStatus === 'PENDING' && o.paymentStatus === 'PENDING'
    );
    if (match) {
      setPayOrder(match);
      setSearchParams({}, { replace: true });
    }
  }, [orders, searchParams, setSearchParams]);

  const handlePaySubmit = async (e) => {
    e.preventDefault();
    setPaying(true);
    try {
      const res = await paymentApi.process({
        orderId: payOrder.id,
        paymentMethod,
        transactionId: transactionId.trim() || null,
      });
      toast.success(
        paymentMethod === 'COD'
          ? `COD confirmed (${res.transactionId})`
          : `Payment successful (${res.transactionId})`
      );
      setPayOrder(null);
      setTransactionId('');
      await Promise.all([loadOrders(pageInfo.page), refreshCounts()]);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setPaying(false);
    }
  };

  const handleViewReceipt = async (orderId) => {
    try {
      const data = await paymentApi.getByOrder(orderId);
      setReceipt(data);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleCancelOrder = async (orderId) => {
    try {
      await orderApi.cancel(orderId);
      toast.info('Order cancelled and stock restored');
      await Promise.all([loadOrders(pageInfo.page), refreshCounts()]);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 space-y-6">
      <h1 className="text-2xl font-bold">My Orders</h1>

      {loading ? (
        <div className="space-y-4">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="card h-40 animate-pulse" />
          ))}
        </div>
      ) : orders.length === 0 ? (
        <div className="card py-16 text-center space-y-3">
          <Package className="mx-auto h-12 w-12 text-slate-400" />
          <p className="text-lg font-semibold">No orders yet</p>
          <p className="text-sm text-slate-500">Your placed orders and receipts will appear here.</p>
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((order) => {
            const canPay =
              order.paymentStatus === 'PENDING' && order.orderStatus === 'PENDING';
            const canCancel =
              order.orderStatus === 'PENDING' || order.orderStatus === 'CONFIRMED';

            return (
              <div key={order.id} className="card p-5 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 dark:border-slate-800 pb-3">
                  <div>
                    <p className="font-mono text-xs text-slate-500">{order.orderNumber}</p>
                    <p className="text-xs text-slate-400 mt-0.5">
                      Placed {order.orderDate ? new Date(order.orderDate).toLocaleString() : '—'}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`rounded-full px-2.5 py-1 text-xs font-semibold ${
                        STATUS_BADGE[order.orderStatus] || 'bg-slate-100 text-slate-700'
                      }`}
                    >
                      {order.orderStatus}
                    </span>
                    <span className="rounded-full bg-slate-100 dark:bg-slate-800 px-2.5 py-1 text-xs font-semibold">
                      Payment: {order.paymentStatus}
                    </span>
                  </div>
                </div>

                {/* Order Items */}
                <div className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {(order.items || []).map((item) => (
                    <div key={item.productId} className="py-2 flex justify-between">
                      <span>
                        {item.productName} <span className="text-slate-400">× {item.quantity}</span>
                      </span>
                      <span className="font-medium">${Number(item.subtotal).toFixed(2)}</span>
                    </div>
                  ))}
                </div>

                <div className="flex flex-wrap items-center justify-between gap-4 pt-2 border-t border-slate-100 dark:border-slate-800">
                  <div className="text-sm space-y-0.5">
                    <p className="text-slate-500 text-xs">
                      Ship to: <span className="text-slate-700 dark:text-slate-300">{order.shippingAddress}</span>
                    </p>
                    {order.couponCode && (
                      <p className="text-xs text-emerald-600 dark:text-emerald-400">
                        Coupon {order.couponCode}: -${Number(order.discountAmount || 0).toFixed(2)}
                      </p>
                    )}
                    <p className="text-base font-bold">
                      Total: ${Number(order.totalAmount).toFixed(2)}
                    </p>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    {canPay && (
                      <button
                        onClick={() => setPayOrder(order)}
                        className="btn-primary py-2 px-3.5 text-xs"
                      >
                        <CreditCard className="h-4 w-4" />
                        Pay Now
                      </button>
                    )}
                    {(order.paymentStatus === 'PAID' ||
                      (order.orderStatus !== 'PENDING' && order.orderStatus !== 'CANCELLED')) && (
                      <button
                        onClick={() => handleViewReceipt(order.id)}
                        className="btn-secondary py-2 px-3.5 text-xs"
                      >
                        <Receipt className="h-4 w-4" />
                        Payment Receipt
                      </button>
                    )}
                    {canCancel && (
                      <button
                        onClick={() => handleCancelOrder(order.id)}
                        className="btn-secondary text-rose-600 py-2 px-3.5 text-xs"
                      >
                        <XCircle className="h-4 w-4" />
                        Cancel Order
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}

          {pageInfo.totalPages > 1 && (
            <div className="flex items-center justify-center gap-3 pt-4">
              <button
                disabled={pageInfo.page <= 0}
                onClick={() => loadOrders(pageInfo.page - 1)}
                className="btn-secondary py-2 px-3"
              >
                <ChevronLeft className="h-4 w-4" /> Prev
              </button>
              <span className="text-sm">
                Page {pageInfo.page + 1} of {pageInfo.totalPages}
              </span>
              <button
                disabled={pageInfo.page + 1 >= pageInfo.totalPages}
                onClick={() => loadOrders(pageInfo.page + 1)}
                className="btn-secondary py-2 px-3"
              >
                Next <ChevronRight className="h-4 w-4" />
              </button>
            </div>
          )}
        </div>
      )}

      {/* Pay Order Modal */}
      {payOrder && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
          <form onSubmit={handlePaySubmit} className="card w-full max-w-md p-6 space-y-4">
            <h2 className="text-lg font-bold">Complete Payment</h2>
            <p className="text-sm text-slate-500">
              Order <span className="font-mono">{payOrder.orderNumber}</span> · Amount:{' '}
              <strong>${Number(payOrder.totalAmount).toFixed(2)}</strong>
            </p>

            <div>
              <label className="block text-sm font-medium mb-1.5">Payment Method</label>
              <select
                value={paymentMethod}
                onChange={(e) => setPaymentMethod(e.target.value)}
                className="input-field"
              >
                <option value="CARD">Credit / Debit Card (CARD)</option>
                <option value="UPI">UPI Transfer (UPI)</option>
                <option value="COD">Cash on Delivery (COD)</option>
              </select>
            </div>

            <div>
              <label className="block text-sm font-medium mb-1.5">
                Transaction Reference (optional)
              </label>
              <input
                type="text"
                value={transactionId}
                onChange={(e) => setTransactionId(e.target.value)}
                placeholder="Auto-generated if left blank"
                className="input-field"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setPayOrder(null)} className="btn-secondary">
                Cancel
              </button>
              <button type="submit" disabled={paying} className="btn-primary">
                {paying ? 'Processing...' : `Pay $${Number(payOrder.totalAmount).toFixed(2)}`}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Receipt Modal */}
      {receipt && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
          <div className="card w-full max-w-md p-6 space-y-4">
            <h2 className="text-lg font-bold">Payment Receipt</h2>
            <div className="space-y-2 text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">Order</span>
                <span className="font-mono text-xs">{receipt.orderNumber}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Transaction ID</span>
                <span className="font-mono text-xs">{receipt.transactionId}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Method</span>
                <span>{receipt.paymentMethod}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Status</span>
                <span className="font-semibold text-emerald-600">{receipt.paymentStatus}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Amount Paid</span>
                <span className="font-bold">${Number(receipt.amount).toFixed(2)}</span>
              </div>
            </div>
            <button onClick={() => setReceipt(null)} className="btn-primary w-full">
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
