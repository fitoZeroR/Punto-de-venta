package com.example.data

import kotlinx.coroutines.flow.Flow
import androidx.room.withTransaction

class VentasRepository(private val db: VentasDatabase) {
    private val productDao = db.productDao()
    private val saleDao = db.saleDao()

    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val allSalesWithItems: Flow<List<SaleWithItems>> = saleDao.getAllSalesWithItems()

    // Create a new product
    suspend fun insertProduct(product: Product) {
        productDao.insertProduct(product)
    }

    // Update product info
    suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product)
    }

    // Delete a product
    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product)
    }

    // Sell list of products and adjust stocks
    suspend fun registerSale(
        customerName: String,
        paymentMethod: String,
        itemsToSell: List<CartItem>
    ): Boolean {
        if (itemsToSell.isEmpty()) return false

        // Compute total amount
        val totalAmount = itemsToSell.sumOf { it.product.price * it.quantity }

        // Use custom Room transaction support or sequential execution
        // To be safe and compliant with both Room's withTransaction extension and thread safety, 
        // we can proceed with a transaction block.
        try {
            db.withTransaction {
                // 1. Insert Sale record
                val sale = Sale(
                    timestamp = System.currentTimeMillis(),
                    totalAmount = totalAmount,
                    paymentMethod = paymentMethod,
                    customerName = customerName
                )
                val saleId = saleDao.insertSale(sale).toInt()

                // 2. Prepare and insert sale items, plus decrement product stocks
                val saleItems = mutableListOf<SaleItem>()
                for (cartItem in itemsToSell) {
                    val product = cartItem.product
                    val currentDbProduct = productDao.getProductById(product.id)
                    if (currentDbProduct != null) {
                        // Calculate new stock (clamped to minimum of 0)
                        val newStock = (currentDbProduct.stock - cartItem.quantity).coerceAtLeast(0)
                        productDao.updateProductStock(product.id, newStock)
                    }

                    saleItems.add(
                        SaleItem(
                            saleId = saleId,
                            productId = product.id,
                            productName = product.name,
                            quantity = cartItem.quantity,
                            priceUnit = product.price
                        )
                    )
                }

                saleDao.insertSaleItems(saleItems)
            }
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    suspend fun deleteSale(saleId: Int) {
        saleDao.deleteSale(saleId)
    }
}

// Helper class for UI cart/sale creation
data class CartItem(
    val product: Product,
    var quantity: Int
)
