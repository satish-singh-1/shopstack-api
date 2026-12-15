import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Heart, ShoppingCart, Trash2, Package } from 'lucide-react';
import { cartApi, wishlistApi } from '../api/services';
import { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function WishlistPage() {
  const { refreshCounts } = useAuth();
  const toast = useToast();

  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadWishlist = useCallback(async () => {
    setLoading(true);
    try {
      const data = await wishlistApi.getAll();
      setItems(data || []);
    } catch (err) {
      toast.error(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    loadWishlist();
  }, [loadWishlist]);

  const handleMoveToCart = async (productId) => {
    try {
      await cartApi.add({ productId, quantity: 1 });
      await wishlistApi.remove(productId);
      await Promise.all([loadWishlist(), refreshCounts()]);
      toast.success('Moved to cart');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  const handleRemove = async (productId) => {
    try {
      await wishlistApi.remove(productId);
      await Promise.all([loadWishlist(), refreshCounts()]);
      toast.info('Removed from wishlist');
    } catch (err) {
      toast.error(extractErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 space-y-6">
      <h1 className="text-2xl font-bold">My Wishlist ({items.length})</h1>

      {loading ? (
        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="card h-64 animate-pulse" />
          ))}
        </div>
      ) : items.length === 0 ? (
        <div className="card py-16 text-center space-y-3">
          <Heart className="mx-auto h-12 w-12 text-slate-400" />
          <p className="text-lg font-semibold">Your wishlist is empty</p>
          <Link to="/" className="btn-primary">
            Explore Products
          </Link>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {items.map((item) => (
            <div key={item.wishlistId} className="card overflow-hidden flex flex-col">
              <Link
                to={`/products/${item.productId}`}
                className="aspect-[4/3] bg-slate-100 dark:bg-slate-800 block"
              >
                {item.imageUrl ? (
                  <img
                    src={item.imageUrl}
                    alt={item.productName}
                    className="h-full w-full object-cover"
                  />
                ) : (
                  <div className="flex h-full items-center justify-center text-slate-400">
                    <Package className="h-10 w-10" />
                  </div>
                )}
              </Link>
              <div className="p-4 flex flex-col flex-1 justify-between space-y-3">
                <div>
                  <Link
                    to={`/products/${item.productId}`}
                    className="font-semibold text-sm hover:text-indigo-600 line-clamp-1"
                  >
                    {item.productName}
                  </Link>
                  <p className="text-base font-bold mt-1">${Number(item.price).toFixed(2)}</p>
                </div>
                <div className="flex gap-2">
                  <button
                    onClick={() => handleMoveToCart(item.productId)}
                    className="btn-primary flex-1 py-2 px-3 text-xs"
                  >
                    <ShoppingCart className="h-3.5 w-3.5" />
                    Move to Cart
                  </button>
                  <button
                    onClick={() => handleRemove(item.productId)}
                    className="btn-secondary p-2 text-rose-600"
                    title="Remove"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
