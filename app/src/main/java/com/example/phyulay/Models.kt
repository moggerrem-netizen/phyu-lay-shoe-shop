package com.example.phyulay

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val role: String = "staff",
    val shopId: String = ""
)

data class Product(
    val id: String = "",
    val name: String = "",
    val price: Int = 0,
    val size: String = "",
    val stock: Int = 0,
    val barcode: String = "",
    val brand: String = ""
)

data class SaleItem(
    val productId: String = "",
    val name: String = "",
    val size: String = "",
    val price: Int = 0,
    val qty: Int = 0
)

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
    val timestamp: Long = System.currentTimeMillis()
)
