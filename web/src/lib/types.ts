import type { Timestamp } from "firebase/firestore";

export const FREE_DELIVERY_THRESHOLD_INR = 999;
export const STANDARD_DELIVERY_FEE_INR = 60;

export type PickleCategory = "veg" | "non_veg";
export type SpiceLevel = "mild" | "medium" | "fiery";
export type OrderStatus =
  | "placed"
  | "packing"
  | "out_for_delivery"
  | "delivered"
  | "cancelled";

export type ImageKey =
  | "chicken_pickle"
  | "prawn_pickle"
  | "mango_avakai"
  | "gongura_mutton"
  | "hero_pickles";

export const IMAGE_PRESETS: { key: ImageKey; label: string; src: string }[] = [
  { key: "chicken_pickle", label: "Chicken Pickle", src: "/images/chicken_pickle.jpg" },
  { key: "prawn_pickle", label: "Prawn Pickle", src: "/images/prawn_pickle.jpg" },
  { key: "mango_avakai", label: "Mango Avakai", src: "/images/mango_avakai.jpg" },
  { key: "gongura_mutton", label: "Gongura Mutton", src: "/images/gongura_mutton.jpg" },
  { key: "hero_pickles", label: "Assorted Jars", src: "/images/hero_pickles.jpg" },
];

export function resolveImageSrc(key?: string): string {
  return (
    IMAGE_PRESETS.find((preset) => preset.key === key)?.src ||
    "/images/hero_pickles.jpg"
  );
}

export interface PickleProduct {
  id: string;
  name: string;
  category: PickleCategory;
  description: string;
  spiceLevel: SpiceLevel;
  imageKey: string;
  price250g: number;
  price500g: number;
  price1kg: number;
  stockQty: number;
  shelfLifeDays: number;
  oilType: string;
  featured: boolean;
  available: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface OrderLineItem {
  pickleId: string;
  pickleName: string;
  category: PickleCategory;
  weightGrams: number;
  unitPriceInr: number;
  quantity: number;
}

export interface CustomerOrder {
  id: string;
  customerId: string;
  customerEmail: string;
  customerName: string;
  phone: string;
  deliveryAddress: string;
  notes?: string;
  items: OrderLineItem[];
  subtotalInr: number;
  deliveryFeeInr: number;
  totalInr: number;
  status: OrderStatus;
  paymentMethod: "cod_upi";
  stockDeducted: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface CartItem {
  key: string;
  pickle: PickleProduct;
  weightGrams: 250 | 500 | 1000;
  quantity: number;
}

export function priceForWeight(product: PickleProduct, weightGrams: number): number {
  if (weightGrams === 500) return product.price500g;
  if (weightGrams === 1000) return product.price1kg;
  return product.price250g;
}

export function formatInr(amount: number): string {
  return `₹${Math.round(amount).toLocaleString("en-IN")}`;
}

export function formatOrderDate(ts?: Timestamp | null): string {
  if (!ts) return "Just now";
  const date = ts.toDate();
  return date.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}
