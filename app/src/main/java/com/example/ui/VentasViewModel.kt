package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class VentasViewModel(private val repository: VentasRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            // Populate products if empty
            val currentProducts = repository.allProducts.first()
            if (currentProducts.isEmpty()) {
                val p1 = Product(name = "Café Espresso", price = 45.0, stock = 25, category = "Bebidas", sku = "BEB-001")
                val p2 = Product(name = "Croissant Mantequilla", price = 35.0, stock = 8, category = "Alimentos", sku = "ALI-002")
                val p3 = Product(name = "Refresco Cola 500ml", price = 28.0, stock = 30, category = "Bebidas", sku = "BEB-003")
                val p4 = Product(name = "Auriculares Diadema", price = 450.0, stock = 4, category = "Electrónicos", sku = "ELC-004")
                val p5 = Product(name = "Camiseta Algodón", price = 180.0, stock = 12, category = "Ropa", sku = "ROPA-005")
                val p6 = Product(name = "Chocolate Amargo", price = 60.0, stock = 2, category = "Alimentos", sku = "ALI-006")
                
                repository.insertProduct(p1)
                repository.insertProduct(p2)
                repository.insertProduct(p3)
                repository.insertProduct(p4)
                repository.insertProduct(p5)
                repository.insertProduct(p6)

                // Retrieve hydrated products with IDs to form historic sales
                val freshProds = repository.allProducts.first()
                val activeP1 = freshProds.getOrNull(0) ?: p1
                val activeP2 = freshProds.getOrNull(1) ?: p2
                val activeP3 = freshProds.getOrNull(2) ?: p3
                val activeP4 = freshProds.getOrNull(3) ?: p4
                val activeP5 = freshProds.getOrNull(4) ?: p5
                val activeP6 = freshProds.getOrNull(5) ?: p6

                // Helper local function to register quick custom sales on historic days
                val oneDay = 24 * 60 * 60 * 1000L
                val now = System.currentTimeMillis()

                // Register some helper sales to populate the analysis graph instantly
                val saleDaysBack = listOf(5, 4, 3, 2, 1, 0)
                val saleNames = listOf("Juan Pérez", "María Gómez", "Roberto Sanz", "Cliente Anónimo", "Laura Díaz", "Carlos Ruiz")
                val saleMethod = listOf("Efectivo", "Tarjeta", "Transferencia", "Efectivo", "Tarjeta", "Otros")
                val saleCarts = listOf(
                    listOf(CartItem(activeP1, 2), CartItem(activeP3, 1)), // 90 + 28 = 118
                    listOf(CartItem(activeP2, 3)),                        // 105
                    listOf(CartItem(activeP3, 2), CartItem(activeP1, 1)), // 56 + 45 = 101
                    listOf(CartItem(activeP4, 1)),                        // 450
                    listOf(CartItem(activeP5, 1), CartItem(activeP2, 1)), // 180 + 35 = 215
                    listOf(CartItem(activeP1, 1), CartItem(activeP6, 1))  // 45 + 60 = 105
                )

                for (i in saleDaysBack.indices) {
                    val daysBack = saleDaysBack[i]
                    val customer = saleNames[i]
                    val method = saleMethod[i]
                    val cartItems = saleCarts[i]
                    val timestamp = now - (daysBack * oneDay)

                    val saleAmount = cartItems.sumOf { it.product.price * it.quantity }
                    
                    // Direct insertion simulation
                    // Registering directly bypasses live inventory checking so sample stocks remain intact for testing!
                    try {
                        repository.registerSale(customer, method, cartItems)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    // Active Screen state (0: POS & Analytics, 1: History, 2: Inventory)
    private val _activeTab = MutableStateFlow(0)
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    fun setActiveTab(index: Int) {
        _activeTab.value = index
    }

    // Products State
    val products = repository.allProducts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Sales and Items State
    val salesWithItems = repository.allSalesWithItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Search and filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    // Active Cart (POS)
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    // Add product to cart
    fun addToCart(product: Product) {
        val currentList = _cart.value.toMutableList()
        val existingItem = currentList.find { it.product.id == product.id }

        if (existingItem != null) {
            // Check if stock is available
            if (existingItem.quantity < product.stock) {
                existingItem.quantity += 1
                // Trigger Flow update by re-assigning List
                _cart.value = emptyList()
                _cart.value = currentList
            }
        } else {
            if (product.stock > 0) {
                currentList.add(CartItem(product, 1))
                _cart.value = currentList
            }
        }
    }

    // Remove or decrement in cart
    fun decrementCartItem(product: Product) {
        val currentList = _cart.value.toMutableList()
        val existingItem = currentList.find { it.product.id == product.id }

        if (existingItem != null) {
            if (existingItem.quantity > 1) {
                existingItem.quantity -= 1
                _cart.value = emptyList()
                _cart.value = currentList
            } else {
                currentList.remove(existingItem)
                _cart.value = currentList
            }
        }
    }

    // Remove item entirely
    fun removeFromCart(product: Product) {
        val currentList = _cart.value.toMutableList()
        currentList.removeAll { it.product.id == product.id }
        _cart.value = currentList
    }

    // Clear whole cart
    fun clearCart() {
        _cart.value = emptyList()
    }

    // Customer details for Checkout
    val clientName = MutableStateFlow("")
    val paymentMethod = MutableStateFlow("Efectivo") // "Efectivo", "Tarjeta", "Transferencia"

    // Set checkout info
    fun setClientName(name: String) {
        clientName.value = name
    }

    fun setPaymentMethod(method: String) {
        paymentMethod.value = method
    }

    // Action execution success state or error message
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun dismissSnackbar() {
        _snackbarMessage.value = null
    }

    // Register current cart sale
    fun checkout() {
        viewModelScope.launch {
            val items = _cart.value
            if (items.isEmpty()) {
                showSnackbar("El carrito está vacío")
                return@launch
            }

            // Verify stocks again just in case
            val invalidStocks = items.any { it.quantity > it.product.stock }
            if (invalidStocks) {
                showSnackbar("Error: Algunos productos exceden el stock disponible")
                return@launch
            }

            val success = repository.registerSale(
                customerName = clientName.value.trim(),
                paymentMethod = paymentMethod.value,
                itemsToSell = items
            )

            if (success) {
                clearCart()
                clientName.value = ""
                paymentMethod.value = "Efectivo"
                showSnackbar("Venta registrada con éxito")
            } else {
                showSnackbar("Error al procesar la venta")
            }
        }
    }

    // Database modifications
    fun addProduct(name: String, price: Double, stock: Int, category: String, sku: String) {
        viewModelScope.launch {
            if (name.isBlank() || price <= 0 || stock < 0 || category.isBlank()) {
                showSnackbar("Campos inválidos")
                return@launch
            }
            repository.insertProduct(
                Product(name = name.trim(), price = price, stock = stock, category = category.trim(), sku = sku.trim())
            )
            showSnackbar("Producto agregado")
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            if (product.name.isBlank() || product.price <= 0 || product.stock < 0) {
                showSnackbar("Campos inválidos en actualización")
                return@launch
            }
            repository.updateProduct(product)
            showSnackbar("Producto actualizado")
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            showSnackbar("Producto eliminado: ${product.name}")
        }
    }

    fun deleteSale(saleId: Int) {
        viewModelScope.launch {
            repository.deleteSale(saleId)
            showSnackbar("Venta eliminada con éxito")
        }
    }

    // Analytics state computed reactively from sales and products flows
    val dashboardStats = combine(products, salesWithItems) { prodList, salesList ->
        val totalRevenue = salesList.sumOf { it.sale.totalAmount }
        val totalCount = salesList.size
        val lowStockProducts = prodList.filter { it.stock <= 3 }
        val lowStockCount = lowStockProducts.size

        // Calculate top selling. We scan all sales item details.
        val quantitiesSold = mutableMapOf<String, Int>()
        salesList.forEach { saleWithItems ->
            saleWithItems.items.forEach { item ->
                quantitiesSold[item.productName] = (quantitiesSold[item.productName] ?: 0) + item.quantity
            }
        }
        val topProductsList = quantitiesSold.toList().sortedByDescending { it.second }.take(4)

        // Calculate sales trends over last 7 days representing a line metric
        val dailyTrend = mutableMapOf<String, Double>()
        val dateFormatter = SimpleDateFormat("dd/MM", Locale.getDefault())
        // Fill base 7 days
        val calendar = Calendar.getInstance()
        val daysList = List(7) {
            val date = calendar.time
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            dateFormatter.format(date)
        }.reversed()

        daysList.forEach { dailyTrend[it] = 0.0 }

        salesList.forEach { saleWithItems ->
            val formattedDate = dateFormatter.format(Date(saleWithItems.sale.timestamp))
            if (dailyTrend.containsKey(formattedDate)) {
                dailyTrend[formattedDate] = (dailyTrend[formattedDate] ?: 0.0) + saleWithItems.sale.totalAmount
            }
        }

        DashboardStats(
            totalRevenue = totalRevenue,
            salesCount = totalCount,
            lowStockCount = lowStockCount,
            topProducts = topProductsList,
            dailySalesTrend = dailyTrend.toList().sortedBy { daysList.indexOf(it.first) }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardStats()
    )

    // Helper Factory for ViewModel Creation
    class Factory(private val repository: VentasRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VentasViewModel::class.java)) {
                return VentasViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// Stats helper structure
data class DashboardStats(
    val totalRevenue: Double = 0.0,
    val salesCount: Int = 0,
    val lowStockCount: Int = 0,
    val topProducts: List<Pair<String, Int>> = emptyList(),
    val dailySalesTrend: List<Pair<String, Double>> = emptyList()
)
