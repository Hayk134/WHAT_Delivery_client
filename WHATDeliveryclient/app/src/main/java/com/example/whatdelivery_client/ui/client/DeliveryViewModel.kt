package com.example.whatdelivery_client.ui.client

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.whatdelivery_client.data.AccountProfileResponse
import com.example.whatdelivery_client.data.CreateOrderRequest
import com.example.whatdelivery_client.data.DeliveryRepository
import com.example.whatdelivery_client.data.OrderChatRealtimeEvent
import com.example.whatdelivery_client.data.OrderChatResponse
import com.example.whatdelivery_client.data.OrderItemRequest
import com.example.whatdelivery_client.data.OrderQuoteRequest
import com.example.whatdelivery_client.data.OrderQuoteResponse
import com.example.whatdelivery_client.data.OrderRealtimeEvent
import com.example.whatdelivery_client.data.OrderResponse
import com.example.whatdelivery_client.data.OrganizationResponse
import com.example.whatdelivery_client.data.ProductResponse
import com.example.whatdelivery_client.data.SupportChatRealtimeEvent
import com.example.whatdelivery_client.data.SupportChatResponse
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.WebSocket

data class AuthFormState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
)

data class AppUiState(
    val loading: Boolean = false,
    val authenticated: Boolean = false,
    val authModeRegister: Boolean = false,
    val authForm: AuthFormState = AuthFormState(),
    val authError: String? = null,
    val profile: AccountProfileResponse? = null,
    val organizations: List<OrganizationResponse> = emptyList(),
    val selectedOrganizationId: Int? = null,
    val products: List<ProductResponse> = emptyList(),
    val cart: Map<Int, Double> = emptyMap(),
    val quote: OrderQuoteResponse? = null,
    val activeOrders: List<OrderResponse> = emptyList(),
    val selectedTrackingOrderId: Int? = null,
    val currentOrder: OrderResponse? = null,
    val orderHistory: List<OrderResponse> = emptyList(),
    val orderEvents: List<OrderRealtimeEvent> = emptyList(),
    val orderChat: OrderChatResponse? = null,
    val orderChatEvents: List<OrderChatRealtimeEvent> = emptyList(),
    val orderChatDraft: String = "",
    val supportChat: SupportChatResponse? = null,
    val supportChatEvents: List<SupportChatRealtimeEvent> = emptyList(),
    val supportChatDraft: String = "",
    val trackingOnline: Boolean = true,
    val backendError: String? = null,
)

class DeliveryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DeliveryRepository(application)
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val orderSockets = mutableMapOf<Int, WebSocket>()
    private var orderChatSocket: WebSocket? = null
    private var supportChatSocket: WebSocket? = null
    private var quoteJob: Job? = null

    init {
        if (!repository.currentToken().isNullOrBlank()) {
            refreshAll()
        }
    }

    fun setAuthMode(register: Boolean) = _uiState.update { it.copy(authModeRegister = register, authError = null) }

    fun updateAuthForm(transform: (AuthFormState) -> AuthFormState) =
        _uiState.update { it.copy(authForm = transform(it.authForm), authError = null) }

    fun submitAuth() {
        val form = _uiState.value.authForm
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, authError = null, backendError = null) }
            runCatching {
                if (_uiState.value.authModeRegister) {
                    repository.register(form.fullName, form.email, form.password)
                } else {
                    repository.login(form.email, form.password)
                }
            }.onSuccess {
                refreshAll()
            }.onFailure { error ->
                _uiState.update { it.copy(loading = false, authError = error.message ?: "Ошибка авторизации") }
            }
        }
    }

    fun logout() {
        orderSockets.values.forEach { it.close(1000, null) }
        orderSockets.clear()
        orderChatSocket?.close(1000, null)
        supportChatSocket?.close(1000, null)
        repository.logout()
        _uiState.value = AppUiState()
    }

    fun setTrackingOnline(isOnline: Boolean) {
        _uiState.update { it.copy(trackingOnline = isOnline) }
    }

    fun updateOrderChatDraft(value: String) {
        _uiState.update { it.copy(orderChatDraft = value) }
    }

    fun updateSupportChatDraft(value: String) {
        _uiState.update { it.copy(supportChatDraft = value) }
    }

    fun selectTrackingOrder(orderId: Int) {
        val state = _uiState.value
        val order = state.activeOrders.firstOrNull { it.id == orderId } ?: return
        _uiState.update {
            it.copy(
                selectedTrackingOrderId = orderId,
                currentOrder = order,
                orderEvents = it.orderHistory
                    .firstOrNull { historyOrder -> historyOrder.id == orderId }
                    ?.let { emptyList() }
                    ?: it.orderEvents,
                backendError = null,
            )
        }
        viewModelScope.launch {
            runCatching { repository.orderChat(orderId) }
                .onSuccess { chat ->
                    _uiState.update {
                        it.copy(
                            currentOrder = order,
                            orderChat = chat,
                            orderChatEvents = emptyList(),
                            orderEvents = trackingEventsByOrderId[orderId].orEmpty(),
                            supportChat = it.supportChat,
                            backendError = null,
                        )
                    }
                    chat?.let { loadedChat -> observeOrderChat(loadedChat.id) } ?: run {
                        orderChatSocket?.close(1000, null)
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(backendError = error.message ?: "Не удалось открыть заказ") }
                }
        }
    }

    private val trackingEventsByOrderId = mutableMapOf<Int, List<OrderRealtimeEvent>>()

    fun confirmCurrentOrderDelivered() {
        val order = selectedTrackedOrder() ?: return
        viewModelScope.launch {
            runCatching { repository.confirmDelivery(order.id) }
                .onSuccess { updatedOrder ->
                    _uiState.update { state ->
                        val activeOrders = state.activeOrders.replaceOrder(updatedOrder)
                        val orderHistory = state.orderHistory.replaceOrder(updatedOrder)
                        state.copy(
                            currentOrder = updatedOrder,
                            activeOrders = activeOrders,
                            orderHistory = orderHistory,
                            backendError = null,
                        )
                    }
                    refreshOrdersOnly()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(backendError = error.message ?: "Не удалось подтвердить получение заказа") }
                }
        }
    }

    fun submitReview(orderId: Int, rating: Int, comment: String) {
        viewModelScope.launch {
            runCatching { repository.leaveReview(orderId, rating, comment) }
                .onSuccess { updatedOrder ->
                    _uiState.update { state ->
                        val activeOrders = state.activeOrders.replaceOrder(updatedOrder)
                        val orderHistory = state.orderHistory.replaceOrder(updatedOrder)
                        state.copy(
                            currentOrder = if (state.currentOrder?.id == updatedOrder.id) updatedOrder else state.currentOrder,
                            activeOrders = activeOrders,
                            orderHistory = orderHistory,
                            backendError = null,
                        )
                    }
                    refreshOrdersOnly()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(backendError = error.message ?: "Не удалось сохранить отзыв") }
                }
        }
    }

    fun sendOrderChatMessage() {
        val draft = _uiState.value.orderChatDraft.trim()
        val orderId = selectedTrackedOrder()?.id ?: return
        if (draft.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.sendOrderChatMessage(orderId, draft) }
                .onSuccess { chat ->
                    _uiState.update { it.copy(orderChat = chat, orderChatDraft = "", backendError = null) }
                    observeOrderChat(chat.id)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(backendError = error.message ?: "Не удалось отправить сообщение курьеру") }
                }
        }
    }

    fun openSupportChat() {
        viewModelScope.launch {
            val currentOrderId = selectedTrackedOrder()?.id
            runCatching {
                val existing = repository.supportChats()
                    .sortedByDescending { it.createdAt }
                    .firstOrNull { it.status == "OPEN" && (currentOrderId == null || it.orderId == currentOrderId) }
                existing ?: repository.openSupportChat(
                    orderId = currentOrderId,
                    openingMessage = "Здравствуйте! Нужна помощь по заказу${currentOrderId?.let { " #$it" } ?: ""}.",
                )
            }.onSuccess { chat ->
                _uiState.update { it.copy(supportChat = chat, supportChatEvents = emptyList(), backendError = null) }
                observeSupportChat(chat.id)
            }.onFailure { error ->
                _uiState.update { it.copy(backendError = error.message ?: "Не удалось открыть чат поддержки") }
            }
        }
    }

    fun sendSupportMessage() {
        val draft = _uiState.value.supportChatDraft.trim()
        val chatId = _uiState.value.supportChat?.id ?: return
        if (draft.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.sendSupportMessage(chatId, draft) }
                .onSuccess { chat ->
                    _uiState.update { it.copy(supportChat = chat, supportChatDraft = "", backendError = null) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(backendError = error.message ?: "Не удалось отправить сообщение в поддержку") }
                }
        }
    }

    fun closeSupportChat() {
        val chatId = _uiState.value.supportChat?.id ?: return
        viewModelScope.launch {
            runCatching { repository.closeSupportChat(chatId) }
                .onSuccess { chat ->
                    _uiState.update { it.copy(supportChat = chat, backendError = null) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(backendError = error.message ?: "Не удалось закрыть чат") }
                }
        }
    }

    fun selectOrganization(organizationId: Int) {
        _uiState.update { it.copy(selectedOrganizationId = organizationId, cart = emptyMap(), quote = null) }
        viewModelScope.launch {
            runCatching { repository.catalog(organizationId) }
                .onSuccess { products -> _uiState.update { state -> state.copy(products = products, backendError = null) } }
                .onFailure { error -> _uiState.update { it.copy(backendError = error.message ?: "Не удалось загрузить каталог") } }
        }
    }

    fun changeQuantity(product: ProductResponse, delta: Int, address: String, lat: Double?, lng: Double?) {
        val current = _uiState.value.cart[product.id] ?: 0.0
        val next = (current + delta).coerceAtLeast(0.0)
        val nextCart = _uiState.value.cart.toMutableMap().apply {
            if (next <= 0.0) remove(product.id) else put(product.id, next)
        }
        _uiState.update { it.copy(cart = nextCart) }
        requestQuote(address, lat, lng)
    }

    fun requestQuote(address: String, lat: Double?, lng: Double?) {
        quoteJob?.cancel()
        val state = _uiState.value
        val organizationId = state.selectedOrganizationId ?: return
        if (address.isBlank() || lat == null || lng == null || state.cart.isEmpty()) {
            _uiState.update { it.copy(quote = null) }
            return
        }
        quoteJob = viewModelScope.launch {
            runCatching {
                repository.quote(
                    OrderQuoteRequest(
                        destinationAddress = address,
                        destinationLatitude = lat,
                        destinationLongitude = lng,
                        organizationId = organizationId,
                        items = state.products.mapNotNull { product ->
                            val qty = state.cart[product.id] ?: return@mapNotNull null
                            OrderItemRequest(productId = product.id, quantity = qty, measure = product.measure)
                        },
                    )
                )
            }.onSuccess { quote ->
                _uiState.update { it.copy(quote = quote, backendError = null) }
            }.onFailure { error ->
                _uiState.update { it.copy(backendError = error.message ?: "Не удалось рассчитать заказ", quote = null) }
            }
        }
    }

    fun createOrder(address: String, lat: Double?, lng: Double?, comment: String?, paymentMethod: String) {
        val state = _uiState.value
        val organizationId = state.selectedOrganizationId ?: return
        if (address.isBlank() || lat == null || lng == null || state.cart.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            runCatching {
                repository.createOrder(
                    CreateOrderRequest(
                        destinationAddress = address,
                        destinationLatitude = lat,
                        destinationLongitude = lng,
                        organizationId = organizationId,
                        items = state.products.mapNotNull { product ->
                            val qty = state.cart[product.id] ?: return@mapNotNull null
                            OrderItemRequest(productId = product.id, quantity = qty, measure = product.measure)
                        },
                        comment = comment?.takeIf { it.isNotBlank() },
                        paymentMethod = paymentMethod,
                    )
                )
            }.onSuccess { order ->
                val activeOrders = mergeActiveOrders(_uiState.value.orderHistory, order)
                _uiState.update {
                    it.copy(
                        currentOrder = order,
                        activeOrders = activeOrders,
                        selectedTrackingOrderId = order.id,
                        cart = emptyMap(),
                        quote = null,
                        loading = false,
                        backendError = null,
                    )
                }
                syncTrackedOrders(activeOrders)
                refreshOrdersOnly()
            }.onFailure { error ->
                _uiState.update { it.copy(loading = false, backendError = error.message ?: "Не удалось создать заказ") }
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            runCatching {
                val profile = repository.me()
                val organizations = repository.organizations()
                val currentOrder = repository.currentOrder()
                val orderHistory = repository.orderHistory()
                val activeOrders = mergeActiveOrders(orderHistory, currentOrder)
                val selectedOrder = activeOrders.firstOrNull()
                val orderChat = selectedOrder?.let { repository.orderChat(it.id) }
                val supportChat = repository.supportChats().sortedByDescending { it.createdAt }.firstOrNull()
                LoadPayload(profile, organizations, currentOrder, orderHistory, activeOrders, selectedOrder?.id, orderChat, supportChat)
            }.onSuccess { payload ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        authenticated = true,
                        profile = payload.profile,
                        organizations = payload.organizations,
                        selectedOrganizationId = it.selectedOrganizationId ?: payload.organizations.firstOrNull()?.id,
                        activeOrders = payload.activeOrders,
                        selectedTrackingOrderId = payload.selectedTrackingOrderId,
                        currentOrder = payload.activeOrders.firstOrNull { order -> order.id == payload.selectedTrackingOrderId } ?: payload.currentOrder,
                        orderHistory = payload.orderHistory,
                        orderChat = payload.orderChat,
                        supportChat = payload.supportChat,
                        backendError = null,
                    )
                }
                _uiState.value.selectedOrganizationId?.let { selectOrganization(it) }
                syncTrackedOrders(payload.activeOrders)
                payload.orderChat?.let { observeOrderChat(it.id) }
                payload.supportChat?.let { observeSupportChat(it.id) }
            }.onFailure { error ->
                repository.logout()
                _uiState.update { it.copy(loading = false, authenticated = false, backendError = error.message ?: "Не удалось загрузить данные") }
            }
        }
    }

    fun refreshOrdersOnly() {
        viewModelScope.launch {
            val selectedOrderId = _uiState.value.selectedTrackingOrderId
            val previousOrderChatId = _uiState.value.orderChat?.id
            val previousSupportChatId = _uiState.value.supportChat?.id
            runCatching {
                val currentOrder = repository.currentOrder()
                val orderHistory = repository.orderHistory()
                val activeOrders = mergeActiveOrders(orderHistory, currentOrder)
                val selectedActiveOrder = activeOrders.firstOrNull { it.id == selectedOrderId } ?: activeOrders.firstOrNull()
                val orderChat = selectedActiveOrder?.let { repository.orderChat(it.id) }
                val supportChat = _uiState.value.supportChat?.id?.let { repository.supportChat(it) }
                RefreshOrdersPayload(currentOrder, orderHistory, activeOrders, selectedActiveOrder?.id, orderChat, supportChat)
            }.onSuccess { payload ->
                _uiState.update {
                    val selectedOrder = payload.activeOrders.firstOrNull { order -> order.id == payload.selectedTrackingOrderId }
                    it.copy(
                        activeOrders = payload.activeOrders,
                        selectedTrackingOrderId = payload.selectedTrackingOrderId,
                        currentOrder = selectedOrder ?: payload.currentOrder,
                        orderHistory = payload.orderHistory,
                        orderEvents = trackingEventsByOrderId[payload.selectedTrackingOrderId].orEmpty(),
                        orderChat = payload.orderChat,
                        supportChat = payload.supportChat ?: it.supportChat,
                        backendError = null,
                    )
                }
                syncTrackedOrders(payload.activeOrders)
                payload.orderChat?.takeIf { it.id != previousOrderChatId }?.let { observeOrderChat(it.id) }
                payload.supportChat?.takeIf { it.id != previousSupportChatId }?.let { observeSupportChat(it.id) }
            }.onFailure { error ->
                _uiState.update { it.copy(backendError = error.message ?: "Не удалось обновить заказы") }
            }
        }
    }

    private fun observeOrder(orderId: Int) {
        if (orderSockets.containsKey(orderId)) return
        orderSockets[orderId] = repository.observeOrder(orderId) { event ->
            val updatedEvents = listOf(event) + trackingEventsByOrderId[event.orderId].orEmpty()
            trackingEventsByOrderId[event.orderId] = updatedEvents.take(12)
            _uiState.update { state ->
                if (!state.trackingOnline) return@update state
                val updatedActiveOrders = state.activeOrders.map { order ->
                    if (order.id != event.orderId) order else order.copy(
                        status = event.status ?: order.status,
                        courierLatitude = event.courierLatitude ?: order.courierLatitude,
                        courierLongitude = event.courierLongitude ?: order.courierLongitude,
                        deliveryConfirmationDeadlineAt = event.deliveryConfirmationDeadlineAt ?: order.deliveryConfirmationDeadlineAt,
                        customerConfirmedAt = event.customerConfirmedAt ?: order.customerConfirmedAt,
                    )
                }
                val updatedCurrentOrder = if (state.currentOrder?.id == event.orderId) {
                    state.currentOrder.copy(
                        status = event.status ?: state.currentOrder.status,
                        courierLatitude = event.courierLatitude ?: state.currentOrder.courierLatitude,
                        courierLongitude = event.courierLongitude ?: state.currentOrder.courierLongitude,
                        deliveryConfirmationDeadlineAt = event.deliveryConfirmationDeadlineAt ?: state.currentOrder.deliveryConfirmationDeadlineAt,
                        customerConfirmedAt = event.customerConfirmedAt ?: state.currentOrder.customerConfirmedAt,
                    )
                } else {
                    state.currentOrder
                }
                state.copy(
                    activeOrders = updatedActiveOrders,
                    currentOrder = updatedCurrentOrder,
                    orderEvents = if (state.selectedTrackingOrderId == event.orderId) updatedEvents.take(12) else state.orderEvents,
                )
            }
            if (_uiState.value.trackingOnline && event.status != null) {
                viewModelScope.launch { refreshOrdersOnly() }
            }
        }
    }

    private fun observeOrderChat(chatId: Int) {
        orderChatSocket?.close(1000, null)
        _uiState.update { it.copy(orderChatEvents = emptyList()) }
        orderChatSocket = repository.observeOrderChat(chatId) { event ->
            _uiState.update { state ->
                if (!state.trackingOnline) return@update state
                val currentChat = state.orderChat
                val updatedChat = when {
                    currentChat == null -> currentChat
                    event.message != null -> currentChat.copy(
                        status = event.status ?: currentChat.status,
                        messages = currentChat.messages + event.message,
                    )
                    event.status != null -> currentChat.copy(status = event.status)
                    else -> currentChat
                }
                state.copy(
                    orderChat = updatedChat,
                    orderChatEvents = listOf(event) + state.orderChatEvents,
                )
            }
        }
    }

    private fun observeSupportChat(chatId: Int) {
        supportChatSocket?.close(1000, null)
        _uiState.update { it.copy(supportChatEvents = emptyList()) }
        supportChatSocket = repository.observeSupportChat(chatId) { event ->
            _uiState.update { state ->
                if (!state.trackingOnline) return@update state
                val currentChat = state.supportChat
                val updatedChat = when {
                    currentChat == null -> currentChat
                    event.message != null -> currentChat.copy(
                        status = event.status ?: currentChat.status,
                        messages = currentChat.messages + event.message,
                    )
                    event.status != null -> currentChat.copy(status = event.status)
                    else -> currentChat
                }
                state.copy(
                    supportChat = updatedChat,
                    supportChatEvents = listOf(event) + state.supportChatEvents,
                )
            }
        }
    }

    private data class LoadPayload(
        val profile: AccountProfileResponse,
        val organizations: List<OrganizationResponse>,
        val currentOrder: OrderResponse?,
        val orderHistory: List<OrderResponse>,
        val activeOrders: List<OrderResponse>,
        val selectedTrackingOrderId: Int?,
        val orderChat: OrderChatResponse?,
        val supportChat: SupportChatResponse?,
    )

    private data class RefreshOrdersPayload(
        val currentOrder: OrderResponse?,
        val orderHistory: List<OrderResponse>,
        val activeOrders: List<OrderResponse>,
        val selectedTrackingOrderId: Int?,
        val orderChat: OrderChatResponse?,
        val supportChat: SupportChatResponse?,
    )

    private fun syncTrackedOrders(activeOrders: List<OrderResponse>) {
        val activeIds = activeOrders.map { it.id }.toSet()
        orderSockets.keys.filter { it !in activeIds }.toList().forEach { orderId ->
            orderSockets.remove(orderId)?.close(1000, null)
            trackingEventsByOrderId.remove(orderId)
        }
        activeOrders.forEach { observeOrder(it.id) }
    }

    private fun selectedTrackedOrder(): OrderResponse? {
        val state = _uiState.value
        return state.activeOrders.firstOrNull { it.id == state.selectedTrackingOrderId } ?: state.currentOrder
    }
}

private fun mergeActiveOrders(orderHistory: List<OrderResponse>, currentOrder: OrderResponse?): List<OrderResponse> {
    val activeStatuses = setOf(
        "CREATED",
        "QUOTED",
        "CONFIRMED",
        "AWAITING_STORE_CONFIRMATION",
        "ASSEMBLING",
        "READY_FOR_PICKUP",
        "COURIER_ASSIGNED",
        "PICKED_UP",
        "ON_THE_WAY",
        "IN_TRANSIT",
        "AWAITING_CUSTOMER_CONFIRMATION",
    )
    val combined = buildList {
        currentOrder?.let(::add)
        addAll(orderHistory)
    }
    return combined
        .associateBy { it.id }
        .values
        .filter { it.status.uppercase() in activeStatuses }
        .sortedByDescending { it.createdAt }
}

private fun List<OrderResponse>.replaceOrder(updatedOrder: OrderResponse): List<OrderResponse> =
    map { order -> if (order.id == updatedOrder.id) updatedOrder else order }
