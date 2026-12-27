import { useMemo, useState } from "react";
import {
  AlertTriangle,
  IndianRupee,
  Minus,
  Package,
  Pencil,
  Plus,
  Sparkles,
  Trash2,
  Truck,
  X,
} from "lucide-react";
import {
  IMAGE_PRESETS,
  formatInr,
  formatOrderDate,
  resolveImageSrc,
  type CustomerOrder,
  type OrderStatus,
  type PickleCategory,
  type PickleProduct,
  type SpiceLevel,
} from "../lib/types";
import { DietaryBadge, StatusPill, statusLabel } from "./Badges";

type OwnerTab = "overview" | "orders" | "inventory";

export function OwnerDashboard({
  products,
  orders,
  busy,
  onSeedCatalog,
  onSaveProduct,
  onDeleteProduct,
  onAdjustStock,
  onUpdateOrderStatus,
}: {
  products: PickleProduct[];
  orders: CustomerOrder[];
  busy: boolean;
  onSeedCatalog: () => void;
  onSaveProduct: (
    data: Omit<PickleProduct, "createdAt" | "updatedAt">,
    isNew: boolean
  ) => Promise<void>;
  onDeleteProduct: (id: string) => Promise<void>;
  onAdjustStock: (id: string, qty: number) => Promise<void>;
  onUpdateOrderStatus: (order: CustomerOrder, status: OrderStatus) => Promise<void>;
}) {
  const [tab, setTab] = useState<OwnerTab>("overview");
  const [statusFilter, setStatusFilter] = useState<OrderStatus | "all">("all");
  const [editorOpen, setEditorOpen] = useState(false);
  const [editing, setEditing] = useState<PickleProduct | null>(null);

  const metrics = useMemo(() => {
    const live = orders.filter((o) => o.status !== "cancelled");
    let vegRev = 0;
    let nonVegRev = 0;
    let jarsSold = 0;
    live.forEach((o) => {
      o.items.forEach((item) => {
        jarsSold += item.quantity;
        const line = item.unitPriceInr * item.quantity;
        if (item.category === "veg") vegRev += line;
        else nonVegRev += line;
      });
    });
    return {
      totalRevenue: live.reduce((s, o) => s + o.totalInr, 0),
      activeOrders: orders.filter(
        (o) =>
          o.status === "placed" ||
          o.status === "packing" ||
          o.status === "out_for_delivery"
      ).length,
      jarsSold,
      lowStockCount: products.filter((p) => p.stockQty <= 8).length,
      vegRev,
      nonVegRev,
    };
  }, [products, orders]);

  const openNew = () => {
    setEditing(null);
    setEditorOpen(true);
  };

  const openEdit = (p: PickleProduct) => {
    setEditing(p);
    setEditorOpen(true);
  };

  const filteredOrders =
    statusFilter === "all"
      ? orders
      : orders.filter((o) => o.status === statusFilter);

  const totalSplit = Math.max(1, metrics.vegRev + metrics.nonVegRev);
  const vegPct = (metrics.vegRev / totalSplit) * 100;
  const nonVegPct = metrics.vegRev + metrics.nonVegRev === 0 ? 0 : 100 - vegPct;

  return (
    <div className="mx-auto max-w-5xl space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-display text-2xl font-bold text-espresso">
            Owner Backend
          </h2>
          <p className="text-xs text-spice">
            Track revenue, manage customer orders &amp; jar stock in real time
          </p>
        </div>
        <button
          type="button"
          onClick={openNew}
          className="inline-flex items-center gap-1.5 rounded-xl bg-crimson px-4 py-2.5 text-sm font-bold text-white hover:bg-[#8E2322]"
        >
          <Plus className="h-4 w-4" />
          Add Jar
        </button>
      </div>

      {/* Tabs */}
      <div className="grid grid-cols-3 rounded-2xl bg-sand/70 p-1">
        {(
          [
            ["overview", "Overview"],
            ["orders", `Orders (${orders.length})`],
            ["inventory", `Inventory (${products.length})`],
          ] as [OwnerTab, string][]
        ).map(([k, label]) => (
          <button
            key={k}
            type="button"
            onClick={() => setTab(k)}
            className={`rounded-xl py-2.5 text-sm font-semibold transition ${
              tab === k
                ? "bg-white text-crimson shadow-sm"
                : "text-spice hover:text-espresso"
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === "overview" && (
        <div className="space-y-4">
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            <KpiCard
              title="Total Revenue"
              value={formatInr(metrics.totalRevenue)}
              icon={<IndianRupee className="h-4 w-4 text-crimson" />}
            />
            <KpiCard
              title="Active Orders"
              value={String(metrics.activeOrders)}
              icon={<Truck className="h-4 w-4 text-turmeric" />}
            />
            <KpiCard
              title="Jars Sold"
              value={String(metrics.jarsSold)}
              icon={<Package className="h-4 w-4 text-curry" />}
            />
            <KpiCard
              title="Low Stock"
              value={String(metrics.lowStockCount)}
              icon={
                <AlertTriangle
                  className={`h-4 w-4 ${
                    metrics.lowStockCount > 0 ? "text-red-600" : "text-curry"
                  }`}
                />
              }
            />
          </div>

          <div className="space-y-3 rounded-3xl border border-[#EAE0D2] bg-white p-5">
            <h3 className="font-semibold text-espresso">
              Veg vs Non-Veg Sales Split
            </h3>
            <div className="flex h-3.5 w-full overflow-hidden rounded-full bg-sand/70">
              {vegPct > 0 && (
                <div style={{ width: `${vegPct}%` }} className="bg-curry" />
              )}
              {nonVegPct > 0 && (
                <div style={{ width: `${nonVegPct}%` }} className="bg-crimson" />
              )}
            </div>
            <div className="flex justify-between text-sm font-bold tabular-nums">
              <span className="text-curry">Veg: {formatInr(metrics.vegRev)}</span>
              <span className="text-crimson">
                Non-Veg: {formatInr(metrics.nonVegRev)}
              </span>
            </div>
          </div>

          {products.length === 0 && (
            <div className="space-y-3 rounded-3xl bg-[#FBF0D5] p-5 text-[#3E2800]">
              <h3 className="font-display text-lg font-bold">
                Start with 8 Ready Pickles
              </h3>
              <p className="text-sm">
                Populate Chicken, Prawn, Gongura Mutton, Mango Avakai, Garlic Avakai,
                and Gift Trio jars with curated photos and INR pricing.
              </p>
              <button
                type="button"
                disabled={busy}
                onClick={onSeedCatalog}
                className="inline-flex items-center gap-2 rounded-xl bg-crimson px-5 py-2.5 text-sm font-bold text-white"
              >
                <Sparkles className="h-4 w-4" />
                {busy ? "Seeding..." : "Seed Starter Catalog"}
              </button>
            </div>
          )}

          {metrics.lowStockCount > 0 && (
            <div className="space-y-2.5">
              <h3 className="font-semibold text-red-700">
                Low Stock Alerts ({metrics.lowStockCount})
              </h3>
              {products
                .filter((p) => p.stockQty <= 8)
                .map((p) => (
                  <InventoryRow
                    key={p.id}
                    product={p}
                    onAdjust={onAdjustStock}
                    onEdit={() => openEdit(p)}
                  />
                ))}
            </div>
          )}
        </div>
      )}

      {tab === "orders" && (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-2">
            {(
              [
                "all",
                "placed",
                "packing",
                "out_for_delivery",
                "delivered",
                "cancelled",
              ] as const
            ).map((s) => (
              <button
                key={s}
                type="button"
                onClick={() => setStatusFilter(s)}
                className={`rounded-full border px-3.5 py-1 text-xs font-bold capitalize ${
                  statusFilter === s
                    ? "border-crimson bg-crimson text-white"
                    : "border-[#EAE0D2] bg-white text-spice"
                }`}
              >
                {s === "all" ? "All" : statusLabel(s)}
              </button>
            ))}
          </div>

          {filteredOrders.length === 0 ? (
            <p className="py-10 text-center text-sm text-spice">
              No orders in this status yet.
            </p>
          ) : (
            filteredOrders.map((order) => {
              const next: OrderStatus | null =
                order.status === "placed"
                  ? "packing"
                  : order.status === "packing"
                    ? "out_for_delivery"
                    : order.status === "out_for_delivery"
                      ? "delivered"
                      : null;
              return (
                <div
                  key={order.id}
                  className="space-y-3 rounded-3xl border border-[#EAE0D2] bg-white p-5"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <div className="font-bold text-espresso">
                        #{order.id.slice(-6).toUpperCase()} · {order.customerName}
                      </div>
                      <div className="text-xs text-spice">
                        {order.phone} · {formatOrderDate(order.createdAt)}
                      </div>
                    </div>
                    <StatusPill status={order.status} />
                  </div>
                  <p className="text-xs text-spice">{order.deliveryAddress}</p>
                  {order.notes && (
                    <p className="text-xs font-medium text-[#8A5D0A]">
                      Note: {order.notes}
                    </p>
                  )}
                  <div className="space-y-1.5 border-y border-[#EAE0D2] py-2.5 text-xs">
                    {order.items.map((item, i) => (
                      <div
                        key={`${item.pickleId}_${i}`}
                        className="flex items-center justify-between"
                      >
                        <span className="inline-flex items-center gap-1.5">
                          <DietaryBadge category={item.category} />
                          {item.pickleName} (
                          {item.weightGrams === 1000
                            ? "1 kg"
                            : `${item.weightGrams}g`}
                          ) × {item.quantity}
                        </span>
                        <span className="tabular-nums font-semibold">
                          {formatInr(item.unitPriceInr * item.quantity)}
                        </span>
                      </div>
                    ))}
                  </div>
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="tabular-nums text-lg font-bold text-crimson">
                        {formatInr(order.totalInr)}
                      </div>
                      <div className="text-[11px] text-spice">
                        {order.stockDeducted ? "Stock deducted" : "Stock pending"}
                      </div>
                    </div>
                    <div className="flex gap-2">
                      {order.status === "placed" && (
                        <button
                          type="button"
                          onClick={() => onUpdateOrderStatus(order, "cancelled")}
                          className="rounded-xl border border-[#DBCBB8] px-3.5 py-2 text-xs font-semibold hover:bg-sand/40"
                        >
                          Cancel
                        </button>
                      )}
                      {next && (
                        <button
                          type="button"
                          onClick={() => onUpdateOrderStatus(order, next)}
                          className="rounded-xl bg-crimson px-4 py-2 text-xs font-bold text-white hover:bg-[#8E2322]"
                        >
                          {next === "packing" && !order.stockDeducted
                            ? "Pack & Deduct"
                            : `Mark ${statusLabel(next)}`}
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })
          )}
        </div>
      )}

      {tab === "inventory" && (
        <div className="space-y-3">
          {products.length === 0 ? (
            <button
              type="button"
              disabled={busy}
              onClick={onSeedCatalog}
              className="w-full rounded-xl border border-crimson py-3 text-sm font-bold text-crimson"
            >
              Seed 8 Starter Pickles
            </button>
          ) : (
            products.map((p) => (
              <InventoryRow
                key={p.id}
                product={p}
                onAdjust={onAdjustStock}
                onEdit={() => openEdit(p)}
              />
            ))
          )}
        </div>
      )}

      {editorOpen && (
        <ProductEditorModal
          existing={editing}
          saving={busy}
          onClose={() => setEditorOpen(false)}
          onSave={async (data, isNew) => {
            await onSaveProduct(data, isNew);
            setEditorOpen(false);
          }}
          onDelete={
            editing
              ? async () => {
                  await onDeleteProduct(editing.id);
                  setEditorOpen(false);
                }
              : undefined
          }
        />
      )}
    </div>
  );
}

function KpiCard({
  title,
  value,
  icon,
}: {
  title: string;
  value: string;
  icon: React.ReactNode;
}) {
  return (
    <div className="rounded-2xl border border-[#EAE0D2] bg-white p-4">
      <div className="flex items-center justify-between text-xs font-semibold text-spice">
        <span>{title}</span>
        {icon}
      </div>
      <div className="mt-2 tabular-nums font-display text-2xl font-bold text-espresso">
        {value}
      </div>
    </div>
  );
}

function InventoryRow({
  product,
  onAdjust,
  onEdit,
}: {
  product: PickleProduct;
  onAdjust: (id: string, qty: number) => void;
  onEdit: () => void;
}) {
  const isLow = product.stockQty <= 8;
  return (
    <div
      className={`flex flex-wrap items-center gap-3 rounded-2xl border bg-white p-3.5 ${
        isLow ? "border-red-300" : "border-[#EAE0D2]"
      }`}
    >
      <img
        src={resolveImageSrc(product.imageKey)}
        alt={product.name}
        className="h-14 w-14 rounded-xl object-cover"
      />
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-2">
          <DietaryBadge category={product.category} />
          <span className="truncate text-sm font-bold text-espresso">
            {product.name}
          </span>
        </div>
        <div className="tabular-nums text-xs text-spice">
          {formatInr(product.price250g)} / {formatInr(product.price500g)} /{" "}
          {formatInr(product.price1kg)}
        </div>
        <div
          className={`text-xs font-bold ${isLow ? "text-red-600" : "text-curry"}`}
        >
          {isLow
            ? `Low stock: ${product.stockQty} jars`
            : `${product.stockQty} jars in stock`}
        </div>
      </div>
      <div className="flex items-center gap-1">
        <button
          type="button"
          onClick={() => onAdjust(product.id, Math.max(0, product.stockQty - 1))}
          className="rounded-lg bg-sand/70 p-2 hover:bg-sand"
          aria-label="Decrease stock"
        >
          <Minus className="h-4 w-4" />
        </button>
        <button
          type="button"
          onClick={() => onAdjust(product.id, product.stockQty + 5)}
          className="rounded-lg bg-sand/70 p-2 hover:bg-sand"
          aria-label="Restock +5"
        >
          <Plus className="h-4 w-4" />
        </button>
        <button
          type="button"
          onClick={onEdit}
          className="rounded-lg bg-sand/70 p-2 hover:bg-sand"
          aria-label={`Edit ${product.name}`}
        >
          <Pencil className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}

function ProductEditorModal({
  existing,
  saving,
  onClose,
  onSave,
  onDelete,
}: {
  existing: PickleProduct | null;
  saving: boolean;
  onClose: () => void;
  onSave: (
    data: Omit<PickleProduct, "createdAt" | "updatedAt">,
    isNew: boolean
  ) => Promise<void>;
  onDelete?: () => Promise<void>;
}) {
  const isNew = !existing;
  const [name, setName] = useState(existing?.name ?? "");
  const [description, setDescription] = useState(existing?.description ?? "");
  const [category, setCategory] = useState<PickleCategory>(
    existing?.category ?? "non_veg"
  );
  const [spiceLevel, setSpiceLevel] = useState<SpiceLevel>(
    existing?.spiceLevel ?? "medium"
  );
  const [imageKey, setImageKey] = useState(
    existing?.imageKey ?? "chicken_pickle"
  );
  const [price250g, setPrice250g] = useState(String(existing?.price250g ?? 280));
  const [price500g, setPrice500g] = useState(String(existing?.price500g ?? 540));
  const [price1kg, setPrice1kg] = useState(String(existing?.price1kg ?? 1040));
  const [stockQty, setStockQty] = useState(String(existing?.stockQty ?? 20));
  const [shelfLifeDays, setShelfLifeDays] = useState(
    String(existing?.shelfLifeDays ?? 90)
  );
  const [oilType, setOilType] = useState(
    existing?.oilType ?? "Cold-pressed Sesame Oil"
  );
  const [featured, setFeatured] = useState(existing?.featured ?? false);
  const [available, setAvailable] = useState(existing?.available ?? true);
  const [err, setErr] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(null);
    const p250 = Number(price250g);
    const p500 = Number(price500g);
    const p1k = Number(price1kg);
    const stock = Number(stockQty);
    const shelf = Number(shelfLifeDays);
    if (name.trim().length < 2 || !description.trim()) {
      setErr("Enter both a name and description.");
      return;
    }
    if (p250 <= 0 || p500 <= 0 || p1k <= 0 || stock < 0 || shelf < 1) {
      setErr("Check your INR prices, stock quantity, and shelf life.");
      return;
    }
    await onSave(
      {
        id: existing?.id ?? "",
        name: name.trim(),
        category,
        description: description.trim(),
        spiceLevel,
        imageKey,
        price250g: Math.round(p250),
        price500g: Math.round(p500),
        price1kg: Math.round(p1k),
        stockQty: Math.round(stock),
        shelfLifeDays: Math.round(shelf),
        oilType: oilType.trim(),
        featured,
        available,
      },
      isNew
    );
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-espresso/50 p-4"
      onClick={onClose}
    >
      <form
        onSubmit={handleSubmit}
        onClick={(e) => e.stopPropagation()}
        className="max-h-[90vh] w-full max-w-lg space-y-3.5 overflow-y-auto rounded-3xl bg-white p-6 shadow-xl"
      >
        <div className="flex items-center justify-between">
          <h3 className="font-display text-xl font-bold">
            {isNew ? "Add New Pickle" : "Edit Pickle"}
          </h3>
          <button type="button" onClick={onClose} aria-label="Close">
            <X className="h-5 w-5" />
          </button>
        </div>

        <div>
          <label className="mb-1.5 block text-xs font-semibold text-spice">
            Jar Photo
          </label>
          <div className="flex gap-2 overflow-x-auto pb-1">
            {IMAGE_PRESETS.map((preset) => (
              <button
                key={preset.key}
                type="button"
                onClick={() => setImageKey(preset.key)}
                className={`shrink-0 rounded-xl border-2 p-1 ${
                  imageKey === preset.key ? "border-crimson" : "border-[#EAE0D2]"
                }`}
              >
                <img
                  src={preset.src}
                  alt={preset.label}
                  className="h-14 w-14 rounded-lg object-cover"
                />
              </button>
            ))}
          </div>
        </div>

        <input
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder="Pickle Name"
          className="w-full rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          required
        />
        <textarea
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          rows={2}
          placeholder="Ingredients & tasting notes"
          className="w-full rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          required
        />
        <div className="grid grid-cols-2 gap-2">
          <select
            value={category}
            onChange={(e) => setCategory(e.target.value as PickleCategory)}
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          >
            <option value="veg">Vegetarian</option>
            <option value="non_veg">Non-Vegetarian</option>
          </select>
          <select
            value={spiceLevel}
            onChange={(e) => setSpiceLevel(e.target.value as SpiceLevel)}
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          >
            <option value="mild">Mild</option>
            <option value="medium">Medium</option>
            <option value="fiery">Fiery</option>
          </select>
        </div>

        <div className="grid grid-cols-3 gap-2">
          <input
            type="number"
            value={price250g}
            onChange={(e) => setPrice250g(e.target.value)}
            placeholder="250g ₹"
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          />
          <input
            type="number"
            value={price500g}
            onChange={(e) => setPrice500g(e.target.value)}
            placeholder="500g ₹"
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          />
          <input
            type="number"
            value={price1kg}
            onChange={(e) => setPrice1kg(e.target.value)}
            placeholder="1kg ₹"
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          />
        </div>

        <div className="grid grid-cols-2 gap-2">
          <input
            type="number"
            value={stockQty}
            onChange={(e) => setStockQty(e.target.value)}
            placeholder="Stock jars"
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          />
          <input
            type="number"
            value={shelfLifeDays}
            onChange={(e) => setShelfLifeDays(e.target.value)}
            placeholder="Shelf life days"
            className="rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
          />
        </div>

        <input
          value={oilType}
          onChange={(e) => setOilType(e.target.value)}
          placeholder="Oil used"
          className="w-full rounded-xl border border-[#DBCBB8] px-3 py-2 text-sm"
        />

        <div className="flex justify-between rounded-xl bg-cream px-3 py-2 text-xs">
          <label className="flex items-center gap-2 font-semibold">
            <input
              type="checkbox"
              checked={featured}
              onChange={(e) => setFeatured(e.target.checked)}
            />
            Bestseller
          </label>
          <label className="flex items-center gap-2 font-semibold">
            <input
              type="checkbox"
              checked={available}
              onChange={(e) => setAvailable(e.target.checked)}
            />
            Visible on Shop
          </label>
        </div>

        {err && <p className="text-xs font-medium text-red-600">{err}</p>}

        <div className="flex gap-2">
          {onDelete && (
            <button
              type="button"
              onClick={onDelete}
              className="inline-flex items-center gap-1 rounded-xl border border-red-300 px-3 py-2.5 text-xs font-bold text-red-700"
            >
              <Trash2 className="h-4 w-4" />
              Delete
            </button>
          )}
          <button
            type="submit"
            disabled={saving}
            className="flex-1 rounded-xl bg-crimson py-2.5 text-sm font-bold text-white"
          >
            {saving ? "Saving..." : isNew ? "Add Pickle" : "Save Changes"}
          </button>
        </div>
      </form>
    </div>
  );
}
