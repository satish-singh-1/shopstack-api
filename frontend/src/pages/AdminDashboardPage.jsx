import { useCallback, useEffect, useState } from 'react';
import {
  LayoutDashboard,
  Package,
  FolderTree,
  TicketPercent,
  ClipboardList,
  CreditCard,
  Plus,
  Trash2,
  Pencil,
  Users,
  DollarSign,
  Clock,
  CheckCircle2,
} from 'lucide-react';
import {
  adminApi,
  categoryApi,
  couponApi,
  orderApi,
  paymentApi,
  productApi,
  userApi,
} from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const TABS = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'products', label: 'Products', icon: Package },
  { id: 'categories', label: 'Categories', icon: FolderTree },
  { id: 'coupons', label: 'Coupons', icon: TicketPercent },
  { id: 'orders', label: 'Orders', icon: ClipboardList },
  { id: 'payments', label: 'Payments', icon: CreditCard },
  { id: 'users', label: 'Users & Access', icon: Users },
];

const ORDER_STATUSES = ['PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED'];

export default function AdminDashboardPage() {
  const { user: currentUser } = useAuth();
  const toast = useToast();
  const [tab, setTab] = useState('overview');

  const [stats, setStats] = useState(null);
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [coupons, setCoupons] = useState([]);
  const [orders, setOrders] = useState([]);
  const [payments, setPayments] = useState([]);
  const [users, setUsers] = useState([]);

  // Product Form State
  const [editingProductId, setEditingProductId] = useState(null);
  const [prodForm, setProdForm] = useState({
    name: '',
    description: '',
    price: '',
    stock: '',
    imageUrl: '',
    categoryId: '',
  });

  // Category Form State
  const [editingCategoryId, setEditingCategoryId] = useState(null);
  const [catForm, setCatForm] = useState({ name: '', description: '' });

  // Coupon Form State
  const [couponForm, setCouponForm] = useState({
    code: '',
    discountType: 'PERCENTAGE',
    discountValue: '',
    minOrderAmount: '',
    maxDiscountAmount: '',
    usageLimit: '',
  });

  const loadAll = useCallback(async () => {
    try {
      const [dash, prods, cats, coups, ords, pays, userList] = await Promise.all([
        adminApi.getDashboard(),
        productApi.getAll({ page: 0, size: 50, sortBy: 'id', sortDir: 'desc' }),
        categoryApi.getAll(),
        couponApi.getAll(),
        orderApi.getAll({ page: 0, size: 30 }),
        paymentApi.getAll(),
        userApi.getAll(),
      ]);
      setStats(dash);
      setProducts(prods.content || []);
      setCategories(cats || []);
      setCoupons(coups || []);
      setOrders(ords.content || []);
      setPayments(pays || []);
      setUsers(userList || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  }, [toast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  // Product Handlers
  const handleSaveProduct = async (e) => {
    e.preventDefault();
    const payload = {
      ...prodForm,
      price: Number(prodForm.price),
      stock: Number(prodForm.stock),
      categoryId: Number(prodForm.categoryId),
    };
    try {
      if (editingProductId) {
        await productApi.update(editingProductId, payload);
        toast.success('Product updated');
      } else {
        await productApi.create(payload);
        toast.success('Product created');
      }
      setEditingProductId(null);
      setProdForm({ name: '', description: '', price: '', stock: '', imageUrl: '', categoryId: '' });
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const startEditProduct = (p) => {
    setEditingProductId(p.id);
    setProdForm({
      name: p.name,
      description: p.description || '',
      price: p.price,
      stock: p.stock,
      imageUrl: p.imageUrl || '',
      categoryId: p.categoryId,
    });
  };

  const handleDeleteProduct = async (id) => {
    try {
      await productApi.remove(id);
      toast.info('Product deleted');
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  // Category Handlers
  const handleSaveCategory = async (e) => {
    e.preventDefault();
    try {
      if (editingCategoryId) {
        await categoryApi.update(editingCategoryId, catForm);
        toast.success('Category updated');
      } else {
        await categoryApi.create(catForm);
        toast.success('Category created');
      }
      setEditingCategoryId(null);
      setCatForm({ name: '', description: '' });
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleDeleteCategory = async (id) => {
    try {
      await categoryApi.remove(id);
      toast.info('Category deleted');
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  // Coupon Handlers
  const handleCreateCoupon = async (e) => {
    e.preventDefault();
    const payload = {
      code: couponForm.code,
      discountType: couponForm.discountType,
      discountValue: Number(couponForm.discountValue),
      minOrderAmount: couponForm.minOrderAmount ? Number(couponForm.minOrderAmount) : null,
      maxDiscountAmount: couponForm.maxDiscountAmount ? Number(couponForm.maxDiscountAmount) : null,
      usageLimit: couponForm.usageLimit ? Number(couponForm.usageLimit) : null,
    };
    try {
      await couponApi.create(payload);
      toast.success('Coupon created');
      setCouponForm({
        code: '',
        discountType: 'PERCENTAGE',
        discountValue: '',
        minOrderAmount: '',
        maxDiscountAmount: '',
        usageLimit: '',
      });
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleDeleteCoupon = async (id) => {
    try {
      await couponApi.remove(id);
      toast.info('Coupon deleted');
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  // Order Status Handler
  const handleOrderStatusChange = async (orderId, newStatus) => {
    try {
      await orderApi.updateStatus(orderId, newStatus);
      toast.success(`Order status updated to ${newStatus}`);
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  // User Role & Status Handlers
  const handleUserRoleChange = async (userId, newRole) => {
    try {
      await userApi.updateRole(userId, newRole);
      toast.success('User role updated and active sessions invalidated');
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleToggleUserStatus = async (u) => {
    try {
      const nextActive = !u.active;
      await userApi.updateStatus(u.id, nextActive);
      toast.success(nextActive ? 'User account activated' : 'User account suspended');
      await loadAll();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Admin Dashboard</h1>
          <p className="text-sm text-slate-500">
            Manage catalog, coupons, customer orders, and revenue metrics
          </p>
        </div>
      </div>

      {/* Tab Bar */}
      <div className="flex flex-wrap gap-2 border-b border-slate-200 dark:border-slate-800 pb-3">
        {TABS.map((t) => {
          const Icon = t.icon;
          const active = tab === t.id;
          return (
            <button
              key={t.id}
              onClick={() => setTab(t.id)}
              className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold transition ${
                active
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
              }`}
            >
              <Icon className="h-4 w-4" />
              {t.label}
            </button>
          );
        })}
      </div>

      {/* OVERVIEW TAB */}
      {tab === 'overview' && stats && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard title="Total Revenue" value={`$${Number(stats.totalRevenue || 0).toFixed(2)}`} icon={DollarSign} accent="text-emerald-600" />
          <StatCard title="Total Orders" value={stats.totalOrders} icon={ClipboardList} accent="text-indigo-600" />
          <StatCard title="Pending Orders" value={stats.pendingOrders} icon={Clock} accent="text-amber-600" />
          <StatCard title="Delivered Orders" value={stats.deliveredOrders} icon={CheckCircle2} accent="text-emerald-600" />
          <StatCard title="Total Products" value={stats.totalProducts} icon={Package} accent="text-sky-600" />
          <StatCard title="Categories" value={stats.totalCategories} icon={FolderTree} accent="text-purple-600" />
          <StatCard title="Registered Users" value={stats.totalUsers} icon={Users} accent="text-indigo-600" />
        </div>
      )}

      {/* PRODUCTS TAB */}
      {tab === 'products' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <form onSubmit={handleSaveProduct} className="card p-5 h-fit space-y-3">
            <h2 className="font-bold text-base">
              {editingProductId ? 'Edit Product' : 'Add New Product'}
            </h2>
            <input
              required
              placeholder="Product name"
              value={prodForm.name}
              onChange={(e) => setProdForm({ ...prodForm, name: e.target.value })}
              className="input-field"
            />
            <textarea
              rows={2}
              placeholder="Description"
              value={prodForm.description}
              onChange={(e) => setProdForm({ ...prodForm, description: e.target.value })}
              className="input-field"
            />
            <div className="grid grid-cols-2 gap-2">
              <input
                required
                type="number"
                step="0.01"
                min="0.01"
                placeholder="Price"
                value={prodForm.price}
                onChange={(e) => setProdForm({ ...prodForm, price: e.target.value })}
                className="input-field"
              />
              <input
                required
                type="number"
                min="0"
                placeholder="Stock"
                value={prodForm.stock}
                onChange={(e) => setProdForm({ ...prodForm, stock: e.target.value })}
                className="input-field"
              />
            </div>
            <select
              required
              value={prodForm.categoryId}
              onChange={(e) => setProdForm({ ...prodForm, categoryId: e.target.value })}
              className="input-field"
            >
              <option value="">Select Category</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            <input
              placeholder="Image URL (optional)"
              value={prodForm.imageUrl}
              onChange={(e) => setProdForm({ ...prodForm, imageUrl: e.target.value })}
              className="input-field"
            />
            <div className="flex gap-2">
              <button type="submit" className="btn-primary flex-1">
                <Plus className="h-4 w-4" />
                {editingProductId ? 'Update' : 'Create'}
              </button>
              {editingProductId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingProductId(null);
                    setProdForm({ name: '', description: '', price: '', stock: '', imageUrl: '', categoryId: '' });
                  }}
                  className="btn-secondary"
                >
                  Cancel
                </button>
              )}
            </div>
          </form>

          <div className="lg:col-span-2 card overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
                <tr>
                  <th className="p-3.5">Product</th>
                  <th className="p-3.5">Category</th>
                  <th className="p-3.5">Price</th>
                  <th className="p-3.5">Stock</th>
                  <th className="p-3.5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {products.map((p) => (
                  <tr key={p.id}>
                    <td className="p-3.5 font-medium">{p.name}</td>
                    <td className="p-3.5 text-slate-500">{p.categoryName}</td>
                    <td className="p-3.5">${Number(p.price).toFixed(2)}</td>
                    <td className="p-3.5">{p.stock}</td>
                    <td className="p-3.5 text-right space-x-2">
                      <button
                        onClick={() => startEditProduct(p)}
                        className="text-indigo-600 hover:underline inline-flex items-center"
                      >
                        <Pencil className="h-4 w-4" />
                      </button>
                      <button
                        onClick={() => handleDeleteProduct(p.id)}
                        className="text-rose-600 hover:underline inline-flex items-center"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* CATEGORIES TAB */}
      {tab === 'categories' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <form onSubmit={handleSaveCategory} className="card p-5 h-fit space-y-3">
            <h2 className="font-bold text-base">
              {editingCategoryId ? 'Edit Category' : 'Add Category'}
            </h2>
            <input
              required
              placeholder="Category name"
              value={catForm.name}
              onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
              className="input-field"
            />
            <textarea
              rows={2}
              placeholder="Description"
              value={catForm.description}
              onChange={(e) => setCatForm({ ...catForm, description: e.target.value })}
              className="input-field"
            />
            <div className="flex gap-2">
              <button type="submit" className="btn-primary flex-1">
                {editingCategoryId ? 'Update' : 'Create'}
              </button>
              {editingCategoryId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingCategoryId(null);
                    setCatForm({ name: '', description: '' });
                  }}
                  className="btn-secondary"
                >
                  Cancel
                </button>
              )}
            </div>
          </form>

          <div className="lg:col-span-2 card overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
                <tr>
                  <th className="p-3.5">Name</th>
                  <th className="p-3.5">Description</th>
                  <th className="p-3.5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {categories.map((c) => (
                  <tr key={c.id}>
                    <td className="p-3.5 font-medium">{c.name}</td>
                    <td className="p-3.5 text-slate-500">{c.description}</td>
                    <td className="p-3.5 text-right space-x-2">
                      <button
                        onClick={() => {
                          setEditingCategoryId(c.id);
                          setCatForm({ name: c.name, description: c.description || '' });
                        }}
                        className="text-indigo-600"
                      >
                        <Pencil className="h-4 w-4 inline" />
                      </button>
                      <button onClick={() => handleDeleteCategory(c.id)} className="text-rose-600">
                        <Trash2 className="h-4 w-4 inline" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* COUPONS TAB */}
      {tab === 'coupons' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <form onSubmit={handleCreateCoupon} className="card p-5 h-fit space-y-3">
            <h2 className="font-bold text-base">Create Coupon</h2>
            <input
              required
              placeholder="Code (e.g. SAVE15)"
              value={couponForm.code}
              onChange={(e) => setCouponForm({ ...couponForm, code: e.target.value })}
              className="input-field uppercase"
            />
            <select
              value={couponForm.discountType}
              onChange={(e) => setCouponForm({ ...couponForm, discountType: e.target.value })}
              className="input-field"
            >
              <option value="PERCENTAGE">PERCENTAGE (%)</option>
              <option value="FIXED_AMOUNT">FIXED_AMOUNT ($)</option>
            </select>
            <input
              required
              type="number"
              step="0.01"
              min="0.01"
              placeholder="Discount value"
              value={couponForm.discountValue}
              onChange={(e) => setCouponForm({ ...couponForm, discountValue: e.target.value })}
              className="input-field"
            />
            <div className="grid grid-cols-2 gap-2">
              <input
                type="number"
                step="0.01"
                min="0"
                placeholder="Min order $"
                value={couponForm.minOrderAmount}
                onChange={(e) => setCouponForm({ ...couponForm, minOrderAmount: e.target.value })}
                className="input-field"
              />
              <input
                type="number"
                step="0.01"
                min="0.01"
                placeholder="Max cap $"
                value={couponForm.maxDiscountAmount}
                onChange={(e) => setCouponForm({ ...couponForm, maxDiscountAmount: e.target.value })}
                className="input-field"
              />
            </div>
            <input
              type="number"
              min="1"
              placeholder="Usage limit (optional)"
              value={couponForm.usageLimit}
              onChange={(e) => setCouponForm({ ...couponForm, usageLimit: e.target.value })}
              className="input-field"
            />
            <button type="submit" className="btn-primary w-full">
              Create Coupon
            </button>
          </form>

          <div className="lg:col-span-2 card overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
                <tr>
                  <th className="p-3.5">Code</th>
                  <th className="p-3.5">Type</th>
                  <th className="p-3.5">Value</th>
                  <th className="p-3.5">Used / Limit</th>
                  <th className="p-3.5 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {coupons.map((cp) => (
                  <tr key={cp.id}>
                    <td className="p-3.5 font-mono font-bold">{cp.code}</td>
                    <td className="p-3.5">{cp.discountType}</td>
                    <td className="p-3.5">
                      {cp.discountType === 'PERCENTAGE'
                        ? `${cp.discountValue}%`
                        : `$${Number(cp.discountValue).toFixed(2)}`}
                    </td>
                    <td className="p-3.5">
                      {cp.usedCount} / {cp.usageLimit ?? '∞'}
                    </td>
                    <td className="p-3.5 text-right">
                      <button onClick={() => handleDeleteCoupon(cp.id)} className="text-rose-600">
                        <Trash2 className="h-4 w-4 inline" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* ORDERS TAB */}
      {tab === 'orders' && (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
              <tr>
                <th className="p-3.5">Order #</th>
                <th className="p-3.5">Total</th>
                <th className="p-3.5">Payment</th>
                <th className="p-3.5">Status</th>
                <th className="p-3.5">Update Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {orders.map((o) => (
                <tr key={o.id}>
                  <td className="p-3.5 font-mono text-xs">{o.orderNumber}</td>
                  <td className="p-3.5 font-semibold">${Number(o.totalAmount).toFixed(2)}</td>
                  <td className="p-3.5">{o.paymentStatus}</td>
                  <td className="p-3.5 font-medium">{o.orderStatus}</td>
                  <td className="p-3.5">
                    <select
                      value={o.orderStatus}
                      disabled={o.orderStatus === 'DELIVERED' || o.orderStatus === 'CANCELLED'}
                      onChange={(e) => handleOrderStatusChange(o.id, e.target.value)}
                      className="input-field py-1.5 text-xs w-40"
                    >
                      {ORDER_STATUSES.map((st) => (
                        <option key={st} value={st}>
                          {st}
                        </option>
                      ))}
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* PAYMENTS TAB */}
      {tab === 'payments' && (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
              <tr>
                <th className="p-3.5">Transaction ID</th>
                <th className="p-3.5">Order #</th>
                <th className="p-3.5">Method</th>
                <th className="p-3.5">Amount</th>
                <th className="p-3.5">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {payments.map((pay) => (
                <tr key={pay.id}>
                  <td className="p-3.5 font-mono text-xs">{pay.transactionId}</td>
                  <td className="p-3.5 font-mono text-xs">{pay.orderNumber}</td>
                  <td className="p-3.5">{pay.paymentMethod}</td>
                  <td className="p-3.5 font-semibold">${Number(pay.amount).toFixed(2)}</td>
                  <td className="p-3.5 text-emerald-600 font-semibold">{pay.paymentStatus}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* USERS & ACCESS TAB */}
      {tab === 'users' && (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
              <tr>
                <th className="p-3.5">Name</th>
                <th className="p-3.5">Email</th>
                <th className="p-3.5">Verified</th>
                <th className="p-3.5">Role</th>
                <th className="p-3.5">Status</th>
                <th className="p-3.5 text-right">Access Control</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {users.map((u) => {
                const isSelf = currentUser?.id === u.id;
                return (
                  <tr key={u.id}>
                    <td className="p-3.5 font-medium">
                      {u.name} {isSelf && <span className="text-xs text-indigo-500">(You)</span>}
                    </td>
                    <td className="p-3.5 text-slate-500">{u.email}</td>
                    <td className="p-3.5">
                      <span
                        className={`rounded-full px-2 py-0.5 text-xs font-semibold ${
                          u.emailVerified
                            ? 'bg-emerald-50 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-300'
                            : 'bg-amber-50 dark:bg-amber-950 text-amber-700 dark:text-amber-300'
                        }`}
                      >
                        {u.emailVerified ? 'Verified' : 'Unverified'}
                      </span>
                    </td>
                    <td className="p-3.5">
                      <select
                        value={u.role}
                        disabled={isSelf}
                        onChange={(e) => handleUserRoleChange(u.id, e.target.value)}
                        className="input-field py-1 text-xs w-36"
                      >
                        <option value="ROLE_USER">ROLE_USER</option>
                        <option value="ROLE_ADMIN">ROLE_ADMIN</option>
                      </select>
                    </td>
                    <td className="p-3.5">
                      <span
                        className={`rounded-full px-2 py-0.5 text-xs font-semibold ${
                          u.active !== false
                            ? 'bg-emerald-50 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-300'
                            : 'bg-rose-50 dark:bg-rose-950 text-rose-700 dark:text-rose-300'
                        }`}
                      >
                        {u.active !== false ? 'Active' : 'Suspended'}
                      </span>
                    </td>
                    <td className="p-3.5 text-right">
                      <button
                        disabled={isSelf}
                        onClick={() => handleToggleUserStatus(u)}
                        className={`text-xs font-semibold px-3 py-1 rounded-lg transition disabled:opacity-40 ${
                          u.active !== false
                            ? 'text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40'
                            : 'text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/40'
                        }`}
                      >
                        {u.active !== false ? 'Suspend' : 'Activate'}
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function StatCard({ title, value, icon, accent }) {
  const IconComp = icon;
  return (
    <div className="card p-5 flex items-center justify-between">
      <div>
        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{title}</p>
        <p className="mt-1.5 text-2xl font-extrabold">{value}</p>
      </div>
      <div className={`rounded-2xl bg-slate-100 dark:bg-slate-800 p-3 ${accent}`}>
        <IconComp className="h-6 w-6" />
      </div>
    </div>
  );
}
