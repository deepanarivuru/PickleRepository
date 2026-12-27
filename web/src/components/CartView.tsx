import { useState } from "react";
import {
  CheckCircle2,
  Loader2,
  Minus,
  Plus,
  ShoppingBag,
  Trash2,
  Wallet,
} from "lucide-react";
import {
  FREE_DELIVERY_THRESHOLD_INR,
  STANDARD_DELIVERY_FEE_INR,
  formatInr,
  priceForWeight,
  resolveImageSrc,
  type CartItem,
} from "../lib/types";
import { DietaryBadge } from "./Badges";

export function CartView({
  items,
  defaultName,
  defaultPhone,
  defaultAddress,
  onUpdateQty,
  onRemove,
  onPlaceOrder,
  onBrowseShop,
  onGoOrders,
}: {
  items: CartItem[];
  defaultName: string;
  defaultPhone: string;
  defaultAddress: string;
  onUpdateQty: (key: string, qty: number) => void;
  onRemove: (key: string) => void;
  onPlaceOrder: (form: {
    customerName: string;
    phone: string;
    deliveryAddress: string;
    notes: string;
  }) => Promise<string>;
  onBrowseShop: () => void;
  onGoOrders: () => void;
}) {
  const [customerName, setCustomerName] = useState(defaultName);
  const [phone, setPhone] = useState(defaultPhone);
  const [address, setAddress] = useState(defaultAddress);
  const [notes, setNotes] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [placedId, setPlacedId] = useState<string | null>(null);

  const subtotal = items.reduce(
    (sum, item) => sum + priceForWeight(item.pickle, item.weightGrams) * item.quantity,
    0
  );
  const deliveryFee =
    subtotal === 0 || subtotal >= FREE_DELIVERY_THRESHOLD_INR
      ? 0
      : STANDARD_DELIVERY_FEE_INR;
  const total = subtotal + deliveryFee;
  const freeRemaining = Math.max(0, FREE_DELIVERY_THRESHOLD_INR - subtotal);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    const digits = phone.replace(/\D/g, "");
    if (customerName.trim().length < 2) {
      setError("Please enter your full name.");
      return;
    }
    if (digits.length < 10) {
      setError("Please enter a valid 10-digit mobile number.");
      return;
    }
    if (address.trim().length < 8) {
      setError("Please enter your full delivery address and pincode.");
      return;
    }
    setSubmitting(true);
    try {
      const id = await onPlaceOrder({
        customerName: customerName.trim(),
        phone: digits.slice(-10),
        deliveryAddress: address.trim(),
        notes: notes.trim(),
      });
      setPlacedId(id);
      setNotes("");
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Could not place order. Try again."
      );
    } finally {
      setSubmitting(false);
    }
  };

  if (items.length === 0) {
    return (
      <div className="mx-auto max-w-md rounded-3xl border border-[#EAE0D2] bg-white p-10 text-center">
        {placedId ? (
          <>
            <CheckCircle2 className="mx-auto h-14 w-14 text-curry" />
            <h2 className="mt-4 font-display text-2xl font-bold text-espresso">
              Order Placed!
            </h2>
            <p className="mt-2 text-sm text-spice">
              Your jars are queued in Deepa’s kitchen. Order #
              {placedId.slice(-6).toUpperCase()}
            </p>
            <button
              type="button"
              onClick={onGoOrders}
              className="mt-6 rounded-xl bg-crimson px-6 py-3 text-sm font-bold text-white"
            >
              Track My Order
            </button>
          </>
        ) : (
          <>
            <ShoppingBag className="mx-auto h-12 w-12 text-turmeric" />
            <h2 className="mt-4 font-display text-2xl font-bold text-espresso">
              Your jar basket is empty
            </h2>
            <p className="mt-2 text-sm text-spice">
              Explore our fresh Veg &amp; Non-Veg homemade pickles to fill your pantry.
            </p>
            <button
              type="button"
              onClick={onBrowseShop}
              className="mt-6 rounded-xl bg-crimson px-6 py-3 text-sm font-bold text-white"
            >
              Browse Pickles
            </button>
          </>
        )}
      </div>
    );
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="mx-auto grid max-w-5xl gap-6 lg:grid-cols-[1.2fr_0.8fr]"
    >
      <div className="space-y-4">
        <div
          className={`rounded-2xl px-4 py-3 text-sm font-semibold ${
            freeRemaining === 0
              ? "bg-[#E2F2E6] text-[#0E381B]"
              : "bg-[#FBF0D5] text-[#3E2800]"
          }`}
        >
          {freeRemaining === 0
            ? "Unlocked free doorstep delivery on this order!"
            : `Add ${formatInr(freeRemaining)} more for free delivery.`}
        </div>

        {items.map((item) => {
          const unit = priceForWeight(item.pickle, item.weightGrams);
          return (
            <div
              key={item.key}
              className="flex items-center gap-4 rounded-2xl border border-[#EAE0D2] bg-white p-3.5"
            >
              <img
                src={resolveImageSrc(item.pickle.imageKey)}
                alt={item.pickle.name}
                className="h-20 w-20 rounded-xl object-cover"
              />
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2">
                  <DietaryBadge category={item.pickle.category} />
                  <span className="text-xs font-medium text-spice">
                    {item.weightGrams === 1000 ? "1 kg" : `${item.weightGrams}g`}
                  </span>
                </div>
                <h3 className="mt-0.5 truncate font-semibold text-espresso">
                  {item.pickle.name}
                </h3>
                <div className="tabular-nums text-sm font-bold text-crimson">
                  {formatInr(unit * item.quantity)}
                </div>
              </div>
              <div className="flex flex-col items-end gap-2">
                <button
                  type="button"
                  onClick={() => onRemove(item.key)}
                  className="text-spice hover:text-crimson"
                  aria-label={`Remove ${item.pickle.name}`}
                >
                  <Trash2 className="h-4 w-4" />
                </button>
                <div className="flex items-center rounded-lg bg-sand/70">
                  <button
                    type="button"
                    onClick={() => onUpdateQty(item.key, item.quantity - 1)}
                    className="p-1.5"
                    aria-label="Decrease"
                  >
                    <Minus className="h-3.5 w-3.5" />
                  </button>
                  <span className="w-6 text-center text-xs font-bold tabular-nums">
                    {item.quantity}
                  </span>
                  <button
                    type="button"
                    onClick={() => onUpdateQty(item.key, item.quantity + 1)}
                    className="p-1.5"
                    aria-label="Increase"
                  >
                    <Plus className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            </div>
          );
        })}
      </div>

      <div className="space-y-4">
        <div className="space-y-3 rounded-3xl border border-[#EAE0D2] bg-white p-5">
          <h3 className="font-display text-xl font-bold text-espresso">
            Delivery Details
          </h3>
          <input
            type="text"
            value={customerName}
            onChange={(e) => setCustomerName(e.target.value)}
            placeholder="Recipient Full Name"
            className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
            required
          />
          <input
            type="tel"
            value={phone}
            onChange={(e) => setPhone(e.target.value.replace(/\D/g, "").slice(0, 10))}
            placeholder="10-Digit Mobile Number"
            className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
            required
          />
          <textarea
            value={address}
            onChange={(e) => setAddress(e.target.value)}
            rows={3}
            placeholder="Full Delivery Address & Pincode"
            className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
            required
          />
          <input
            type="text"
            value={notes}
            onChange={(e) => setNotes(e.target.value.slice(0, 200))}
            placeholder="Spice or Delivery Note (Optional)"
            className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
          />
        </div>

        <div className="space-y-3 rounded-3xl border border-[#EAE0D2] bg-white p-5">
          <h3 className="font-display text-xl font-bold text-espresso">
            Bill Summary
          </h3>
          <div className="flex justify-between text-sm text-spice">
            <span>Items Subtotal</span>
            <span className="tabular-nums font-semibold text-espresso">
              {formatInr(subtotal)}
            </span>
          </div>
          <div className="flex justify-between text-sm text-spice">
            <span>Delivery Charge</span>
            <span
              className={`tabular-nums font-semibold ${
                deliveryFee === 0 ? "text-curry" : "text-espresso"
              }`}
            >
              {deliveryFee === 0 ? "FREE" : formatInr(deliveryFee)}
            </span>
          </div>
          <div className="h-px bg-[#EAE0D2]" />
          <div className="flex justify-between text-base font-bold">
            <span>Total Payable</span>
            <span className="tabular-nums text-xl text-crimson">
              {formatInr(total)}
            </span>
          </div>
          <div className="flex items-center gap-2 rounded-xl bg-cream px-3 py-2 text-xs text-espresso">
            <Wallet className="h-4 w-4 text-turmeric" />
            Pay on Delivery (Cash or UPI)
          </div>
          {error && <p className="text-xs font-medium text-red-600">{error}</p>}
          <button
            type="submit"
            disabled={submitting}
            className="flex w-full items-center justify-center gap-2 rounded-xl bg-crimson py-3.5 text-sm font-bold text-white hover:bg-[#8E2322] disabled:opacity-60"
          >
            {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
            Place Order · {formatInr(total)}
          </button>
        </div>
      </div>
    </form>
  );
}
