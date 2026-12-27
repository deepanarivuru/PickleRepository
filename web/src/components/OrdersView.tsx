import { ReceiptText } from "lucide-react";
import { formatInr, formatOrderDate, type CustomerOrder } from "../lib/types";
import { DietaryBadge, OrderTimeline, StatusPill } from "./Badges";

export function OrdersView({
  orders,
  loading,
  onCancelOrder,
  onBrowseShop,
}: {
  orders: CustomerOrder[];
  loading: boolean;
  onCancelOrder: (orderId: string) => void;
  onBrowseShop: () => void;
}) {
  if (loading) {
    return (
      <div className="py-16 text-center text-sm text-spice">
        Loading your orders...
      </div>
    );
  }

  if (orders.length === 0) {
    return (
      <div className="mx-auto max-w-md rounded-3xl border border-[#EAE0D2] bg-white p-10 text-center">
        <ReceiptText className="mx-auto h-12 w-12 text-turmeric" />
        <h2 className="mt-4 font-display text-2xl font-bold text-espresso">
          No orders yet
        </h2>
        <p className="mt-2 text-sm text-spice">
          Your live pickle deliveries and receipts will appear right here.
        </p>
        <button
          type="button"
          onClick={onBrowseShop}
          className="mt-6 rounded-xl bg-crimson px-6 py-3 text-sm font-bold text-white"
        >
          Order Fresh Jars
        </button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-3xl space-y-4">
      <h2 className="font-display text-2xl font-bold text-espresso">My Orders</h2>
      {orders.map((order) => (
        <div
          key={order.id}
          className="space-y-4 rounded-3xl border border-[#EAE0D2] bg-white p-5"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <div className="font-semibold text-espresso">
                Order #{order.id.slice(-6).toUpperCase()}
              </div>
              <div className="text-xs text-spice">
                {formatOrderDate(order.createdAt)}
              </div>
            </div>
            <StatusPill status={order.status} />
          </div>

          <OrderTimeline status={order.status} />

          <div className="space-y-2 border-y border-[#EAE0D2] py-3">
            {order.items.map((item, idx) => (
              <div
                key={`${item.pickleId}_${item.weightGrams}_${idx}`}
                className="flex items-center justify-between text-sm"
              >
                <div className="flex items-center gap-2">
                  <DietaryBadge category={item.category} />
                  <span>
                    {item.pickleName} (
                    {item.weightGrams === 1000 ? "1 kg" : `${item.weightGrams}g`}) ×{" "}
                    {item.quantity}
                  </span>
                </div>
                <span className="tabular-nums font-semibold">
                  {formatInr(item.unitPriceInr * item.quantity)}
                </span>
              </div>
            ))}
          </div>

          <div className="flex items-center justify-between">
            <div>
              <div className="text-xs text-spice">Total (Pay on Delivery)</div>
              <div className="tabular-nums text-xl font-bold text-crimson">
                {formatInr(order.totalInr)}
              </div>
            </div>
            {order.status === "placed" && (
              <button
                type="button"
                onClick={() => onCancelOrder(order.id)}
                className="rounded-xl border border-[#DBCBB8] px-4 py-2 text-xs font-semibold text-espresso hover:bg-sand/50"
              >
                Cancel Order
              </button>
            )}
          </div>
        </div>
      ))}
    </div>
  );
}
