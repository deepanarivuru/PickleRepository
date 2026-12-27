import { Check, Flame, XCircle } from "lucide-react";
import type { OrderStatus, PickleCategory, SpiceLevel } from "../lib/types";

export function DietaryBadge({
  category,
  showLabel = false,
}: {
  category: PickleCategory;
  showLabel?: boolean;
}) {
  const isVeg = category === "veg";
  const color = isVeg ? "border-curry text-curry" : "border-crimson text-crimson";
  const dot = isVeg ? "bg-curry" : "bg-crimson";
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-md border bg-white/95 px-1.5 py-0.5 text-[11px] font-bold ${
        isVeg ? "border-curry/40 text-curry" : "border-crimson/40 text-crimson"
      }`}
    >
      <span
        className={`flex h-3.5 w-3.5 items-center justify-center rounded-[3px] border-[1.5px] ${color}`}
      >
        <span className={`h-1.5 w-1.5 rounded-full ${dot}`} />
      </span>
      {showLabel && <span>{isVeg ? "Veg" : "Non-Veg"}</span>}
    </span>
  );
}

export function SpiceMeter({ level }: { level: SpiceLevel }) {
  const count = level === "fiery" ? 3 : level === "medium" ? 2 : 1;
  const label = level === "fiery" ? "Fiery" : level === "medium" ? "Medium" : "Mild";
  return (
    <span className="inline-flex items-center gap-0.5 text-xs font-medium text-spice">
      {[0, 1, 2].map((idx) => (
        <Flame
          key={idx}
          className={`h-3.5 w-3.5 ${
            idx < count ? "fill-crimson text-crimson" : "text-spice/30"
          }`}
        />
      ))}
      <span className="ml-1">{label}</span>
    </span>
  );
}

const STATUS_STYLE: Record<OrderStatus, { label: string; cls: string; step: number }> = {
  placed: {
    label: "Placed",
    cls: "bg-turmeric/15 text-[#8A5D0A] border-turmeric/40",
    step: 0,
  },
  packing: {
    label: "Packing",
    cls: "bg-blue-100 text-blue-800 border-blue-300",
    step: 1,
  },
  out_for_delivery: {
    label: "Out for Delivery",
    cls: "bg-orange-100 text-orange-800 border-orange-300",
    step: 2,
  },
  delivered: {
    label: "Delivered",
    cls: "bg-curry/15 text-curry border-curry/40",
    step: 3,
  },
  cancelled: {
    label: "Cancelled",
    cls: "bg-red-100 text-red-800 border-red-300",
    step: -1,
  },
};

export function statusLabel(status: OrderStatus): string {
  return STATUS_STYLE[status]?.label ?? status;
}

export function StatusPill({ status }: { status: OrderStatus }) {
  const info = STATUS_STYLE[status];
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-bold ${info.cls}`}
    >
      {info.label}
    </span>
  );
}

const STEPS: OrderStatus[] = ["placed", "packing", "out_for_delivery", "delivered"];

export function OrderTimeline({ status }: { status: OrderStatus }) {
  if (status === "cancelled") {
    return (
      <div className="flex items-center gap-2 rounded-xl bg-red-50 px-3 py-2 text-sm font-medium text-red-700">
        <XCircle className="h-4 w-4 shrink-0" />
        This order has been cancelled.
      </div>
    );
  }
  const current = STATUS_STYLE[status].step;
  return (
    <div className="w-full">
      <div className="flex items-center">
        {STEPS.map((step, index) => {
          const done = index <= current;
          return (
            <div
              key={step}
              className={`flex items-center ${index < STEPS.length - 1 ? "flex-1" : ""}`}
            >
              <div
                className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-xs font-bold ${
                  done ? "bg-crimson text-white" : "bg-sand text-spice"
                }`}
              >
                {done ? <Check className="h-3.5 w-3.5" /> : index + 1}
              </div>
              {index < STEPS.length - 1 && (
                <div
                  className={`mx-1 h-1 flex-1 rounded-full ${
                    index < current ? "bg-crimson" : "bg-sand"
                  }`}
                />
              )}
            </div>
          );
        })}
      </div>
      <div className="mt-1.5 grid grid-cols-4 text-center text-[11px] text-spice">
        {STEPS.map((step, idx) => (
          <span
            key={step}
            className={idx === current ? "font-bold text-espresso" : ""}
          >
            {STATUS_STYLE[step].label}
          </span>
        ))}
      </div>
    </div>
  );
}
