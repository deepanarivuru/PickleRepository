package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val FREE_DELIVERY_THRESHOLD_INR = 999
const val STANDARD_DELIVERY_FEE_INR = 60

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PickleCategory(val wireValue: String, val label: String) {
    VEG("veg", "Veg"),
    NON_VEG("non_veg", "Non-Veg");

    companion object {
        fun fromWire(raw: String?): PickleCategory =
            entries.firstOrNull { it.wireValue == raw } ?: VEG
    }
}

enum class SpiceLevel(val wireValue: String, val label: String, val flames: Int) {
    MILD("mild", "Mild", 1),
    MEDIUM("medium", "Medium", 2),
    FIERY("fiery", "Fiery", 3);

    companion object {
        fun fromWire(raw: String?): SpiceLevel =
            entries.firstOrNull { it.wireValue == raw } ?: MEDIUM
    }
}

enum class OrderStatus(val wireValue: String, val label: String, val stepIndex: Int) {
    PLACED("placed", "Placed", 0),
    PACKING("packing", "Packing", 1),
    OUT_FOR_DELIVERY("out_for_delivery", "Out for Delivery", 2),
    DELIVERED("delivered", "Delivered", 3),
    CANCELLED("cancelled", "Cancelled", -1);

    companion object {
        fun fromWire(raw: String?): OrderStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PLACED
    }
}

enum class PickleImagePreset(
    val key: String,
    val label: String,
    @DrawableRes val resId: Int
) {
    CHICKEN("chicken_pickle", "Chicken Pickle", R.drawable.img_chicken_pickle),
    PRAWN("prawn_pickle", "Prawn Pickle", R.drawable.img_prawn_pickle),
    MANGO("mango_avakai", "Mango Avakai", R.drawable.img_mango_avakai),
    MUTTON("gongura_mutton", "Gongura Mutton", R.drawable.img_gongura_mutton),
    HERO("hero_pickles", "Assorted Jars", R.drawable.img_hero_pickles);

    companion object {
        @DrawableRes
        fun resolveResId(key: String?): Int =
            entries.firstOrNull { it.key == key }?.resId ?: R.drawable.img_hero_pickles
    }
}

@Keep
@IgnoreExtraProperties
data class PickleProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = PickleCategory.VEG.wireValue,
    val description: String = "",
    val spiceLevel: String = SpiceLevel.MEDIUM.wireValue,
    val imageKey: String = PickleImagePreset.MANGO.key,
    val price250g: Long = 0L,
    val price500g: Long = 0L,
    val price1kg: Long = 0L,
    val stockQty: Long = 0L,
    val shelfLifeDays: Long = 90L,
    val oilType: String = "Cold-pressed Sesame Oil",
    val featured: Boolean = false,
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: PickleCategory get() = PickleCategory.fromWire(category)
    val spiceEnum: SpiceLevel get() = SpiceLevel.fromWire(spiceLevel)

    fun priceForWeight(weightGrams: Int): Int = when (weightGrams) {
        500 -> price500g.toInt()
        1000 -> price1kg.toInt()
        else -> price250g.toInt()
    }
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val pickleId: String = "",
    val pickleName: String = "",
    val category: String = PickleCategory.VEG.wireValue,
    val weightGrams: Long = 250L,
    val unitPriceInr: Long = 0L,
    val quantity: Long = 1L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "pickleId" to pickleId,
        "pickleName" to pickleName,
        "category" to category,
        "weightGrams" to weightGrams,
        "unitPriceInr" to unitPriceInr,
        "quantity" to quantity
    )
}

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerEmail: String = "",
    val customerName: String = "",
    val phone: String = "",
    val deliveryAddress: String = "",
    val notes: String? = null,
    val items: List<OrderLineItem> = emptyList(),
    val subtotalInr: Long = 0L,
    val deliveryFeeInr: Long = 0L,
    val totalInr: Long = 0L,
    val status: String = OrderStatus.PLACED.wireValue,
    val paymentMethod: String = "cod_upi",
    val stockDeducted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus get() = OrderStatus.fromWire(status)
    val totalJars: Int get() = items.sumOf { it.quantity.toInt() }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String? = null,
    val defaultAddress: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val pickle: PickleProduct,
    val weightGrams: Int,
    val quantity: Int
) {
    val key: String get() = "${pickle.id}_$weightGrams"
    val unitPriceInr: Int get() = pickle.priceForWeight(weightGrams)
    val lineTotalInr: Int get() = unitPriceInr * quantity
}

