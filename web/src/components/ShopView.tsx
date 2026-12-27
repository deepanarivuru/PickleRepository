import { useMemo, useState } from "react";
import {
  Clock,
  Droplets,
  Flame,
  Minus,
  Plus,
  Search,
  ShoppingBag,
  X,
} from "lucide-react";
import {
  formatInr,
  priceForWeight,
  resolveImageSrc,
  type PickleProduct,
  type SpiceLevel,
} from "../lib/types";
import { DietaryBadge, SpiceMeter } from "./Badges";

type FilterKey = "all" | "veg" | "non_veg" | "featured";

export function ShopView({
  products,
  loading,
  isOwner,
  onSeedCatalog,
  onAddToCart,
}: {
  products: PickleProduct[];
  loading: boolean;
  isOwner: boolean;
  onSeedCatalog: () => void;
  onAddToCart: (
    pickle: PickleProduct,
    weightGrams: 250 | 500 | 1000,
    quantity: number
  ) => void;
}) {
  const [filter, setFilter] = useState<FilterKey>("all");
  const [spice, setSpice] = useState<SpiceLevel | null>(null);
  const [query, setQuery] = useState("");
  const [activeProduct, setActiveProduct] = useState<PickleProduct | null>(null);
  const [selectedWeight, setSelectedWeight] = useState<250 | 500 | 1000>(500);
  const [detailQty, setDetailQty] = useState(1);

  const visibleProducts = useMemo(() => {
    const q = query.trim().toLowerCase();
    return products.filter((p) => {
      if (!p.available) return false;
      if (filter === "veg" && p.category !== "veg") return false;
      if (filter === "non_veg" && p.category !== "non_veg") return false;
      if (filter === "featured" && !p.featured) return false;
      if (spice && p.spiceLevel !== spice) return false;
      if (
        q &&
        !p.name.toLowerCase().includes(q) &&
        !p.description.toLowerCase().includes(q)
      ) {
        return false;
      }
      return true;
    });
  }, [products, filter, spice, query]);

  const openDetail = (p: PickleProduct) => {
    setActiveProduct(p);
    setSelectedWeight(500);
    setDetailQty(1);
  };

  return (
    <div className="space-y-6">
      {/* Hero Banner */}
      <section className="relative overflow-hidden rounded-3xl bg-espresso text-white shadow-sm">
        <img
          src="/images/hero_pickles.jpg"
          alt="Deepa Pickles handmade spread"
          className="h-56 w-full object-cover opacity-85 sm:h-64"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-espresso/90 via-espresso/55 to-transparent" />
        <div className="absolute inset-0 flex flex-col justify-center p-6 sm:p-10">
          <span className="w-fit rounded-full bg-turmeric px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-white">
            Fresh Batch · Free Delivery ₹999+
          </span>
          <h2 className="mt-3 max-w-md font-display text-3xl font-bold leading-tight sm:text-4xl">
            Authentic Veg &amp; Non-Veg Pickles
          </h2>
          <p className="mt-2 max-w-md text-sm text-white/90 sm:text-base">
            Hand-pounded spices, sun-dried Guntur chilies, and pure cold-pressed sesame oil.
          </p>
        </div>
      </section>

      {/* Search & Filters */}
      <section className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div className="relative w-full lg:max-w-sm">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-spice" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search chicken, prawn, mango avakai..."
            className="w-full rounded-2xl border border-[#EAE0D2] bg-white py-2.5 pl-10 pr-4 text-sm outline-none focus:border-crimson"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {(
            [
              ["all", "All"],
              ["veg", "Veg"],
              ["non_veg", "Non-Veg"],
              ["featured", "Bestsellers"],
            ] as [FilterKey, string][]
          ).map(([key, label]) => {
            const active = filter === key;
            const cls =
              key === "veg"
                ? active
                  ? "bg-curry/15 text-curry border-curry/50"
                  : "bg-white text-spice border-[#EAE0D2]"
                : key === "non_veg"
                  ? active
                    ? "bg-crimson/15 text-crimson border-crimson/50"
                    : "bg-white text-spice border-[#EAE0D2]"
                  : active
                    ? "bg-crimson text-white border-crimson"
                    : "bg-white text-spice border-[#EAE0D2]";
            return (
              <button
                key={key}
                type="button"
                onClick={() => setFilter(key)}
                className={`rounded-full border px-4 py-1.5 text-xs font-bold transition ${cls}`}
              >
                {label}
              </button>
            );
          })}

          <div className="mx-1 hidden h-5 w-px bg-[#DBCBB8] sm:block" />

          {(["mild", "medium", "fiery"] as SpiceLevel[]).map((level) => {
            const active = spice === level;
            return (
              <button
                key={level}
                type="button"
                onClick={() => setSpice(active ? null : level)}
                className={`inline-flex items-center gap-1 rounded-full border px-3 py-1.5 text-xs font-semibold capitalize transition ${
                  active
                    ? "border-turmeric bg-turmeric/20 text-[#7A5000]"
                    : "border-[#EAE0D2] bg-white text-spice"
                }`}
              >
                <Flame className="h-3.5 w-3.5" />
                {level}
              </button>
            );
          })}
        </div>
      </section>

      {/* Product Grid */}
      {loading ? (
        <div className="py-16 text-center text-sm text-spice">
          Loading fresh pickle jars...
        </div>
      ) : visibleProducts.length === 0 ? (
        <div className="rounded-3xl border border-[#EAE0D2] bg-white p-10 text-center">
          <h3 className="font-display text-xl font-semibold text-espresso">
            {products.length === 0
              ? "Your pickle shelf is warming up"
              : "No pickles match your filter"}
          </h3>
          <p className="mt-2 text-sm text-spice">
            {products.length === 0 && isOwner
              ? "Load the 8 curated veg & non-veg pickle varieties in one click."
              : products.length === 0
                ? "Fresh batches are being stocked. Please check back shortly!"
                : "Try switching Veg / Non-Veg or clearing your search."}
          </p>
          {products.length === 0 && isOwner ? (
            <button
              type="button"
              onClick={onSeedCatalog}
              className="mt-5 rounded-xl bg-crimson px-5 py-2.5 text-sm font-bold text-white hover:bg-[#8E2322]"
            >
              Load Starter Pickle Menu
            </button>
          ) : (
            products.length > 0 && (
              <button
                type="button"
                onClick={() => {
                  setFilter("all");
                  setSpice(null);
                  setQuery("");
                }}
                className="mt-5 rounded-xl bg-crimson px-5 py-2.5 text-sm font-bold text-white"
              >
                Show All Pickles
              </button>
            )
          )}
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
          {visibleProducts.map((product) => {
            const inStock = product.stockQty > 0;
            return (
              <article
                key={product.id}
                onClick={() => openDetail(product)}
                className="group flex cursor-pointer flex-col overflow-hidden rounded-3xl border border-[#EAE0D2] bg-white shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
              >
                <div className="relative aspect-[4/3] overflow-hidden bg-sand">
                  <img
                    src={resolveImageSrc(product.imageKey)}
                    alt={product.name}
                    className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                  />
                  <div className="absolute left-3 top-3">
                    <DietaryBadge category={product.category} />
                  </div>
                  {product.featured && (
                    <span className="absolute right-3 top-3 rounded-full bg-turmeric px-2.5 py-0.5 text-[11px] font-bold text-white">
                      Best
                    </span>
                  )}
                  {!inStock && (
                    <div className="absolute inset-0 flex items-center justify-center bg-espresso/55 text-sm font-bold text-white">
                      Sold Out
                    </div>
                  )}
                </div>

                <div className="flex flex-1 flex-col p-4">
                  <SpiceMeter level={product.spiceLevel} />
                  <h3 className="mt-1.5 font-display text-lg font-semibold leading-snug text-espresso">
                    {product.name}
                  </h3>
                  <p className="mt-1 line-clamp-2 flex-1 text-xs text-spice">
                    {product.description}
                  </p>
                  <div className="mt-4 flex items-center justify-between">
                    <div>
                      <div className="tabular-nums text-lg font-bold text-crimson">
                        {formatInr(product.price250g)}
                      </div>
                      <div className="text-[11px] text-spice">250g jar</div>
                    </div>
                    <button
                      type="button"
                      disabled={!inStock}
                      onClick={(e) => {
                        e.stopPropagation();
                        onAddToCart(product, 250, 1);
                      }}
                      className="flex h-10 w-10 items-center justify-center rounded-full bg-crimson text-white shadow-sm transition hover:bg-[#8E2322] disabled:bg-[#DBCBB8]"
                      aria-label={`Quick add ${product.name}`}
                    >
                      <Plus className="h-5 w-5" />
                    </button>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}

      {/* Product Detail Modal */}
      {activeProduct && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-espresso/50 p-4 backdrop-blur-xs"
          onClick={() => setActiveProduct(null)}
        >
          <div
            className="max-h-[90vh] w-full max-w-xl overflow-y-auto rounded-3xl bg-white p-5 shadow-xl sm:p-6"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="relative overflow-hidden rounded-2xl">
              <img
                src={resolveImageSrc(activeProduct.imageKey)}
                alt={activeProduct.name}
                className="aspect-[4/3] w-full object-cover"
              />
              <div className="absolute left-3 top-3">
                <DietaryBadge category={activeProduct.category} showLabel />
              </div>
              <button
                type="button"
                onClick={() => setActiveProduct(null)}
                className="absolute right-3 top-3 flex h-9 w-9 items-center justify-center rounded-full bg-white/90 text-espresso shadow"
                aria-label="Close"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-4 flex items-center justify-between">
              <SpiceMeter level={activeProduct.spiceLevel} />
              <span
                className={`text-xs font-bold ${
                  activeProduct.stockQty <= 0
                    ? "text-red-600"
                    : activeProduct.stockQty <= 8
                      ? "text-[#9A6600]"
                      : "text-curry"
                }`}
              >
                {activeProduct.stockQty <= 0
                  ? "Out of Stock"
                  : activeProduct.stockQty <= 8
                    ? `Only ${activeProduct.stockQty} jars left`
                    : `${activeProduct.stockQty} jars fresh`}
              </span>
            </div>

            <h3 className="mt-2 font-display text-2xl font-bold text-espresso">
              {activeProduct.name}
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-spice">
              {activeProduct.description}
            </p>

            <div className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <div className="flex items-center gap-2 rounded-xl bg-cream px-3 py-2.5">
                <Droplets className="h-4 w-4 shrink-0 text-turmeric" />
                {activeProduct.oilType}
              </div>
              <div className="flex items-center gap-2 rounded-xl bg-cream px-3 py-2.5">
                <Clock className="h-4 w-4 shrink-0 text-crimson" />
                {activeProduct.shelfLifeDays} days shelf life
              </div>
            </div>

            <div className="mt-5">
              <div className="mb-2 text-sm font-semibold text-espresso">
                Select Jar Size
              </div>
              <div className="grid grid-cols-3 gap-2.5">
                {([250, 500, 1000] as const).map((grams) => {
                  const selected = selectedWeight === grams;
                  return (
                    <button
                      key={grams}
                      type="button"
                      onClick={() => setSelectedWeight(grams)}
                      className={`rounded-xl border-2 py-2.5 text-center transition ${
                        selected
                          ? "border-crimson bg-[#FDE6E1] text-crimson"
                          : "border-[#EAE0D2] bg-white text-espresso"
                      }`}
                    >
                      <div className="text-sm font-bold">
                        {grams === 1000 ? "1 kg" : `${grams}g`}
                      </div>
                      <div className="tabular-nums text-xs font-semibold text-spice">
                        {formatInr(priceForWeight(activeProduct, grams))}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="mt-5 flex items-center gap-3">
              <div className="flex items-center rounded-xl bg-sand/70">
                <button
                  type="button"
                  onClick={() => setDetailQty((q) => Math.max(1, q - 1))}
                  className="p-3 text-espresso hover:text-crimson"
                  aria-label="Decrease quantity"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <span className="w-8 text-center text-sm font-bold tabular-nums">
                  {detailQty}
                </span>
                <button
                  type="button"
                  onClick={() =>
                    setDetailQty((q) =>
                      Math.min(Math.max(1, activeProduct.stockQty), q + 1)
                    )
                  }
                  className="p-3 text-espresso hover:text-crimson"
                  aria-label="Increase quantity"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
              <button
                type="button"
                disabled={activeProduct.stockQty <= 0}
                onClick={() => {
                  onAddToCart(activeProduct, selectedWeight, detailQty);
                  setActiveProduct(null);
                }}
                className="flex flex-1 items-center justify-center gap-2 rounded-xl bg-crimson py-3.5 text-sm font-bold text-white transition hover:bg-[#8E2322] disabled:bg-[#DBCBB8]"
              >
                <ShoppingBag className="h-4 w-4" />
                {activeProduct.stockQty > 0
                  ? `Add · ${formatInr(
                      priceForWeight(activeProduct, selectedWeight) * detailQty
                    )}`
                  : "Out of Stock"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
