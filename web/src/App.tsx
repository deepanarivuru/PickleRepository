import { useEffect, useState } from "react";
import { onAuthStateChanged, signOut, type User } from "firebase/auth";
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  getDoc,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from "firebase/firestore";
import {
  LayoutDashboard,
  LogOut,
  ReceiptText,
  ShoppingBag,
  Store,
} from "lucide-react";
import { auth, db, OWNER_EMAIL } from "./lib/firebase";
import { STARTER_CATALOG } from "./lib/starterCatalog";
import {
  FREE_DELIVERY_THRESHOLD_INR,
  STANDARD_DELIVERY_FEE_INR,
  priceForWeight,
  type CartItem,
  type CustomerOrder,
  type OrderStatus,
  type PickleProduct,
} from "./lib/types";
import { AuthView } from "./components/AuthView";
import { ShopView } from "./components/ShopView";
import { CartView } from "./components/CartView";
import { OrdersView } from "./components/OrdersView";
import { OwnerDashboard } from "./components/OwnerDashboard";

type ViewKey = "shop" | "cart" | "orders" | "owner";

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [isOwner, setIsOwner] = useState(false);
  const [view, setView] = useState<ViewKey>("shop");

  const [products, setProducts] = useState<PickleProduct[]>([]);
  const [productsLoading, setProductsLoading] = useState(true);
  const [myOrders, setMyOrders] = useState<CustomerOrder[]>([]);
  const [myOrdersLoading, setMyOrdersLoading] = useState(true);
  const [allOrders, setAllOrders] = useState<CustomerOrder[]>([]);
  const [cart, setCart] = useState<CartItem[]>([]);
  const [savedPhone, setSavedPhone] = useState("");
  const [savedAddress, setSavedAddress] = useState("");
  const [busy, setBusy] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToast(msg);
    window.setTimeout(() => setToast((cur) => (cur === msg ? null : cur)), 3200);
  };

  useEffect(() => {
    return onAuthStateChanged(auth, async (u) => {
      setUser(u);
      setAuthReady(true);
      if (!u) {
        setIsOwner(false);
        setProducts([]);
        setMyOrders([]);
        setAllOrders([]);
        setCart([]);
        return;
      }
      const ownerByEmail =
        u.email?.toLowerCase() === OWNER_EMAIL && u.emailVerified;
      if (ownerByEmail) {
        setIsOwner(true);
      } else {
        try {
          const marker = await getDoc(doc(db, "admins", u.uid));
          setIsOwner(marker.exists());
        } catch {
          setIsOwner(false);
        }
      }
    });
  }, []);

  // Load saved profile for checkout autofill
  useEffect(() => {
    if (!user) return;
    getDoc(doc(db, "users", user.uid))
      .then((snap) => {
        if (snap.exists()) {
          const d = snap.data();
          if (typeof d.phone === "string") setSavedPhone(d.phone);
          if (typeof d.defaultAddress === "string") setSavedAddress(d.defaultAddress);
        }
      })
      .catch(() => {});
  }, [user]);

  // Real-time catalog stream
  useEffect(() => {
    if (!user) return;
    setProductsLoading(true);
    return onSnapshot(
      collection(db, "pickles"),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<PickleProduct, "id">) }))
          .sort(
            (a, b) =>
              Number(b.featured) - Number(a.featured) ||
              a.name.localeCompare(b.name)
          );
        setProducts(list);
        setProductsLoading(false);
      },
      () => {
        setProductsLoading(false);
        showToast("Unable to load pickle catalog.");
      }
    );
  }, [user]);

  // Customer-scoped real-time orders
  useEffect(() => {
    if (!user) return;
    setMyOrdersLoading(true);
    const q = query(
      collection(db, "orders"),
      where("customerId", "==", user.uid)
    );
    return onSnapshot(
      q,
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<CustomerOrder, "id">) }))
          .sort(
            (a, b) =>
              (b.createdAt?.seconds ?? Number.MAX_SAFE_INTEGER) -
              (a.createdAt?.seconds ?? Number.MAX_SAFE_INTEGER)
          );
        setMyOrders(list);
        setMyOrdersLoading(false);
      },
      () => {
        setMyOrdersLoading(false);
      }
    );
  }, [user]);

  // Owner real-time queue of all orders
  useEffect(() => {
    if (!user || !isOwner) return;
    return onSnapshot(
      collection(db, "orders"),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<CustomerOrder, "id">) }))
          .sort(
            (a, b) =>
              (b.createdAt?.seconds ?? Number.MAX_SAFE_INTEGER) -
              (a.createdAt?.seconds ?? Number.MAX_SAFE_INTEGER)
          );
        setAllOrders(list);
      },
      () => showToast("Unable to load store orders.")
    );
  }, [user, isOwner]);

  const handleAddToCart = (
    pickle: PickleProduct,
    weightGrams: 250 | 500 | 1000,
    quantity: number
  ) => {
    if (quantity <= 0 || pickle.stockQty <= 0) return;
    const key = `${pickle.id}_${weightGrams}`;
    setCart((prev) => {
      const existing = prev.find((i) => i.key === key);
      if (existing) {
        return prev.map((i) =>
          i.key === key
            ? {
                ...i,
                quantity: Math.min(pickle.stockQty, i.quantity + quantity),
              }
            : i
        );
      }
      return [...prev, { key, pickle, weightGrams, quantity }];
    });
    const label = weightGrams === 1000 ? "1 kg" : `${weightGrams}g`;
    showToast(`${pickle.name} (${label}) added to cart`);
  };

  const handlePlaceOrder = async (form: {
    customerName: string;
    phone: string;
    deliveryAddress: string;
    notes: string;
  }): Promise<string> => {
    if (!user) throw new Error("Please sign in first.");
    const items = cart.map((c) => ({
      pickleId: c.pickle.id,
      pickleName: c.pickle.name,
      category: c.pickle.category,
      weightGrams: c.weightGrams,
      unitPriceInr: priceForWeight(c.pickle, c.weightGrams),
      quantity: c.quantity,
    }));
    const subtotalInr = items.reduce(
      (sum, i) => sum + i.unitPriceInr * i.quantity,
      0
    );
    const deliveryFeeInr =
      subtotalInr >= FREE_DELIVERY_THRESHOLD_INR ? 0 : STANDARD_DELIVERY_FEE_INR;
    const totalInr = subtotalInr + deliveryFeeInr;
    const email = user.email || user.phoneNumber || `${user.uid}@deepapickles.app`;

    const payload: Record<string, unknown> = {
      customerId: user.uid,
      customerEmail: email,
      customerName: form.customerName,
      phone: form.phone,
      deliveryAddress: form.deliveryAddress,
      items,
      subtotalInr,
      deliveryFeeInr,
      totalInr,
      status: "placed",
      paymentMethod: "cod_upi",
      stockDeducted: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (form.notes) payload.notes = form.notes;

    const ref = await addDoc(collection(db, "orders"), payload);

    // Save customer defaults to PII-protected profile
    const userRef = doc(db, "users", user.uid);
    const existingProfile = await getDoc(userRef);
    if (existingProfile.exists()) {
      await updateDoc(userRef, {
        displayName: form.customerName,
        email,
        phone: form.phone,
        defaultAddress: form.deliveryAddress,
        updatedAt: serverTimestamp(),
      });
    } else {
      await setDoc(userRef, {
        userId: user.uid,
        displayName: form.customerName,
        email,
        phone: form.phone,
        defaultAddress: form.deliveryAddress,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }

    setSavedPhone(form.phone);
    setSavedAddress(form.deliveryAddress);
    setCart([]);
    showToast("Order placed successfully!");
    return ref.id;
  };

  const handleSeedCatalog = async () => {
    setBusy(true);
    try {
      const batch = writeBatch(db);
      STARTER_CATALOG.forEach((item) => {
        const { id, ...fields } = item;
        batch.set(doc(db, "pickles", id), {
          ...fields,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      });
      await batch.commit();
      showToast(`Added ${STARTER_CATALOG.length} starter pickles!`);
    } catch (err) {
      showToast(err instanceof Error ? err.message : "Failed to seed catalog.");
    } finally {
      setBusy(false);
    }
  };

  const handleSaveProduct = async (
    data: Omit<PickleProduct, "createdAt" | "updatedAt">,
    isNew: boolean
  ) => {
    setBusy(true);
    try {
      const { id, ...fields } = data;
      if (isNew) {
        await addDoc(collection(db, "pickles"), {
          ...fields,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        showToast(`Added ${data.name}.`);
      } else {
        await updateDoc(doc(db, "pickles", id), {
          ...fields,
          updatedAt: serverTimestamp(),
        });
        showToast(`Updated ${data.name}.`);
      }
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteProduct = async (id: string) => {
    await deleteDoc(doc(db, "pickles", id));
    showToast("Removed pickle from catalog.");
  };

  const handleAdjustStock = async (id: string, qty: number) => {
    await updateDoc(doc(db, "pickles", id), {
      stockQty: qty,
      updatedAt: serverTimestamp(),
    });
  };

  const handleUpdateOrderStatus = async (
    order: CustomerOrder,
    newStatus: OrderStatus
  ) => {
    const shouldDeduct =
      !order.stockDeducted &&
      (newStatus === "packing" ||
        newStatus === "out_for_delivery" ||
        newStatus === "delivered");
    const batch = writeBatch(db);
    batch.update(doc(db, "orders", order.id), {
      status: newStatus,
      stockDeducted: order.stockDeducted || shouldDeduct,
      updatedAt: serverTimestamp(),
    });
    if (shouldDeduct) {
      const map = new Map(products.map((p) => [p.id, p]));
      const counts = new Map<string, number>();
      order.items.forEach((i) => {
        counts.set(i.pickleId, (counts.get(i.pickleId) ?? 0) + i.quantity);
      });
      counts.forEach((qty, pickleId) => {
        const current = map.get(pickleId);
        if (current) {
          batch.update(doc(db, "pickles", pickleId), {
            stockQty: Math.max(0, current.stockQty - qty),
            updatedAt: serverTimestamp(),
          });
        }
      });
    }
    await batch.commit();
    showToast(`Order updated to ${newStatus.replace(/_/g, " ")}.`);
  };

  const handleCancelOrder = async (orderId: string) => {
    await updateDoc(doc(db, "orders", orderId), {
      status: "cancelled",
      updatedAt: serverTimestamp(),
    });
    showToast("Order cancelled.");
  };

  if (!authReady) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-cream text-sm text-spice">
        Loading Deepa Pickles...
      </div>
    );
  }

  if (!user) {
    return <AuthView />;
  }

  const cartCount = cart.reduce((sum, i) => sum + i.quantity, 0);

  return (
    <div className="min-h-screen bg-cream">
      {/* Top Navbar */}
      <header className="sticky top-0 z-40 border-b border-[#EAE0D2] bg-cream/95 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3 sm:px-6">
          <button
            type="button"
            onClick={() => setView("shop")}
            className="font-display text-2xl font-bold text-crimson"
          >
            Deepa Pickles
          </button>

          <nav className="hidden items-center gap-1 sm:flex">
            <NavBtn
              active={view === "shop"}
              onClick={() => setView("shop")}
              icon={<Store className="h-4 w-4" />}
              label="Shop"
            />
            <NavBtn
              active={view === "cart"}
              onClick={() => setView("cart")}
              icon={<ShoppingBag className="h-4 w-4" />}
              label="Cart"
              badge={cartCount}
            />
            <NavBtn
              active={view === "orders"}
              onClick={() => setView("orders")}
              icon={<ReceiptText className="h-4 w-4" />}
              label="Orders"
            />
            {isOwner && (
              <NavBtn
                active={view === "owner"}
                onClick={() => setView("owner")}
                icon={<LayoutDashboard className="h-4 w-4" />}
                label="Owner"
              />
            )}
          </nav>

          <div className="flex items-center gap-3">
            <span className="hidden text-xs font-semibold text-spice md:inline">
              {user.displayName || user.email || user.phoneNumber}
              {isOwner ? " (Owner)" : ""}
            </span>
            <button
              type="button"
              onClick={() => signOut(auth)}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[#DBCBB8] bg-white px-3 py-1.5 text-xs font-semibold text-espresso hover:bg-sand/50"
            >
              <LogOut className="h-3.5 w-3.5" />
              Sign out
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="mx-auto max-w-6xl px-4 py-6 pb-24 sm:px-6 sm:pb-10">
        {view === "shop" && (
          <ShopView
            products={products}
            loading={productsLoading}
            isOwner={isOwner}
            onSeedCatalog={handleSeedCatalog}
            onAddToCart={handleAddToCart}
          />
        )}
        {view === "cart" && (
          <CartView
            items={cart}
            defaultName={user.displayName || ""}
            defaultPhone={savedPhone || (user.phoneNumber?.replace(/\D/g, "").slice(-10) ?? "")}
            defaultAddress={savedAddress}
            onUpdateQty={(key, qty) =>
              setCart((prev) =>
                qty <= 0
                  ? prev.filter((i) => i.key !== key)
                  : prev.map((i) => (i.key === key ? { ...i, quantity: qty } : i))
              )
            }
            onRemove={(key) => setCart((prev) => prev.filter((i) => i.key !== key))}
            onPlaceOrder={handlePlaceOrder}
            onBrowseShop={() => setView("shop")}
            onGoOrders={() => setView("orders")}
          />
        )}
        {view === "orders" && (
          <OrdersView
            orders={myOrders}
            loading={myOrdersLoading}
            onCancelOrder={handleCancelOrder}
            onBrowseShop={() => setView("shop")}
          />
        )}
        {view === "owner" && isOwner && (
          <OwnerDashboard
            products={products}
            orders={allOrders}
            busy={busy}
            onSeedCatalog={handleSeedCatalog}
            onSaveProduct={handleSaveProduct}
            onDeleteProduct={handleDeleteProduct}
            onAdjustStock={handleAdjustStock}
            onUpdateOrderStatus={handleUpdateOrderStatus}
          />
        )}
      </main>

      {/* Mobile Bottom Nav */}
      <nav className="fixed inset-x-0 bottom-0 z-40 flex items-center justify-around border-t border-[#EAE0D2] bg-white py-2 sm:hidden">
        <MobileNavBtn
          active={view === "shop"}
          onClick={() => setView("shop")}
          icon={<Store className="h-5 w-5" />}
          label="Shop"
        />
        <MobileNavBtn
          active={view === "cart"}
          onClick={() => setView("cart")}
          icon={<ShoppingBag className="h-5 w-5" />}
          label="Cart"
          badge={cartCount}
        />
        <MobileNavBtn
          active={view === "orders"}
          onClick={() => setView("orders")}
          icon={<ReceiptText className="h-5 w-5" />}
          label="Orders"
        />
        {isOwner && (
          <MobileNavBtn
            active={view === "owner"}
            onClick={() => setView("owner")}
            icon={<LayoutDashboard className="h-5 w-5" />}
            label="Owner"
          />
        )}
      </nav>

      {/* Toast */}
      {toast && (
        <div className="fixed bottom-20 left-1/2 z-50 -translate-x-1/2 rounded-full bg-espresso px-5 py-2.5 text-xs font-semibold text-white shadow-lg sm:bottom-6">
          {toast}
        </div>
      )}
    </div>
  );
}

function NavBtn({
  active,
  onClick,
  icon,
  label,
  badge,
}: {
  active: boolean;
  onClick: () => void;
  icon: React.ReactNode;
  label: string;
  badge?: number;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`relative inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-sm font-semibold transition ${
        active
          ? "bg-[#FDE6E1] text-crimson"
          : "text-spice hover:bg-sand/60 hover:text-espresso"
      }`}
    >
      {icon}
      {label}
      {badge && badge > 0 ? (
        <span className="ml-0.5 rounded-full bg-crimson px-1.5 py-0.5 text-[10px] font-bold text-white">
          {badge}
        </span>
      ) : null}
    </button>
  );
}

function MobileNavBtn({
  active,
  onClick,
  icon,
  label,
  badge,
}: {
  active: boolean;
  onClick: () => void;
  icon: React.ReactNode;
  label: string;
  badge?: number;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`relative flex flex-col items-center gap-0.5 px-4 py-1 text-[11px] font-semibold ${
        active ? "text-crimson" : "text-spice"
      }`}
    >
      {icon}
      {label}
      {badge && badge > 0 ? (
        <span className="absolute right-2 top-0 rounded-full bg-crimson px-1.5 text-[9px] font-bold text-white">
          {badge}
        </span>
      ) : null}
    </button>
  );
}
