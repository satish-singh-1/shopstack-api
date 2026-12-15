import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Minus, Plus, ShoppingBag, Tag, Trash2, ArrowRight, Package } from 'lucide-react';
import { cartApi, couponApi, orderApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import {
  buildGuestCartResponse,
  clearGuestCart,
  removeGuestItem,
  updateGuestItemQty,
} from '../utils/guestCart';

const DRAFT_KEY = 'shopstack_checkout_draft';

export default function CartPage() {
  const { user, isAuthenticated, refreshCounts, reloadProfile } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [cart, setCart] = useState({ items: [], totalAmount: 0, totalItems: 0 });
  const [loading, setLoading] = useState(true);
  const [shippingAddress, setShippingAddress] = useState(() => {
    try {
      const draft = JSON.parse(sessionStorage.getItem(DRAFT_KEY) || '{}');
      return draft.shippingAddress || '';
    } catch {
      return '';
    }
  });
  const [couponCode, setCouponCode] = useState(() => {
    try {
      const draft = JSON.parse(sessionStorage.getItem(DRAFT_KEY) || '{}');
      return draft.couponCode || '';
    } catch {
      return '';
    }
  });
  const [appliedCoupon, setAppliedCoupon] = useState(null);
  const [placing, setPlacing] = useState(false);
  const [checkoutKey] = useState(() =>
    typeof crypto !== 'undefined' && crypto.randomUUID ? crypto.randomUUID() : `idem-${Date.now()}`
  );

  useEffect(() => {
    if (!shippingAddress && user?.defaultAddress) {
      setShippingAddress(user.defaultAddress);
    }
  }, [user, shippingAddress]);

  const loadCart = useCallback(async () => {
    setLoading(true);
    if (!isAuthenticated) {
      setCart(buildGuestCartResponse());
      setLoading(false);
      return;
    }
    try {
      const data = await cartApi.get();
      setCart(data);
    } catch (err) {
      if (err?.response?.status === 404) {
        setCart({ items: [], totalAmount: 0, totalItems: 0 });
      } else {
        toast.error(extractErrorMessage(err));
      }
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, toast]);

  useEffect(() => {
    loadCart();
  }, [loadCart]);

  const handleQtyChange = async (productId, newQty) => {
    if (!isAuthenticated) {
      setCart(updateGuestItemQty(productId, newQty));
      setAppliedCoupon(null);
      await refreshCounts();
      return;
    }
    try {
      const updated = await cartApi.updateQuantity(productId, newQty);
      setCart(updated);
      setAppliedCoupon(null);
      await refreshCounts();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleRemove = async (productId) => {
    if (!isAuthenticated) {
      setCart(removeGuestItem(productId));
      setAppliedCoupon(null);
      await refreshCounts();
      toast.info('Item removed');
      return;
    }
    try {
      await cartApi.removeItem(productId);
      setAppliedCoupon(null);
      await loadCart();
      await refreshCounts();
      toast.info('Item removed');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleClear = async () => {
    if (!isAuthenticated) {
      setCart(clearGuestCart());
      setAppliedCoupon(null);
      await refreshCounts();
      toast.info('Cart cleared');
      return;
    }
    try {
      await cartApi.clear();
      setAppliedCoupon(null);
      setCart({ items: [], totalAmount: 0, totalItems: 0 });
      await refreshCounts();
      toast.info('Cart cleared');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleApplyCoupon = async () => {
    if (!couponCode.trim()) return;
    try {
      const result = await couponApi.validate(couponCode.trim(), cart.totalAmount);
      setAppliedCoupon(result);
      toast.success(`Coupon ${result.code} applied! Saved $${Number(result.discountAmount).toFixed(2)}`);
    } catch (err) {
      setAppliedCoupon(null);
      toast.error(extractErrorMessage(err));
    }
  };

  const handleCheckout = async (e) => {
    e.preventDefault();
    if (!isAuthenticated) {
      sessionStorage.setItem(
        DRAFT_KEY,
        JSON.stringify({ shippingAddress, couponCode: couponCode.trim() })
      );
      sessionStorage.setItem('shopstack_post_login_redirect', '/cart');
      toast.info('Please sign in to place your order');
      navigate('/login', { state: { from: { pathname: '/cart' } } });
      return;
    }
    if (!shippingAddress.trim()) {
      toast.error('Please enter your shipping address');
      return;
    }
    setPlacing(true);
    try {
      const order = await orderApi.create(
        {
          shippingAddress,
          couponCode: appliedCoupon ? appliedCoupon.code : couponCode.trim() || null,
        },
        checkoutKey
      );
      sessionStorage.removeItem(DRAFT_KEY);
      await Promise.all([refreshCounts(), reloadProfile()]);
      toast.success(`Order ${order.orderNumber} placed!`);
      navigate(`/orders?pay=${order.id}`);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setPlacing(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-10">
        <div className="card h-64 animate-pulse" />
      </div>
    );
  }

  const items = cart.items || [];
  const subtotal = Number(cart.totalAmount || 0);
  const discount = appliedCoupon ? Number(appliedCoupon.discountAmount || 0) : 0;
  const finalTotal = Math.max(0, subtotal - discount);

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">Shopping Cart ({cart.totalItems || 0})</h1>
        {items.length > 0 && (
          <button onClick={handleClear} className="btn-secondary text-rose-600 py-1.5 px-3 text-xs">
            <Trash2 className="h-3.5 w-3.5" />
            Clear Cart
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <div className="card py-16 text-center space-y-4">
          <ShoppingBag className="mx-auto h-12 w-12 text-slate-400" />
          <p className="text-lg font-semibold">Your cart is empty</p>
          <p className="text-sm text-slate-500">Explore our catalog to add products.</p>
          <Link to="/" className="btn-primary">
            Browse Storefront
          </Link>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
          {/* Items List */}
          <div className="lg:col-span-2 space-y-4">
            {items.map((item) => (
              <div key={item.productId} className="card p-4 flex flex-col sm:flex-row sm:items-center gap-4">
                <div className="h-20 w-20 shrink-0 overflow-hidden rounded-xl bg-slate-100 dark:bg-slate-800">
                  {item.imageUrl ? (
                    <img
                      src={item.imageUrl}
                      alt={item.productName}
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="flex h-full items-center justify-center text-slate-400">
                      <Package className="h-8 w-8" />
                    </div>
                  )}
                </div>

                <div className="flex-1 min-w-0">
                  <Link
                    to={`/products/${item.productId}`}
                    className="font-semibold text-slate-900 dark:text-white hover:text-indigo-600 truncate block"
                  >
                    {item.productName}
                  </Link>
                  <p className="text-sm text-slate-500">${Number(item.price).toFixed(2)} each</p>
                </div>

                <div className="flex items-center gap-3">
                  <div className="flex items-center rounded-xl border border-slate-200 dark:border-slate-700">
                    <button
                      onClick={() => handleQtyChange(item.productId, item.quantity - 1)}
                      className="p-2 hover:bg-slate-100 dark:hover:bg-slate-800 rounded-l-xl"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <span className="px-3 text-sm font-semibold">{item.quantity}</span>
                    <button
                      onClick={() => handleQtyChange(item.productId, item.quantity + 1)}
                      className="p-2 hover:bg-slate-100 dark:hover:bg-slate-800 rounded-r-xl"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <div className="w-20 text-right font-bold">
                    ${Number(item.totalPrice).toFixed(2)}
                  </div>

                  <button
                    onClick={() => handleRemove(item.productId)}
                    className="p-2 text-slate-400 hover:text-rose-600"
                    title="Remove item"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          {/* Checkout Box */}
          <form onSubmit={handleCheckout} className="card p-6 h-fit space-y-5">
            <h2 className="text-lg font-bold">Order Summary</h2>

            {/* Coupon */}
            <div className="space-y-2">
              <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Promo Code
              </label>
              <div className="flex gap-2">
                <div className="relative flex-1">
                  <Tag className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
                  <input
                    type="text"
                    value={couponCode}
                    onChange={(e) => {
                      setCouponCode(e.target.value);
                      setAppliedCoupon(null);
                    }}
                    placeholder="WELCOME10, FLAT20, or FESTIVE15"
                    className="input-field pl-9 uppercase"
                  />
                </div>
                <button type="button" onClick={handleApplyCoupon} className="btn-secondary">
                  Apply
                </button>
              </div>
            </div>

            {/* Totals */}
            <div className="space-y-2 border-y border-slate-100 dark:border-slate-800 py-4 text-sm">
              <div className="flex justify-between text-slate-600 dark:text-slate-300">
                <span>Subtotal</span>
                <span>${subtotal.toFixed(2)}</span>
              </div>
              {appliedCoupon && (
                <div className="flex justify-between text-emerald-600 dark:text-emerald-400 font-medium">
                  <span>Discount ({appliedCoupon.code})</span>
                  <span>-${discount.toFixed(2)}</span>
                </div>
              )}
              <div className="flex justify-between text-base font-bold pt-1">
                <span>Total</span>
                <span>${finalTotal.toFixed(2)}</span>
              </div>
            </div>

            {/* Shipping */}
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 mb-1.5">
                Shipping Address
              </label>
              <textarea
                rows={3}
                required={isAuthenticated}
                value={shippingAddress}
                onChange={(e) => setShippingAddress(e.target.value)}
                placeholder="House/Flat No, Street, City, Postal Code"
                className="input-field"
              />
            </div>

            <button type="submit" disabled={placing} className="btn-primary w-full py-3">
              {placing ? 'Placing Order...' : 'Place Order'}
              <ArrowRight className="h-4 w-4" />
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
