import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Heart, ShoppingCart, Star, Trash2, Package } from 'lucide-react';
import { cartApi, productApi, reviewApi, wishlistApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { addGuestItem } from '../utils/guestCart';
import { toggleGuestWishlistItem } from '../utils/guestWishlist';

export default function ProductDetailPage() {
  const { id } = useParams();
  const { user, isAuthenticated, isAdmin, wishlistIds, refreshCounts } = useAuth();
  const toast = useToast();

  const [product, setProduct] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [qty, setQty] = useState(1);
  const [loading, setLoading] = useState(true);
  const [adding, setAdding] = useState(false);

  // Review form
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [submittingReview, setSubmittingReview] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [prod, revs] = await Promise.all([
        productApi.getById(id),
        reviewApi.getByProduct(id),
      ]);
      setProduct(prod);
      setReviews(revs || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id, toast]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleAddToCart = async () => {
    if (!isAuthenticated) {
      try {
        addGuestItem(product, qty);
        await refreshCounts();
        toast.success('Added to cart');
      } catch (err) {
        toast.error(err.message || 'Could not add item');
      }
      return;
    }
    setAdding(true);
    try {
      await cartApi.add({ productId: Number(id), quantity: qty });
      await refreshCounts();
      toast.success('Added to cart');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setAdding(false);
    }
  };

  const handleToggleWishlist = async () => {
    if (!isAuthenticated) {
      if (!product) return;
      const { added } = toggleGuestWishlistItem(product);
      await refreshCounts();
      toast[added ? 'success' : 'info'](added ? 'Added to wishlist' : 'Removed from wishlist');
      return;
    }
    const numId = Number(id);
    try {
      if (wishlistIds.includes(numId)) {
        await wishlistApi.remove(numId);
        toast.info('Removed from wishlist');
      } else {
        await wishlistApi.add(numId);
        toast.success('Added to wishlist');
      }
      await refreshCounts();
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleSubmitReview = async (e) => {
    e.preventDefault();
    setSubmittingReview(true);
    try {
      await reviewApi.add({ productId: Number(id), rating, comment });
      toast.success('Review submitted');
      setComment('');
      setRating(5);
      const updated = await reviewApi.getByProduct(id);
      setReviews(updated || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setSubmittingReview(false);
    }
  };

  const handleDeleteReview = async (reviewId) => {
    try {
      await reviewApi.remove(reviewId);
      setReviews((prev) => prev.filter((r) => r.id !== reviewId));
      toast.success('Review deleted');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <div className="card h-96 animate-pulse" />
      </div>
    );
  }

  if (!product) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12 text-center space-y-4">
        <p className="text-lg font-semibold">Product not found</p>
        <Link to="/" className="btn-secondary">
          Back to storefront
        </Link>
      </div>
    );
  }

  const avgRating =
    reviews.length > 0
      ? (reviews.reduce((sum, r) => sum + r.rating, 0) / reviews.length).toFixed(1)
      : null;

  const inWishlist = wishlistIds.includes(product.id);
  const outOfStock = !product.active || product.stock <= 0;

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 space-y-10">
      <Link
        to="/"
        className="inline-flex items-center gap-2 text-sm font-medium text-slate-600 dark:text-slate-300 hover:text-indigo-600"
      >
        <ArrowLeft className="h-4 w-4" /> Back to products
      </Link>

      {/* Main Product Card */}
      <div className="card grid grid-cols-1 overflow-hidden md:grid-cols-2">
        <div className="aspect-square bg-slate-100 dark:bg-slate-800">
          {product.imageUrl ? (
            <img
              src={product.imageUrl}
              alt={product.name}
              className="h-full w-full object-cover"
            />
          ) : (
            <div className="flex h-full items-center justify-center text-slate-400">
              <Package className="h-20 w-20" />
            </div>
          )}
        </div>

        <div className="flex flex-col justify-between p-6 sm:p-8 space-y-6">
          <div className="space-y-4">
            <div className="flex items-center justify-between gap-2">
              <span className="rounded-full bg-indigo-50 dark:bg-indigo-950 px-3 py-1 text-xs font-semibold text-indigo-700 dark:text-indigo-300">
                {product.categoryName}
              </span>
              {avgRating && (
                <span className="inline-flex items-center gap-1 text-sm font-semibold text-amber-500">
                  <Star className="h-4 w-4 fill-current" />
                  {avgRating} ({reviews.length})
                </span>
              )}
            </div>

            <h1 className="text-2xl sm:text-3xl font-bold text-slate-900 dark:text-white">
              {product.name}
            </h1>

            <p className="text-3xl font-extrabold text-indigo-600 dark:text-indigo-400">
              ${Number(product.price).toFixed(2)}
            </p>

            <p className="text-sm leading-relaxed text-slate-600 dark:text-slate-300">
              {product.description}
            </p>

            <p className="text-sm font-medium">
              Availability:{' '}
              <span className={outOfStock ? 'text-rose-600' : 'text-emerald-600 dark:text-emerald-400'}>
                {outOfStock ? 'Out of stock' : `${product.stock} units available`}
              </span>
            </p>
          </div>

          <div className="space-y-4 pt-4 border-t border-slate-100 dark:border-slate-800">
            <div className="flex items-center gap-3">
              <label className="text-sm font-medium text-slate-600 dark:text-slate-300">Qty</label>
              <input
                type="number"
                min={1}
                max={Math.max(1, product.stock)}
                value={qty}
                onChange={(e) => setQty(Math.max(1, Number(e.target.value)))}
                className="input-field w-24"
                disabled={outOfStock}
              />
            </div>

            <div className="flex gap-3">
              <button
                onClick={handleAddToCart}
                disabled={outOfStock || adding}
                className="btn-primary flex-1 py-3"
              >
                <ShoppingCart className="h-5 w-5" />
                {adding ? 'Adding...' : 'Add to Cart'}
              </button>
              <button
                onClick={handleToggleWishlist}
                className={`btn-secondary px-4 ${
                  inWishlist ? 'text-rose-600 border-rose-200 dark:border-rose-800' : ''
                }`}
                title="Toggle Wishlist"
              >
                <Heart className={`h-5 w-5 ${inWishlist ? 'fill-current' : ''}`} />
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Reviews Section */}
      <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
        <div className="lg:col-span-2 space-y-4">
          <h2 className="text-xl font-bold">Customer Reviews ({reviews.length})</h2>
          {reviews.length === 0 ? (
            <div className="card p-6 text-sm text-slate-500">
              No reviews yet. Be the first to review this product!
            </div>
          ) : (
            <div className="space-y-3">
              {reviews.map((r) => (
                <div key={r.id} className="card p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-sm">{r.userName}</span>
                      {r.verifiedPurchase && (
                        <span className="text-[11px] font-medium text-emerald-600 dark:text-emerald-400">
                          Verified Purchase
                        </span>
                      )}
                      <div className="flex text-amber-500">
                        {[...Array(r.rating)].map((_, i) => (
                          <Star key={i} className="h-3.5 w-3.5 fill-current" />
                        ))}
                      </div>
                    </div>
                    {(isAdmin || user?.id === r.userId) && (
                      <button
                        onClick={() => handleDeleteReview(r.id)}
                        className="text-slate-400 hover:text-rose-600"
                        title="Delete review"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    )}
                  </div>
                  {r.comment && (
                    <p className="text-sm text-slate-600 dark:text-slate-300">{r.comment}</p>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card p-5 h-fit space-y-4">
          <h3 className="text-base font-bold">Write a Review</h3>
          {!isAuthenticated ? (
            <div className="space-y-3 text-sm text-slate-500">
              <p>Sign in to leave a verified product review.</p>
              <Link to="/login" className="btn-primary w-full">
                Sign In
              </Link>
            </div>
          ) : (
            <form onSubmit={handleSubmitReview} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 mb-1.5">
                  Rating
                </label>
                <select
                  value={rating}
                  onChange={(e) => setRating(Number(e.target.value))}
                  className="input-field"
                >
                  {[5, 4, 3, 2, 1].map((n) => (
                    <option key={n} value={n}>
                      {n} Star{n > 1 ? 's' : ''}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-500 mb-1.5">
                  Comment
                </label>
                <textarea
                  rows={3}
                  value={comment}
                  onChange={(e) => setComment(e.target.value)}
                  placeholder="Share your experience..."
                  className="input-field"
                />
              </div>
              <button type="submit" disabled={submittingReview} className="btn-primary w-full">
                {submittingReview ? 'Submitting...' : 'Submit Review'}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
