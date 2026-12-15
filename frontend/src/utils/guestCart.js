const GUEST_CART_KEY = 'shopstack_guest_cart';

export function getGuestCart() {
  try {
    const raw = localStorage.getItem(GUEST_CART_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveGuestCart(items) {
  localStorage.setItem(GUEST_CART_KEY, JSON.stringify(items));
}

export function buildGuestCartResponse(items = getGuestCart()) {
  let totalAmount = 0;
  let totalItems = 0;
  const normalized = items.map((item) => {
    const price = Number(item.price || 0);
    const quantity = Number(item.quantity || 1);
    const totalPrice = price * quantity;
    totalAmount += totalPrice;
    totalItems += quantity;
    return { ...item, price, quantity, totalPrice };
  });
  return {
    items: normalized,
    totalAmount,
    totalItems,
  };
}

export function addGuestItem(product, quantity = 1) {
  const items = getGuestCart();
  const idx = items.findIndex((i) => i.productId === product.id);
  const nextQty = idx >= 0 ? items[idx].quantity + quantity : quantity;
  if (product.stock !== undefined && nextQty > product.stock) {
    throw new Error(`Insufficient stock for product: ${product.name} (available: ${product.stock})`);
  }
  if (idx >= 0) {
    items[idx].quantity = nextQty;
  } else {
    items.push({
      productId: product.id,
      productName: product.name,
      price: Number(product.price),
      imageUrl: product.imageUrl || null,
      quantity,
    });
  }
  saveGuestCart(items);
  return buildGuestCartResponse(items);
}

export function updateGuestItemQty(productId, quantity) {
  const items = getGuestCart();
  const next =
    quantity <= 0
      ? items.filter((i) => i.productId !== productId)
      : items.map((i) => (i.productId === productId ? { ...i, quantity } : i));
  saveGuestCart(next);
  return buildGuestCartResponse(next);
}

export function removeGuestItem(productId) {
  const next = getGuestCart().filter((i) => i.productId !== productId);
  saveGuestCart(next);
  return buildGuestCartResponse(next);
}

export function clearGuestCart() {
  localStorage.removeItem(GUEST_CART_KEY);
  return buildGuestCartResponse([]);
}
