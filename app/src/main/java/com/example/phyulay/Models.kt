package com.example.phyulay

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "staff",   // "owner" | "staff"
    val shopId: String = ""
)

data class Product(
    val id: String = "",
    val itemCode: String = "",
    val categoryName: String = "",
    val cost: Int = 0,            // Buy price
    val price: Int = 0,           // Sell price
    val size: String = "",
    val color: String = "",
    val stock: Int = 0,
    val typePrefix: String = "M"  // M / W / C
)

data class SaleItem(
    val productId: String = "",
    val itemCode: String = "",
    val categoryName: String = "",
    val size: String = "",
    val color: String = "",
    val cost: Int = 0,
    val price: Int = 0,
    val qty: Int = 0
) {
    fun displayLabel(): String {
        val c = if (color.isNotBlank()) " $color" else ""
        return "$categoryName size-$size$c x$qty"
    }
}

data class Sale(
    val id: String = "",
    val receiptNo: String = "",
    val items: List<SaleItem> = emptyList(),
    val subtotal: Int = 0,
    val discountType: String = "none",
    val discountValue: Int = 0,
    val discountAmount: Int = 0,
    val total: Int = 0,
    val paid: Int = 0,
    val change: Int = 0,
    val paymentMethod: String = "Cash",
    val paymentRef: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class StockLog(
    val id: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val type: String = "NEW",     // NEW | RESTOCK | RETURN
    val itemCode: String = "",
    val categoryName: String = "",
    val size: String = "",
    val color: String = "",
    val qty: Int = 0,
    val cost: Int = 0,
    val price: Int = 0
)
