import { useCallback, useEffect, useState } from 'react';
import { Search, SlidersHorizontal, Sparkles, Tag, ChevronLeft, ChevronRight } from 'lucide-react';
import { cartApi, categoryApi, productApi, wishlistApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import ProductCard from '../components/ProductCard';
import { addGuestItem } from '../utils/guestCart';
import { toggleGuestWishlistItem } from '../utils/guestWishlist';

export default function HomePage() {
  const { isAuthenticated, wishlistIds, refreshCounts } = useAuth();
  const toast = useToast();

  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 1, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);

  // Filters & sorting
  const [selectedCategory, setSelectedCategory] = useState(null);
  const [searchName, setSearchName] = useState('');
  const [minPrice, setMinPrice] = useState('');
  const [maxPrice, setMaxPrice] = useState('');
  const [sortBy, setSortBy] = useState('id');
  const [sortDir, setSortDir] = useState('asc');
  const [isFiltering, setIsFiltering] = useState(false);

  const loadCatalog = useCallback(
    async (page = 0) => {
      setLoading(true);
      try {
        const hasSearch =
          searchName.trim() || selectedCategory || minPrice !== '' || maxPrice !== '';

        if (hasSearch) {
          setIsFiltering(true);
          const list = await productApi.search({
            name: searchName.trim() || null,
            categoryId: selectedCategory,
            minPrice: minPrice !== '' ? Number(minPrice) : null,
            maxPrice: maxPrice !== '' ? Number(maxPrice) : null,
            active: true,
            sortBy,
            sortDir,
          });
          setProducts(list || []);
          setPageInfo({ page: 0, totalPages: 1, totalElements: (list || []).length });
        } else {
          setIsFiltering(false);
          const data = await productApi.getAll({ page, size: 12, sortBy, sortDir });
          setProducts(data.content || []);
          setPageInfo({
            page: data.number ?? 0,
            totalPages: Math.max(1, data.totalPages ?? 1),
            totalElements: data.totalElements ?? 0,
          });
        }
      } catch (err) {
        toast.error(extractErrorMessage(err));
      } finally {
        setLoading(false);
      }
    },
    [searchName, selectedCategory, minPrice, maxPrice, sortBy, sortDir, toast]
  );

  useEffect(() => {
    categoryApi
      .getAll()
      .then((data) => setCategories(data || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    loadCatalog(0);
  }, [selectedCategory, sortBy, sortDir]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    loadCatalog(0);
  };

  const handleResetFilters = () => {
    setSearchName('');
    setSelectedCategory(null);
    setMinPrice('');
    setMaxPrice('');
    setSortBy('id');
    setSortDir('asc');
  };

  const handleAddToCart = async (productId) => {
    if (!isAuthenticated) {
      const target = products.find((p) => p.id === productId);
      if (!target) return;
      try {
        addGuestItem(target, 1);
        await refreshCounts();
        toast.success('Added to cart');
      } catch (err) {
        toast.error(err.message || 'Could not add item');
      }
      return;
    }
    setBusyId(productId);
    try {
      await cartApi.add({ productId, quantity: 1 });
      await refreshCounts();
      toast.success('Added to cart');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  const handleToggleWishlist = async (productId) => {
    if (!isAuthenticated) {
      const target = products.find((p) => p.id === productId);
      if (!target) return;
      const { added } = toggleGuestWishlistItem(target);
      await refreshCounts();
      toast[added ? 'success' : 'info'](added ? 'Saved to wishlist' : 'Removed from wishlist');
      return;
    }
    try {
      if (wishlistIds.includes(productId)) {
        await wishlistApi.remove(productId);
        toast.info('Removed from wishlist');
      } else {
        await wishlistApi.add(productId);
        toast.success('Saved to wishlist');
      }
      await refreshCounts();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8 space-y-8">
      {/* Hero Banner */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-indigo-600 via-indigo-700 to-slate-900 p-8 sm:p-10 text-white shadow-lg">
        <div className="max-w-2xl space-y-4">
          <div className="inline-flex items-center gap-2 rounded-full bg-white/15 px-3 py-1 text-xs font-semibold backdrop-blur">
            <Sparkles className="h-3.5 w-3.5 text-amber-300" />
            Season Sale · Free Express Shipping on Orders $100+
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight">
            Everyday tech, audio, workspace gear, and modern essentials.
          </h1>
          <p className="text-sm sm:text-base text-indigo-100">
            Explore verified products across 6 departments, apply instant promo codes at checkout, and track every shipment in real time.
          </p>
          <div className="flex flex-wrap items-center gap-3 pt-1">
            <span className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-3 py-1.5 text-xs font-medium border border-white/20">
              <Tag className="h-3.5 w-3.5 text-amber-300" />
              Code <strong>WELCOME10</strong> (10% off $50+)
            </span>
            <span className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-3 py-1.5 text-xs font-medium border border-white/20">
              <Tag className="h-3.5 w-3.5 text-emerald-300" />
              Code <strong>FESTIVE15</strong> (15% off $150+)
            </span>
            <span className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-3 py-1.5 text-xs font-medium border border-white/20">
              <Tag className="h-3.5 w-3.5 text-sky-300" />
              Code <strong>FLAT20</strong> ($20 off $100+)
            </span>
          </div>
        </div>
      </section>

      {/* Search & Filter Bar */}
      <section className="card p-4 sm:p-5 space-y-4">
        <form onSubmit={handleSearchSubmit} className="grid grid-cols-1 gap-3 md:grid-cols-12">
          <div className="relative md:col-span-5">
            <Search className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={searchName}
              onChange={(e) => setSearchName(e.target.value)}
              placeholder="Search products by name..."
              className="input-field pl-10"
            />
          </div>

          <div className="md:col-span-2">
            <input
              type="number"
              min="0"
              step="0.01"
              value={minPrice}
              onChange={(e) => setMinPrice(e.target.value)}
              placeholder="Min $"
              className="input-field"
            />
          </div>

          <div className="md:col-span-2">
            <input
              type="number"
              min="0"
              step="0.01"
              value={maxPrice}
              onChange={(e) => setMaxPrice(e.target.value)}
              placeholder="Max $"
              className="input-field"
            />
          </div>

          <div className="flex gap-2 md:col-span-3">
            <button type="submit" className="btn-primary flex-1">
              <SlidersHorizontal className="h-4 w-4" />
              Filter
            </button>
            <button type="button" onClick={handleResetFilters} className="btn-secondary">
              Reset
            </button>
          </div>
        </form>

        <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
          {/* Category Pills */}
          <div className="flex flex-wrap items-center gap-2">
            <button
              onClick={() => setSelectedCategory(null)}
              className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                selectedCategory === null
                  ? 'bg-indigo-600 text-white'
                  : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
              }`}
            >
              All Categories
            </button>
            {categories.map((cat) => (
              <button
                key={cat.id}
                onClick={() => setSelectedCategory(cat.id)}
                className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                  selectedCategory === cat.id
                    ? 'bg-indigo-600 text-white'
                    : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
                }`}
              >
                {cat.name}
              </button>
            ))}
          </div>

          {/* Sort */}
          <div className="flex items-center gap-2 text-xs">
            <span className="text-slate-500">Sort:</span>
            <select
              value={`${sortBy}:${sortDir}`}
              onChange={(e) => {
                const [sb, sd] = e.target.value.split(':');
                setSortBy(sb);
                setSortDir(sd);
              }}
              className="input-field py-1.5 w-auto"
            >
              <option value="id:asc">Featured</option>
              <option value="price:asc">Price: Low to High</option>
              <option value="price:desc">Price: High to Low</option>
              <option value="name:asc">Name: A to Z</option>
            </select>
          </div>
        </div>
      </section>

      {/* Product Grid */}
      <section>
        {loading ? (
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {[...Array(8)].map((_, i) => (
              <div key={i} className="card h-80 animate-pulse bg-slate-100 dark:bg-slate-900" />
            ))}
          </div>
        ) : products.length === 0 ? (
          <div className="card py-16 text-center space-y-3">
            <p className="text-lg font-semibold text-slate-700 dark:text-slate-200">
              No products matched your filters
            </p>
            <p className="text-sm text-slate-500">
              Try clearing your search or choosing another category.
            </p>
            <button onClick={handleResetFilters} className="btn-secondary">
              Show all products
            </button>
          </div>
        ) : (
          <>
            <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {products.map((product) => (
                <ProductCard
                  key={product.id}
                  product={product}
                  inWishlist={wishlistIds.includes(product.id)}
                  onAddToCart={handleAddToCart}
                  onToggleWishlist={handleToggleWishlist}
                  busyId={busyId}
                />
              ))}
            </div>

            {!isFiltering && pageInfo.totalPages > 1 && (
              <div className="mt-8 flex items-center justify-center gap-3">
                <button
                  disabled={pageInfo.page <= 0}
                  onClick={() => loadCatalog(pageInfo.page - 1)}
                  className="btn-secondary py-2 px-3"
                >
                  <ChevronLeft className="h-4 w-4" />
                  Prev
                </button>
                <span className="text-sm font-medium text-slate-600 dark:text-slate-300">
                  Page {pageInfo.page + 1} of {pageInfo.totalPages}
                </span>
                <button
                  disabled={pageInfo.page + 1 >= pageInfo.totalPages}
                  onClick={() => loadCatalog(pageInfo.page + 1)}
                  className="btn-secondary py-2 px-3"
                >
                  Next
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>
            )}
          </>
        )}
      </section>
    </div>
  );
}