object StarterCatalog {
    fun items(): List<PickleProduct> = listOf(
        PickleProduct(
            id = "andhra_chicken_boneless",
            name = "Andhra Boneless Chicken",
            category = PickleCategory.NON_VEG.wireValue,
            description = "Slow-crisped boneless chicken folded into fiery Guntur chili powder, roasted garlic, toasted fenugreek, and pure gingelly oil.",
            spiceLevel = SpiceLevel.FIERY.wireValue,
            imageKey = PickleImagePreset.CHICKEN.key,
            price250g = 340,
            price500g = 640,
            price1kg = 1220,
            stockQty = 26,
            shelfLifeDays = 120,
            oilType = "Cold-pressed Sesame Oil",
            featured = true,
            available = true
        ),
        PickleProduct(
            id = "coastal_prawn_pickle",
            name = "Coastal Spicy Prawn",
            category = PickleCategory.NON_VEG.wireValue,
            description = "Plump wild-caught coastal prawns caramelized with crushed garlic, fragrant curry leaves, and tangy lemon-kissed red chili masala.",
            spiceLevel = SpiceLevel.FIERY.wireValue,
            imageKey = PickleImagePreset.PRAWN.key,
            price250g = 420,
            price500g = 790,
            price1kg = 1520,
            stockQty = 18,
            shelfLifeDays = 90,
            oilType = "Cold-pressed Groundnut Oil",
            featured = true,
            available = true
        ),
        PickleProduct(
            id = "gongura_mutton_pickle",
            name = "Gongura Mutton Pickle",
            category = PickleCategory.NON_VEG.wireValue,
            description = "Our signature royal pairing of tender boneless mutton slow-cooked with tangy sun-wilted red sorrel (gongura) leaves and whole spices.",
            spiceLevel = SpiceLevel.MEDIUM.wireValue,
            imageKey = PickleImagePreset.MUTTON.key,
            price250g = 490,
            price500g = 940,
            price1kg = 1820,
            stockQty = 12,
            shelfLifeDays = 90,
            oilType = "Cold-pressed Sesame Oil",
            featured = true,
            available = true
        ),
        PickleProduct(
            id = "classic_mango_avakai",
            name = "Classic Mango Avakai",
            category = PickleCategory.VEG.wireValue,
            description = "Heirloom Andhra raw mango cubes cured with hand-pounded mustard powder, bright red Guntur chilies, garlic cloves, and golden sesame oil.",
            spiceLevel = SpiceLevel.MEDIUM.wireValue,
            imageKey = PickleImagePreset.MANGO.key,
            price250g = 210,
            price500g = 390,
            price1kg = 740,
            stockQty = 35,
            shelfLifeDays = 365,
            oilType = "Cold-pressed Sesame Oil",
            featured = true,
            available = true
        ),
        PickleProduct(
            id = "natu_kodi_country_chicken",
            name = "Country Chicken (Natu Kodi)",
            category = PickleCategory.NON_VEG.wireValue,
            description = "Rustic farm-raised boneless chicken marinated overnight with roasted coriander, clove, cinnamon, and spicy chili oil.",
            spiceLevel = SpiceLevel.FIERY.wireValue,
            imageKey = PickleImagePreset.CHICKEN.key,
            price250g = 390,
            price500g = 740,
            price1kg = 1420,
            stockQty = 15,
            shelfLifeDays = 100,
            oilType = "Cold-pressed Sesame Oil",
            featured = false,
            available = true
        ),
        PickleProduct(
            id = "garlic_avakai_veg",
            name = "Vellulli Garlic Avakai",
            category = PickleCategory.VEG.wireValue,
            description = "Sweet-savory whole garlic pearls pickled with tangy raw mango slivers, freshly ground mustard, and rich gingelly oil.",
            spiceLevel = SpiceLevel.MILD.wireValue,
            imageKey = PickleImagePreset.MANGO.key,
            price250g = 220,
            price500g = 410,
            price1kg = 780,
            stockQty = 28,
            shelfLifeDays = 240,
            oilType = "Cold-pressed Sesame Oil",
            featured = false,
            available = true
        ),
        PickleProduct(
            id = "family_combo_trio",
            name = "Festive Trio Gift Box",
            category = PickleCategory.NON_VEG.wireValue,
            description = "Curated tasting box uniting our beloved Mango Avakai, Boneless Chicken, and Coastal Prawn jars—ideal for gifting and family feasts.",
            spiceLevel = SpiceLevel.MEDIUM.wireValue,
            imageKey = PickleImagePreset.HERO.key,
            price250g = 690,
            price500g = 1290,
            price1kg = 2450,
            stockQty = 10,
            shelfLifeDays = 90,
            oilType = "Cold-pressed Sesame Oil",
            featured = true,
            available = true
        ),
        PickleProduct(
            id = "gongura_veg_pachadi",
            name = "Tangy Gongura (Veg)",
            category = PickleCategory.VEG.wireValue,
            description = "Traditional vegetarian sorrel leaf pickle tempered with roasted fenugreek, whole dried chilies, mustard seeds, and garlic.",
            spiceLevel = SpiceLevel.MEDIUM.wireValue,
            imageKey = PickleImagePreset.MUTTON.key,
            price250g = 195,
            price500g = 360,
            price1kg = 680,
            stockQty = 30,
            shelfLifeDays = 180,
            oilType = "Cold-pressed Sesame Oil",
            featured = false,
            available = true
        )
    )
}
