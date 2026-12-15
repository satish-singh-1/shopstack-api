const GUEST_WISHLIST_KEY = 'shopstack_guest_wishlist';

export function getGuestWishlist() {
  try {
    const raw = localStorage.getItem(GUEST_WISHLIST_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveGuestWishlist(items) {
  localStorage.setItem(GUEST_WISHLIST_KEY, JSON.stringify(items));
}

export function getGuestWishlistIds() {
  return getGuestWishlist().map((item) => item.productId);
}

export function toggleGuestWishlistItem(product) {
  const items = getGuestWishlist();
  const exists = items.some((i) => i.productId === product.id);
  const next = exists
    ? items.filter((i) => i.productId !== product.id)
    : [
        ...items,
        {
          wishlistId: `guest-${product.id}`,
          productId: product.id,
          productName: product.name,
          price: Number(product.price),
          imageUrl: product.imageUrl || null,
          stock: product.stock,
          active: product.active,
        },
      ];
  saveGuestWishlist(next);
  return { added: !exists, items: next };
}

export function removeGuestWishlistItem(productId) {
  const next = getGuestWishlist().filter((i) => i.productId !== productId);
  saveGuestWishlist(next);
  return next;
}

export function clearGuestWishlist() {
  localStorage.removeItem(GUEST_WISHLIST_KEY);
}
