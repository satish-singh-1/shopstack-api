import { Link } from 'react-router-dom';
import { Heart, ShoppingCart, Package, Star } from 'lucide-react';

export default function ProductCard({
  product,
  inWishlist,
  onAddToCart,
  onToggleWishlist,
  busyId,
}) {
  const outOfStock = !product.active || product.stock <= 0;
  const lowStock = !outOfStock && product.stock <= 5;
  const hasReviews = Number(product.reviewCount || 0) > 0;

  return (
    <div className="card group flex flex-col overflow-hidden transition hover:shadow-md hover:border-indigo-300 dark:hover:border-indigo-700">
      <Link
        to={`/products/${product.id}`}
        className="relative aspect-[4/3] w-full overflow-hidden bg-slate-100 dark:bg-slate-800"
      >
        {product.imageUrl ? (
          <img
            src={product.imageUrl}
            alt={product.name}
            className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
            loading="lazy"
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center text-slate-400">
            <Package className="h-12 w-12" />
          </div>
        )}

        <span className="absolute left-3 top-3 rounded-lg bg-white/90 dark:bg-slate-900/90 px-2.5 py-1 text-xs font-semibold text-slate-700 dark:text-slate-200 backdrop-blur">
          {product.categoryName || 'General'}
        </span>

        {outOfStock ? (
          <span className="absolute right-3 top-3 rounded-lg bg-rose-600 px-2.5 py-1 text-xs font-semibold text-white">
            Out of stock
          </span>
        ) : lowStock ? (
          <span className="absolute right-3 top-3 rounded-lg bg-amber-500 px-2.5 py-1 text-xs font-semibold text-white">
            Only {product.stock} left
          </span>
        ) : null}
      </Link>

      <div className="flex flex-1 flex-col p-4">
        <div className="flex items-start justify-between gap-2">
          <Link
            to={`/products/${product.id}`}
            className="text-base font-semibold text-slate-900 dark:text-white hover:text-indigo-600 dark:hover:text-indigo-400 line-clamp-1"
          >
            {product.name}
          </Link>
        </div>

        {hasReviews ? (
          <div className="mt-1 flex items-center gap-1.5 text-xs">
            <span className="inline-flex items-center gap-1 rounded bg-amber-50 dark:bg-amber-950/60 px-1.5 py-0.5 font-semibold text-amber-600 dark:text-amber-400">
              <Star className="h-3 w-3 fill-current" />
              {Number(product.averageRating).toFixed(1)}
            </span>
            <span className="text-slate-400">({product.reviewCount} reviews)</span>
          </div>
        ) : (
          <span className="mt-1 text-xs text-slate-400">New arrival</span>
        )}

        <p className="mt-2 text-xs text-slate-500 dark:text-slate-400 line-clamp-2 flex-1">
          {product.description || 'Quality curated product ready for fast delivery.'}
        </p>

        <div className="mt-4 flex items-center justify-between">
          <div>
            <span className="text-lg font-bold text-slate-900 dark:text-white">
              ${Number(product.price).toFixed(2)}
            </span>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              {product.stock > 0 ? `${product.stock} in stock` : 'Unavailable'}
            </p>
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={() => onToggleWishlist(product.id)}
              className={`rounded-xl border p-2 transition ${
                inWishlist
                  ? 'border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/60 text-rose-600'
                  : 'border-slate-200 dark:border-slate-700 text-slate-500 hover:text-rose-500 hover:bg-slate-50 dark:hover:bg-slate-800'
              }`}
              title={inWishlist ? 'Remove from wishlist' : 'Save to wishlist'}
            >
              <Heart className={`h-4 w-4 ${inWishlist ? 'fill-current' : ''}`} />
            </button>

            <button
              onClick={() => onAddToCart(product.id)}
              disabled={outOfStock || busyId === product.id}
              className="btn-primary py-2 px-3 text-xs"
            >
              <ShoppingCart className="h-4 w-4" />
              {busyId === product.id ? 'Adding...' : 'Add'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
