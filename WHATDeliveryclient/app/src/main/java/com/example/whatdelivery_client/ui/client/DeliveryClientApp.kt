package com.example.whatdelivery_client.ui.client

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.whatdelivery_client.BuildConfig
import com.example.whatdelivery_client.data.AccountProfileResponse
import com.example.whatdelivery_client.data.OrderRealtimeEvent
import com.example.whatdelivery_client.data.OrderResponse
import com.example.whatdelivery_client.data.ProductResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class AppTab(val label: String, val icon: ImageVector) {
    ORDER("Заказать", Icons.Rounded.ShoppingBag),
    TRACKING("Статус", Icons.Rounded.DeliveryDining),
    CURRENT_ORDER("Заказ", Icons.Rounded.ShoppingBag),
    PROFILE("Профиль", Icons.Rounded.Person),
}

private enum class OrderCategory(val title: String, val subtitle: String) {
    RESTAURANTS("Рестораны", "Готовая еда рядом"),
    PRODUCTS("Магазины", "Товары для дома"),
}

private enum class PaymentMethod(
    val backendValue: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    CASH("CASH_ON_DELIVERY", "Оплата при получении", "Наличными курьеру", Icons.Rounded.LocationOn),
    CARD("CARD_ON_DELIVERY", "Оплата картой", "Картой при получении", Icons.Rounded.CreditCard);

    companion object {
        fun fromBackendValue(value: String): PaymentMethod? = entries.firstOrNull { it.backendValue == value }
    }
}

private val yandexGeoHttpClient = OkHttpClient()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryClientApp(viewModel: DeliveryViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(AppTab.ORDER.ordinal) }
    var address by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var comment by rememberSaveable { mutableStateOf("") }
    var addressSuggestions by remember { mutableStateOf<List<ResolvedLocation>>(emptyList()) }
    var addressSearchJob by remember { mutableStateOf<Job?>(null) }
    val context = LocalContext.current

    if (!uiState.authenticated) {
        AuthScreen(
            state = uiState,
            onAuthModeChange = viewModel::setAuthMode,
            onNameChange = { viewModel.updateAuthForm { form -> form.copy(fullName = it) } },
            onEmailChange = { viewModel.updateAuthForm { form -> form.copy(email = it) } },
            onPasswordChange = { viewModel.updateAuthForm { form -> form.copy(password = it) } },
            onSubmit = viewModel::submitAuth,
        )
        return
    }

    LaunchedEffect(uiState.currentOrder?.id) {
        if (address.isBlank() && !uiState.currentOrder?.deliveryAddress.isNullOrBlank()) {
            address = uiState.currentOrder?.deliveryAddress.orEmpty()
            latitude = uiState.currentOrder?.deliveryLatitude
            longitude = uiState.currentOrder?.deliveryLongitude
        }
    }

    fun syncTypedAddress(input: String) {
        address = input
        if (input.isBlank()) {
            addressSuggestions = emptyList()
            latitude = null
            longitude = null
            viewModel.requestQuote(input, null, null)
            return
        }
        addressSearchJob?.cancel()
        addressSearchJob = scope.launch {
            val suggestions = resolveAddressSuggestions(context, input)
            addressSuggestions = suggestions
            val resolved = suggestions.firstOrNull() ?: resolveAddressQuery(context, input)
            latitude = resolved?.latitude
            longitude = resolved?.longitude
            viewModel.requestQuote(input, resolved?.latitude, resolved?.longitude)
        }
    }

    fun applyAddressSuggestion(location: ResolvedLocation) {
        addressSearchJob?.cancel()
        address = location.address
        latitude = location.latitude
        longitude = location.longitude
        addressSuggestions = emptyList()
        viewModel.requestQuote(location.address, location.latitude, location.longitude)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                    tonalElevation = 0.dp,
                    shadowElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    ),
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.05f),
                        tonalElevation = 0.dp,
                    ) {
                        AppTab.entries.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ),
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = AppTab.entries[selectedTab],
            transitionSpec = {
                (slideInHorizontally(
                    animationSpec = tween(420, easing = FastOutSlowInEasing),
                    initialOffsetX = { fullWidth -> fullWidth / 5 },
                ) + fadeIn(animationSpec = tween(320))) togetherWith
                    (slideOutHorizontally(
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> -fullWidth / 8 },
                    ) + fadeOut(animationSpec = tween(220)))
            },
            label = "app-tab-transition",
        ) { tab ->
            when (tab) {
                AppTab.ORDER -> OrderTab(
                    modifier = Modifier.padding(padding),
                    state = uiState,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    addressSuggestions = addressSuggestions,
                    onAddressChange = { address = it },
                    onCoordinatesChange = { lat, lng ->
                        latitude = lat
                        longitude = lng
                    },
                    onManualAddressChange = ::syncTypedAddress,
                    onAddressSuggestionSelected = ::applyAddressSuggestion,
                    onOrganizationSelected = viewModel::selectOrganization,
                    onQuantityChanged = viewModel::changeQuantity,
                    onRequestQuote = viewModel::requestQuote,
                    onOpenCheckout = { selectedTab = AppTab.CURRENT_ORDER.ordinal },
                )
                AppTab.TRACKING -> TrackingTab(
                    modifier = Modifier.padding(padding),
                    state = uiState,
                    onSelectOrder = viewModel::selectTrackingOrder,
                    onReconnectOrderChat = {
                        uiState.currentOrder?.id?.let(viewModel::selectTrackingOrder)
                    },
                    onConfirmDelivered = viewModel::confirmCurrentOrderDelivered,
                    onOrderChatDraftChange = viewModel::updateOrderChatDraft,
                    onSendOrderChat = viewModel::sendOrderChatMessage,
                    onOpenSupportChat = viewModel::openSupportChat,
                    onSupportChatDraftChange = viewModel::updateSupportChatDraft,
                    onSendSupportChat = viewModel::sendSupportMessage,
                    onSubmitReview = viewModel::submitReview,
                )
                AppTab.CURRENT_ORDER -> CurrentOrderTab(
                    modifier = Modifier.padding(padding),
                    state = uiState,
                    address = address,
                    comment = comment,
                    addressSuggestions = addressSuggestions,
                    onAddressChange = { syncTypedAddress(it) },
                    onAddressSuggestionSelected = ::applyAddressSuggestion,
                    onUseCurrentLocation = {
                        scope.launch {
                            fetchCurrentAddress(context)?.let { location ->
                                applyAddressSuggestion(location)
                            } ?: Toast.makeText(
                                context,
                                "Не удалось определить местоположение",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    onCommentChange = { comment = it },
                    onPlaceOrder = { paymentMethod ->
                        val paymentText = when (paymentMethod) {
                            PaymentMethod.CASH -> "Выбрана оплата наличными"
                            PaymentMethod.CARD -> "Выбрана оплата картой"
                        }
                        Toast.makeText(context, paymentText, Toast.LENGTH_SHORT).show()
                        viewModel.createOrder(address, latitude, longitude, comment, paymentMethod.backendValue)
                        selectedTab = AppTab.TRACKING.ordinal
                    },
                )
                AppTab.PROFILE -> ProfileTab(
                    modifier = Modifier.padding(padding),
                    state = uiState,
                    onSubmitReview = viewModel::submitReview,
                    onLogout = viewModel::logout,
                )
            }
        }
    }
}

@Composable
private fun AuthScreen(
    state: AppUiState,
    onAuthModeChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        HeroCard(
            title = if (state.authModeRegister) "Создайте аккаунт" else "Войдите в WHAT Delivery",
            body = if (state.authModeRegister) {
                "Оформляйте доставку, отслеживайте заказы и храните историю в одном месте."
            } else {
                "После входа будут доступны каталог, заказы, история и live-статусы."
            },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Вход", !state.authModeRegister) { onAuthModeChange(false) }
                Pill("Регистрация", state.authModeRegister) { onAuthModeChange(true) }
            }
        }
        RoundedCard {
            Text(
                text = if (state.authModeRegister) "Данные аккаунта" else "Вход в аккаунт",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (state.authModeRegister) {
                OutlinedTextField(
                    value = state.authForm.fullName,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Имя") },
                    shape = RoundedCornerShape(22.dp),
                )
            }
            OutlinedTextField(
                value = state.authForm.email,
                onValueChange = onEmailChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(22.dp),
            )
            OutlinedTextField(
                value = state.authForm.password,
                onValueChange = onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Пароль") },
                shape = RoundedCornerShape(22.dp),
            )
            state.authError?.takeIf { it.isNotBlank() }?.let { ErrorCard(it) }
            Button(onClick = onSubmit, modifier = Modifier.fillMaxWidth(), enabled = !state.loading, shape = RoundedCornerShape(24.dp)) {
                if (state.loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (state.authModeRegister) "Создать аккаунт" else "Войти")
                }
            }
        }
    }
}
@Composable
private fun OrderTab(
    modifier: Modifier,
    state: AppUiState,
    address: String,
    latitude: Double?,
    longitude: Double?,
    addressSuggestions: List<ResolvedLocation>,
    onAddressChange: (String) -> Unit,
    onCoordinatesChange: (Double?, Double?) -> Unit,
    onManualAddressChange: (String) -> Unit,
    onAddressSuggestionSelected: (ResolvedLocation) -> Unit,
    onOrganizationSelected: (Int) -> Unit,
    onQuantityChanged: (ProductResponse, Int, String, Double?, Double?) -> Unit,
    onRequestQuote: (String, Double?, Double?) -> Unit,
    onOpenCheckout: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategory by rememberSaveable { mutableStateOf<OrderCategory?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            scope.launch {
                fetchCurrentAddress(context)?.let { location ->
                    onAddressChange(location.address)
                    onCoordinatesChange(location.latitude, location.longitude)
                    onRequestQuote(location.address, location.latitude, location.longitude)
                }
            }
        }
    }
    AnimatedContent(
        targetState = selectedCategory,
        transitionSpec = {
            (slideInVertically(
                animationSpec = tween(420, easing = FastOutSlowInEasing),
                initialOffsetY = { fullHeight -> fullHeight / 8 },
            ) + fadeIn(animationSpec = tween(320))) togetherWith
                (slideOutVertically(
                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                    targetOffsetY = { fullHeight -> -fullHeight / 10 },
                ) + fadeOut(animationSpec = tween(220)))
        },
        label = "order-category-transition",
    ) { currentCategory ->
        if (currentCategory != null) {
            CategoryBrowseScreen(
                modifier = modifier,
                state = state,
                category = currentCategory,
                address = address,
                latitude = latitude,
                longitude = longitude,
                onBack = { selectedCategory = null },
                onOrganizationSelected = onOrganizationSelected,
                onQuantityChanged = onQuantityChanged,
                onOpenCheckout = onOpenCheckout,
            )
        } else {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AddressHeaderCard(
                    address = address,
                    amount = state.quote?.totalAmountMinor?.let(::formatMinorPrice) ?: "0 ₽",
                    onAddressClick = { if (address.isNotBlank()) openAddressOnMap(context, address) },
                    onLocationClick = {
                        if (hasLocationPermission(context)) {
                            scope.launch {
                                fetchCurrentAddress(context)?.let { location ->
                                    onAddressChange(location.address)
                                    onCoordinatesChange(location.latitude, location.longitude)
                                    onRequestQuote(location.address, location.latitude, location.longitude)
                                }
                            }
                        } else {
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                )
                RoundedCard {
                    AddressInputCard(
                        title = "Ваш адрес",
                        address = address,
                        suggestions = addressSuggestions,
                        hint = if (latitude != null && longitude != null) "Адрес найден" else "Начните вводить адрес",
                        onAddressChange = onManualAddressChange,
                        onSuggestionSelected = onAddressSuggestionSelected,
                        trailingAction = {
                            Button(
                                onClick = { if (address.isNotBlank()) openAddressOnMap(context, address) },
                                shape = RoundedCornerShape(20.dp),
                                enabled = address.isNotBlank(),
                            ) {
                                Text("Карты")
                            }
                        },
                    )
                }
                RoundedCard {
                    Text("Категории", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CategoryTile(
                            modifier = Modifier.weight(1f),
                            category = OrderCategory.RESTAURANTS,
                            selected = false,
                            onClick = { selectedCategory = OrderCategory.RESTAURANTS },
                        )
                        CategoryTile(
                            modifier = Modifier.weight(1f),
                            category = OrderCategory.PRODUCTS,
                            selected = false,
                            onClick = { selectedCategory = OrderCategory.PRODUCTS },
                        )
                    }
                }
                state.backendError?.takeIf { it.isNotBlank() }?.let { ErrorCard(it) }
            }
        }
    }
}

@Composable
private fun TrackingTab(
    modifier: Modifier,
    state: AppUiState,
    onSelectOrder: (Int) -> Unit,
    onReconnectOrderChat: () -> Unit,
    onConfirmDelivered: () -> Unit,
    onOrderChatDraftChange: (String) -> Unit,
    onSendOrderChat: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onSupportChatDraftChange: (String) -> Unit,
    onSendSupportChat: () -> Unit,
    onSubmitReview: (Int, Int, String) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LiveTrackingBanner(isLive = state.trackingOnline)
        if (state.activeOrders.isNotEmpty()) {
            RoundedCard {
                Text("Заказы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.activeOrders.forEach { order ->
                        Pill(
                            text = "#${order.id} • ${statusLabel(order.status)}",
                            selected = order.id == state.selectedTrackingOrderId,
                            onClick = { onSelectOrder(order.id) },
                        )
                    }
                }
            }
        }
        state.currentOrder?.let {
            OrderSummaryCard(
                order = it,
                title = "Сейчас",
                compact = true,
            )
            OrderTimelineCard(
                order = it,
            )
            DeliveryConfirmationCard(
                order = it,
                onConfirmDelivered = onConfirmDelivered,
            )
            ReviewCard(order = it, onSubmitReview = onSubmitReview)
        } ?: EmptyCard("Сейчас нет активных заказов")
        RoundedCard {
            Text("Лента", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (state.orderEvents.isEmpty()) {
                Text("Обновлений пока нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.orderEvents.take(3).forEach { EventRow(it) }
                }
            }
        }
        RoundedCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Чат с курьером", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        state.currentOrder?.courier?.courierName ?: "Связь по текущему заказу",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (state.orderChat?.status == "OPEN") "Онлайн" else "Недоступен",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (state.orderChat == null) {
                Text(
                    text = if (state.currentOrder?.courier != null) {
                        "Курьер уже назначен. Можно повторить подключение к чату."
                    } else {
                        "Чат станет доступен сразу после назначения курьера."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onReconnectOrderChat,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.currentOrder?.courier != null,
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Text(if (state.currentOrder?.courier != null) "Подключить чат" else "Ждем курьера")
                }
            } else {
                val quickCourierReplies = remember(state.currentOrder?.id) {
                    listOf(
                        "Где вы сейчас?",
                        "Буду через 5 минут",
                        "Оставьте у двери",
                        "Позвоните по прибытии",
                    )
                }
                val messages = state.orderChat.messages.sortedBy { it.createdAt }
                if (messages.isEmpty()) {
                    Text("Можно написать курьеру первым", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        messages.takeLast(8).forEach { message ->
                            SupportMessageBubble(
                                text = message.text,
                                isMine = message.senderRole == "CUSTOMER",
                                timestamp = formatApiDate(message.createdAt),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickCourierReplies.forEach { reply ->
                        Pill(
                            text = reply,
                            selected = state.orderChatDraft == reply,
                            onClick = { onOrderChatDraftChange(reply) },
                        )
                    }
                }
                OutlinedTextField(
                    value = state.orderChatDraft,
                    onValueChange = onOrderChatDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Сообщение курьеру") },
                    placeholder = { Text("Напишите сообщение") },
                    shape = RoundedCornerShape(22.dp),
                )
                Button(
                    onClick = onSendOrderChat,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    enabled = state.orderChat.status == "OPEN",
                ) {
                    Text("Отправить")
                }
            }
        }
        RoundedCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Поддержка", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Помощь по заказу", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.supportChat == null) {
                    TextButton(onClick = onOpenSupportChat) { Text("Открыть") }
                } else {
                    Text(
                        if (state.supportChat.status == "OPEN") "Онлайн" else "Закрыт",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (state.supportChat == null) {
                Text("Откройте чат, если нужна помощь", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val messages = state.supportChat.messages.sortedBy { it.createdAt }
                if (messages.isEmpty()) {
                    Text("Сообщений пока нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        messages.takeLast(8).forEach { message ->
                            SupportMessageBubble(
                                text = message.text,
                                isMine = message.senderRole == "CUSTOMER",
                                timestamp = formatApiDate(message.createdAt),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = state.supportChatDraft,
                    onValueChange = onSupportChatDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Сообщение") },
                    shape = RoundedCornerShape(22.dp),
                )
                Button(
                    onClick = onSendSupportChat,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    enabled = state.supportChat.status == "OPEN",
                ) {
                    Text("Отправить")
                }
            }
        }
        state.backendError?.takeIf { it.isNotBlank() }?.let { ErrorCard(it) }
    }
}

@Composable
private fun AddressInputCard(
    title: String,
    address: String,
    suggestions: List<ResolvedLocation>,
    hint: String,
    onAddressChange: (String) -> Unit,
    onSuggestionSelected: (ResolvedLocation) -> Unit,
    trailingAction: @Composable (() -> Unit)? = null,
) {
    val scale by animateFloatAsState(
        targetValue = if (suggestions.isNotEmpty()) 1f else 0.985f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "address-input-scale",
    )
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    OutlinedTextField(
        value = address,
        onValueChange = onAddressChange,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        singleLine = true,
        label = { Text("Адрес") },
        placeholder = { Text("Улица, дом, подъезд") },
        shape = RoundedCornerShape(24.dp),
    )
    Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    AnimatedVisibility(
        visible = suggestions.isNotEmpty(),
        enter = slideInVertically(
            animationSpec = tween(320, easing = FastOutSlowInEasing),
            initialOffsetY = { -it / 3 },
        ) + fadeIn(animationSpec = tween(260)) + scaleIn(
            animationSpec = tween(320, easing = FastOutSlowInEasing),
            initialScale = 0.96f,
        ),
        exit = fadeOut(animationSpec = tween(180)) + scaleOut(
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            targetScale = 0.98f,
        ),
        label = "address-suggestions-visibility",
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
            modifier = Modifier.animateContentSize(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                suggestions.take(5).forEach { suggestion ->
                    AddressSuggestionRow(
                        location = suggestion,
                        onClick = { onSuggestionSelected(suggestion) },
                    )
                }
            }
        }
    }
    trailingAction?.invoke()
}

@Composable
private fun LiveTrackingBanner(isLive: Boolean) {
    val pulse = rememberInfiniteTransition(label = "live-pulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "live-alpha",
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = if (isLive) alpha else 0.35f),
                        shape = CircleShape,
                    ),
            )
            Text(
                text = if (isLive) "LIVE: статусы обновляются автоматически" else "Live-подключение приостановлено",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun AddressSuggestionRow(
    location: ResolvedLocation,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = location.address,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CurrentOrderTab(
    modifier: Modifier,
    state: AppUiState,
    address: String,
    comment: String,
    addressSuggestions: List<ResolvedLocation>,
    onAddressChange: (String) -> Unit,
    onAddressSuggestionSelected: (ResolvedLocation) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onCommentChange: (String) -> Unit,
    onPlaceOrder: (PaymentMethod) -> Unit,
) {
    var showPaymentDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch {
                onUseCurrentLocation()
            }
        } else {
            Toast.makeText(context, "Разрешение на геолокацию не выдано", Toast.LENGTH_SHORT).show()
        }
    }
    val cartItems = state.products.mapNotNull { product ->
        val quantity = state.cart[product.id] ?: return@mapNotNull null
        product to quantity
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RoundedCard {
                    AddressInputCard(
                        title = "Адрес доставки",
                        address = address,
                        suggestions = addressSuggestions,
                        hint = "Подсказки появятся при вводе",
                        onAddressChange = onAddressChange,
                        onSuggestionSelected = onAddressSuggestionSelected,
                        trailingAction = {
                            Button(
                                onClick = {
                                    if (hasLocationPermission(context)) {
                                        scope.launch { onUseCurrentLocation() }
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Мое место")
                            }
                        },
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = onCommentChange,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        label = { Text("Комментарий к заказу") },
                        shape = RoundedCornerShape(24.dp),
                    )
                }
                RoundedCard {
                    Text("Корзина", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (cartItems.isEmpty()) {
                        Text("Добавьте товары, чтобы увидеть состав заказа", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            cartItems.forEach { (product, quantity) ->
                                CartLineRow(
                                    title = product.name,
                                    subtitle = "${formatQuantity(quantity)} x ${formatMinorPrice(product.priceMinor)}",
                                    total = formatMinorPrice((product.priceMinor.toDouble() * quantity).toLong()),
                                )
                            }
                        }
                    }
                }
                state.quote?.let { quote ->
                    RoundedCard {
                        Text("Сумма", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        KeyValueRow("Филиал", quote.branchName)
                        KeyValueRow("Адрес филиала", quote.branchAddress)
                        KeyValueRow("Товары", formatMinorPrice(quote.subtotalMinor))
                        KeyValueRow("Доставка", formatMinorPrice(quote.deliveryFeeMinor))
                        KeyValueRow("Сервисный сбор", formatMinorPrice(quote.serviceFeeMinor))
                        KeyValueRow("К оплате", formatMinorPrice(quote.totalAmountMinor), emphasize = true)
                    }
                }
                state.activeOrders.firstOrNull()?.let { OrderSummaryCard(it, "Последний заказ") }
            }
        }
        Button(
            onClick = { showPaymentDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            enabled = cartItems.isNotEmpty() && address.isNotBlank(),
        ) {
            Text("Оформить заказ")
        }
        if (showPaymentDialog) {
            PaymentMethodDialog(
                availableMethods = state.quote?.availablePaymentMethods.orEmpty().mapNotNull(PaymentMethod::fromBackendValue),
                onDismiss = { showPaymentDialog = false },
                onConfirm = {
                    showPaymentDialog = false
                    onPlaceOrder(it)
                },
            )
        }
    }
}

@Composable
private fun CategoryBrowseScreen(
    modifier: Modifier,
    state: AppUiState,
    category: OrderCategory,
    address: String,
    latitude: Double?,
    longitude: Double?,
    onBack: () -> Unit,
    onOrganizationSelected: (Int) -> Unit,
    onQuantityChanged: (ProductResponse, Int, String, Double?, Double?) -> Unit,
    onOpenCheckout: () -> Unit,
) {
    var organizationQuery by rememberSaveable(category) { mutableStateOf("") }
    var productQuery by rememberSaveable(category) { mutableStateOf("") }
    var openedOrganizationId by rememberSaveable(category) { mutableStateOf<Int?>(null) }
    val organizations = state.organizations
        .filter { it.matchesCategory(category) }
        .filter { it.name.contains(organizationQuery, ignoreCase = true) || it.legalName.contains(organizationQuery, ignoreCase = true) }
    val products = state.products.filter { it.name.contains(productQuery, ignoreCase = true) }
    val openedOrganization = organizations.firstOrNull { it.id == openedOrganizationId }

    if (openedOrganization != null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(42.dp).clickable(onClick = { openedOrganizationId = null }),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    openedOrganization.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SearchField(
                value = productQuery,
                onValueChange = { productQuery = it },
                placeholder = "Поиск по товарам",
            )
            RoundedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Товары", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Товары этой точки",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.cart.isNotEmpty()) {
                        TextButton(onClick = onOpenCheckout) { Text("К заказу") }
                    }
                }
                if (products.isEmpty()) {
                    Text("Пока здесь пусто", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        products.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                rowItems.forEach { product ->
                                    ProductTile(
                                        modifier = Modifier.weight(1f),
                                        product = product,
                                        quantity = state.cart[product.id] ?: 0.0,
                                        onMinus = { onQuantityChanged(product, -1, address, latitude, longitude) },
                                        onPlus = { onQuantityChanged(product, 1, address, latitude, longitude) },
                                    )
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            state.quote?.let { quote ->
                RoundedCard {
                    KeyValueRow("К оплате", formatMinorPrice(quote.totalAmountMinor), emphasize = true)
                    Button(
                        onClick = onOpenCheckout,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Text("Перейти к заказу")
                    }
                }
            }
            state.backendError?.takeIf { it.isNotBlank() }?.let { ErrorCard(it) }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(42.dp).clickable(onClick = onBack),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(category.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (category == OrderCategory.RESTAURANTS) "Выберите ресторан и соберите заказ" else "Выберите магазин и соберите корзину",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SearchField(
            value = organizationQuery,
            onValueChange = { organizationQuery = it },
            placeholder = if (category == OrderCategory.RESTAURANTS) "Поиск ресторанов" else "Поиск магазинов",
        )
        RoundedCard {
            if (organizations.isEmpty()) {
                Text("Пока по этому запросу ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    organizations.chunked(2).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowItems.forEach { organization ->
                                MerchantGridTile(
                                    modifier = Modifier.weight(1f),
                                    title = organization.name,
                                    selected = state.selectedOrganizationId == organization.id,
                                    category = category,
                                    onClick = {
                                        openedOrganizationId = organization.id
                                        onOrganizationSelected(organization.id)
                                    },
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        state.backendError?.takeIf { it.isNotBlank() }?.let { ErrorCard(it) }
    }
}

@Composable
private fun ProfileTab(
    modifier: Modifier,
    state: AppUiState,
    onSubmitReview: (Int, Int, String) -> Unit,
    onLogout: () -> Unit,
) {
    var orderAlertsEnabled by rememberSaveable { mutableStateOf(true) }
    var courierChatAlertsEnabled by rememberSaveable { mutableStateOf(true) }
    var promoAlertsEnabled by rememberSaveable { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var selectedHistoryOrder by rememberSaveable { mutableStateOf<Int?>(null) }
    val allOrders = remember(state.currentOrder, state.orderHistory) {
        buildList {
            state.currentOrder?.let(::add)
            addAll(state.orderHistory)
        }.associateBy { it.id }.values.toList()
    }
    val selectedHistoryOrderData = allOrders.firstOrNull { it.id == selectedHistoryOrder }
    val savedAddresses = remember(allOrders) {
        allOrders
            .map { it.deliveryAddress.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)
    }
    val favoritePlaces = remember(allOrders, state.organizations) {
        allOrders
            .groupingBy { it.organizationId }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .mapNotNull { (organizationId, ordersCount) ->
                val organization = state.organizations.firstOrNull { it.id == organizationId }
                val title = organization?.name ?: allOrders.firstOrNull { it.organizationId == organizationId }?.branchName
                title?.let { FavoritePlaceUi(title = it, ordersCount = ordersCount) }
            }
    }
    val profileStats = remember(allOrders) {
        ProfileStatsUi(
            ordersCount = allOrders.size,
            deliveredCount = allOrders.count { normalizeOrderStatus(it.status) == "DELIVERED" },
            totalSpentMinor = allOrders.sumOf { it.totalAmountMinor },
            favoriteCategory = allOrders
                .map { order ->
                    if (order.branchName.matchesRestaurantHint()) "Рестораны" else "Магазины"
                }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?: "Пока нет",
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        state.profile?.let { ProfileHeader(it) } ?: EmptyCard("Профиль не загружен")
        RoundedCard {
            Text("Сохраненные адреса", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (savedAddresses.isEmpty()) {
                Text("Адреса появятся после первых заказов", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    savedAddresses.forEachIndexed { index, savedAddress ->
                        QuickInfoRow(
                            title = when (index) {
                                0 -> "Основной"
                                1 -> "Часто используемый"
                                else -> "Адрес ${index + 1}"
                            },
                            value = savedAddress,
                            accent = MaterialTheme.colorScheme.primary,
                            clickable = true,
                        )
                    }
                }
            }
        }
        RoundedCard {
            Text("Избранные точки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (favoritePlaces.isEmpty()) {
                Text("Любимые рестораны и магазины появятся после нескольких заказов", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    favoritePlaces.forEach { place ->
                        QuickInfoRow(
                            title = place.title,
                            value = "${place.ordersCount} заказ${place.ordersCount.russianPlural("ов", "", "а")}",
                            accent = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }
        RoundedCard {
            Text("Уведомления", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            NotificationToggleRow(
                title = "Статус заказа",
                subtitle = "Изменения этапов и подтверждение доставки",
                checked = orderAlertsEnabled,
                onCheckedChange = { orderAlertsEnabled = it },
            )
            NotificationToggleRow(
                title = "Сообщения курьера",
                subtitle = "Новые сообщения в чате по заказу",
                checked = courierChatAlertsEnabled,
                onCheckedChange = { courierChatAlertsEnabled = it },
            )
            NotificationToggleRow(
                title = "Акции и промокоды",
                subtitle = "Редкие полезные предложения",
                checked = promoAlertsEnabled,
                onCheckedChange = { promoAlertsEnabled = it },
            )
            NotificationToggleRow(
                title = "Звук уведомлений",
                subtitle = "Сигнал для срочных событий",
                checked = soundEnabled,
                onCheckedChange = { soundEnabled = it },
            )
        }
        RoundedCard {
            Text("Моя статистика", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatsTile(
                    modifier = Modifier.weight(1f),
                    title = "${profileStats.ordersCount}",
                    subtitle = "Всего заказов",
                )
                StatsTile(
                    modifier = Modifier.weight(1f),
                    title = "${profileStats.deliveredCount}",
                    subtitle = "Доставлено",
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatsTile(
                    modifier = Modifier.weight(1f),
                    title = formatMinorPrice(profileStats.totalSpentMinor),
                    subtitle = "Потрачено",
                )
                StatsTile(
                    modifier = Modifier.weight(1f),
                    title = profileStats.favoriteCategory,
                    subtitle = "Любимая категория",
                )
            }
        }
        RoundedCard {
            Text("Текущий адрес", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            state.currentOrder?.deliveryAddress?.takeIf { it.isNotBlank() }?.let { ClickableAddress(it) }
                ?: Text("Адрес появится после первого заказа", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RoundedCard {
                Text("История заказов", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val history = state.orderHistory.filter { state.currentOrder?.id != it.id }.sortedByDescending { it.createdAt }
                if (history.isEmpty()) {
                    Text("История пока пустая", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        history.forEach { order ->
                            OrderHistoryRow(
                                order = order,
                                onClick = { selectedHistoryOrder = order.id },
                            )
                        }
                    }
                }
            }
        TextButton(onClick = onLogout) {
            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Выйти")
        }
        state.backendError?.takeIf { it.isNotBlank() }?.let { ErrorCard(it) }
        Spacer(Modifier.height(80.dp))
    }
    selectedHistoryOrderData?.let { order ->
        OrderHistoryDialog(
            order = order,
            onDismiss = { selectedHistoryOrder = null },
            onSubmitReview = { _, rating, comment ->
                onSubmitReview(order.id, rating, comment)
                selectedHistoryOrder = null
            },
        )
    }
}

private data class FavoritePlaceUi(
    val title: String,
    val ordersCount: Int,
)

private data class ProfileStatsUi(
    val ordersCount: Int,
    val deliveredCount: Int,
    val totalSpentMinor: Long,
    val favoriteCategory: String,
)

@Composable
private fun QuickInfoRow(
    title: String,
    value: String,
    accent: Color,
    clickable: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        modifier = if (clickable) Modifier.clickable {} else Modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(accent, CircleShape),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun StatsTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        placeholder = { Text(placeholder) },
        shape = RoundedCornerShape(24.dp),
    )
}

@Composable
private fun MerchantGridTile(
    modifier: Modifier = Modifier,
    title: String,
    selected: Boolean,
    category: OrderCategory,
    onClick: () -> Unit,
) {
    val brandColor = when {
        selected -> MaterialTheme.colorScheme.primary
        category == OrderCategory.RESTAURANTS -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.32f)
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "merchant-grid-scale",
    )
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = brandColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (category == OrderCategory.RESTAURANTS) Icons.Rounded.Restaurant else Icons.Rounded.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Text(title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (selected) "Каталог открыт" else "Открыть каталог",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CartLineRow(title: String, subtitle: String, total: String) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Text(total, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PaymentMethodDialog(
    availableMethods: List<PaymentMethod>,
    onDismiss: () -> Unit,
    onConfirm: (PaymentMethod) -> Unit,
) {
    val methods = availableMethods.ifEmpty { PaymentMethod.entries }
    var selectedMethod by rememberSaveable(methods.firstOrNull()?.backendValue) { mutableStateOf(methods.firstOrNull() ?: PaymentMethod.CASH) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Способ оплаты") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                methods.forEach { method ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                        modifier = Modifier.fillMaxWidth().clickable { selectedMethod = method },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(method.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(method.title, fontWeight = FontWeight.SemiBold)
                                Text(method.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RadioButton(selected = selectedMethod == method, onClick = { selectedMethod = method })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedMethod) }, shape = RoundedCornerShape(18.dp)) {
                Text("Подтвердить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun SupportMessageBubble(
    text: String,
    isMine: Boolean,
    timestamp: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text)
                Text(timestamp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HeroCard(title: String, body: String, actions: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(34.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            actions()
        }
    }
}

@Composable
private fun AddressHeaderCard(address: String, amount: String, onAddressClick: () -> Unit, onLocationClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier.animateContentSize(
            animationSpec = tween(320, easing = FastOutSlowInEasing),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(44.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LocationOn, contentDescription = null) }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.clickable(onClick = onAddressClick)) {
                    Text("Адрес доставки", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = address.ifBlank { "Выберите адрес" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                ActionChip(amount, Icons.Rounded.ShoppingBag, onClick = {})
                Spacer(Modifier.height(6.dp))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.clickable(onClick = onLocationClick)) {
                    Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Мое местоположение")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundedCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.animateContentSize(
            animationSpec = tween(320, easing = FastOutSlowInEasing),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.96f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "pill-selection-scale",
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ActionChip(text: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), modifier = Modifier.clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun OrganizationTile(title: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        modifier = Modifier.width(148.dp).clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (selected) "Выбрано для заказа" else "Нажмите, чтобы открыть", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun CategoryTile(
    modifier: Modifier = Modifier,
    category: OrderCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(30.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shadowElevation = if (selected) 6.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (category == OrderCategory.RESTAURANTS) Icons.Rounded.DeliveryDining else Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Text(category.title, fontWeight = FontWeight.Bold)
            Text(category.subtitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun ProductTile(
    modifier: Modifier = Modifier,
    product: ProductResponse,
    quantity: Double,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Card(
        modifier = modifier.animateContentSize(
            animationSpec = tween(240, easing = FastOutSlowInEasing),
        ),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.fillMaxWidth().height(92.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(34.dp))
                }
            }
            Text(product.name, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${formatMinorPrice(product.priceMinor)} за ${product.measure.lowercase(Locale.getDefault())}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                CircleActionButton(onMinus, "Убавить", Icons.Rounded.Remove)
                Text(formatQuantity(quantity), fontWeight = FontWeight.Bold)
                CircleActionButton(onPlus, "Добавить", Icons.Rounded.Add)
            }
        }
    }
}

@Composable
private fun CircleActionButton(onClick: () -> Unit, label: String, symbol: ImageVector) {
    Surface(modifier = Modifier.size(38.dp).clickable(onClick = onClick), shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
        Box(contentAlignment = Alignment.Center) {
            Icon(symbol, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
@Composable
private fun OrderSummaryCard(
    order: OrderResponse,
    title: String,
    compact: Boolean = false,
) {
    RoundedCard {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = if (compact) TextAlign.Center else TextAlign.Start,
        )
        Text(
            text = statusLabel(order.status),
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = if (compact) TextAlign.Center else TextAlign.Start,
        )
        if (compact) {
            Text(
                text = "#${order.id} • ${formatMinorPrice(order.totalAmountMinor)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                text = order.deliveryAddress,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("#${order.id}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMinorPrice(order.totalAmountMinor), fontWeight = FontWeight.Bold)
            }
            ClickableAddress(order.deliveryAddress)
        }
        if (!compact) {
            KeyValueRow("Филиал", order.branchName)
            KeyValueRow("Адрес филиала", order.branchAddress)
            KeyValueRow("Оплата", paymentMethodLabel(order.paymentMethod))
            Spacer(Modifier.height(6.dp))
            order.items.forEach { item ->
                KeyValueRow("${item.productName} x ${formatQuantity(item.quantity)}", formatMinorPrice(item.lineTotalMinor))
            }
            KeyValueRow("Сервисный сбор", formatMinorPrice(order.serviceFeeMinor))
        } else {
            Text(
                text = "${order.items.size} поз. • ${shortPaymentMethodLabel(order.paymentMethod)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        if (!compact) {
            KeyValueRow("Итого", formatMinorPrice(order.totalAmountMinor), emphasize = true)
        }
        Text(
            text = buildStatusMetaLine(order),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = if (compact) TextAlign.Center else TextAlign.Start,
        )
        if (!compact) {
            order.customerComment?.takeIf { it.isNotBlank() }?.let { KeyValueRow("Комментарий", it) }
        }
    }
}

@Composable
private fun OrderTimelineCard(order: OrderResponse) {
    val stages = remember(order.status, order.history, order.customerConfirmedAt) {
        orderTimelineStages(order)
    }
    val activeIndex = stages.indexOfLast { it.isActive }.coerceAtLeast(0)
    RoundedCard {
        Text("Этапы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.Top,
        ) {
            stages.forEachIndexed { index, stage ->
                TimelineStage(stage = stage, isPast = index < activeIndex)
                if (index < stages.lastIndex) {
                    TimelineConnector(isCompleted = index < activeIndex)
                }
            }
        }
        terminalStatusNote(order)?.let { note ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            ) {
                Text(
                    text = note,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DeliveryConfirmationCard(
    order: OrderResponse,
    onConfirmDelivered: () -> Unit,
) {
    val normalizedStatus = normalizeOrderStatus(order.status)
    if (normalizedStatus !in setOf("AWAITING_CUSTOMER_CONFIRMATION", "DELIVERED")) return
    val pulse = rememberInfiniteTransition(label = "delivery-confirm-pulse")
    val emphasis by pulse.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "delivery-confirm-alpha",
    )
    RoundedCard {
        if (normalizedStatus == "DELIVERED" && order.customerConfirmedAt != null) {
            Text(
                "Получено",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                "Заказ закрыт",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        } else {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = emphasis),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    ) {
                        Text(
                            text = "Финальный шаг",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        text = "Курьер привёз заказ",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Подтвердите получение, чтобы закрыть заказ и сохранить его в истории.",
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    order.deliveryConfirmationDeadlineAt?.let {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        ) {
                            Text(
                                text = "Подтвердите до ${formatApiDate(it)}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Button(
                        onClick = onConfirmDelivered,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        Text("Да, заказ получен")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(order: OrderResponse, onSubmitReview: (Int, Int, String) -> Unit) {
    if (normalizeOrderStatus(order.status) != "DELIVERED" || order.rating != null) return
    var selectedRating by rememberSaveable(order.id) { mutableIntStateOf(5) }
    var comment by rememberSaveable(order.id) { mutableStateOf("") }
    val quickReplies = remember(order.id) {
        listOf(
            "Быстрая доставка",
            "Вежливый курьер",
            "Все аккуратно",
            "Привез вовремя",
            "Легко связаться",
        )
    }
    fun toggleQuickReply(reply: String) {
        comment = if (comment.contains(reply, ignoreCase = true)) {
            comment
                .replace(", $reply", "", ignoreCase = true)
                .replace("$reply, ", "", ignoreCase = true)
                .replace(reply, "", ignoreCase = true)
                .replace(",,", ",")
                .trim(' ', ',')
        } else {
            listOf(comment.trim(), reply)
                .filter { it.isNotBlank() }
                .joinToString(", ")
        }
    }
    RoundedCard {
        Text("Отзыв о курьере", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = order.courier?.courierName?.let { "Как прошла доставка с $it?" } ?: "Как прошла доставка?",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            (1..5).forEach { rating ->
                IconButton(onClick = { selectedRating = rating }) {
                    Icon(
                        imageVector = if (rating <= selectedRating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Оценка $rating",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
        Text(
            text = when (selectedRating) {
                5 -> "Все прошло отлично"
                4 -> "Хорошая доставка"
                3 -> "Нормально"
                2 -> "Есть замечания"
                else -> "Нужно улучшить сервис"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text("Быстрые ответы", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickReplies.forEach { reply ->
                Pill(
                    text = reply,
                    selected = comment.contains(reply, ignoreCase = true),
                    onClick = { toggleQuickReply(reply) },
                )
            }
        }
        OutlinedTextField(
            value = comment,
            onValueChange = { comment = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            label = { Text("Комментарий") },
            placeholder = { Text("Например: быстрая доставка и очень вежливый курьер") },
            shape = RoundedCornerShape(22.dp),
        )
        Button(
            onClick = { onSubmitReview(order.id, selectedRating, comment) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
        ) {
            Text("Отправить отзыв")
        }
    }
}

@Composable
private fun TimelineStage(stage: TimelineStageUi, isPast: Boolean) {
    val color = when {
        stage.isActive -> MaterialTheme.colorScheme.primary
        stage.isDone || isPast -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Column(
        modifier = Modifier.width(92.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier.size(18.dp),
            shape = CircleShape,
            color = color,
            shadowElevation = if (stage.isActive) 8.dp else 0.dp,
        ) {}
        Text(
            text = stage.title,
            fontWeight = if (stage.isActive) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stage.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun TimelineConnector(isCompleted: Boolean) {
    Box(
        modifier = Modifier
            .width(36.dp)
            .padding(top = 8.dp)
            .height(2.dp)
            .background(
                if (isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(999.dp),
            ),
    )
}

@Composable
private fun OrderHistoryRow(order: OrderResponse, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.animateContentSize(
            animationSpec = tween(260, easing = FastOutSlowInEasing),
        ).clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("#${order.id}", fontWeight = FontWeight.SemiBold)
                Text(formatMinorPrice(order.totalAmountMinor), fontWeight = FontWeight.Bold)
            }
            Text(statusLabel(order.status), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            ClickableAddress(order.deliveryAddress)
            Text(
                text = if (order.rating != null) "Нажмите, чтобы посмотреть отзыв" else "Нажмите, чтобы открыть заказ",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(formatApiDate(order.createdAt), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EventRow(event: OrderRealtimeEvent) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.animateContentSize(
            animationSpec = tween(240, easing = FastOutSlowInEasing),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    event.message?.takeIf { it.isNotBlank() } ?: statusLabel(event.status ?: event.type),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                event.status?.takeIf { it != event.type }?.let {
                    Text(statusLabel(it), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(formatEventTime(event.createdAt), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OrderHistoryDialog(
    order: OrderResponse,
    onDismiss: () -> Unit,
    onSubmitReview: (Int, Int, String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Заказ #${order.id}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = statusLabel(order.status),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formatApiDate(order.createdAt),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ClickableAddress(order.deliveryAddress)
                KeyValueRow("Филиал", order.branchName)
                KeyValueRow("Оплата", paymentMethodLabel(order.paymentMethod))
                KeyValueRow("Итого", formatMinorPrice(order.totalAmountMinor), emphasize = true)
                if (order.items.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        order.items.forEach { item ->
                            KeyValueRow(
                                label = "${item.productName} x ${formatQuantity(item.quantity)}",
                                value = formatMinorPrice(item.lineTotalMinor),
                            )
                        }
                    }
                }
                when {
                    order.rating != null -> ExistingReviewCard(order)
                    normalizeOrderStatus(order.status) == "DELIVERED" -> ReviewCard(order = order, onSubmitReview = onSubmitReview)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}

@Composable
private fun ExistingReviewCard(order: OrderResponse) {
    RoundedCard {
        Text("Ваш отзыв", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            (1..5).forEach { rating ->
                Icon(
                    imageVector = if (rating <= (order.rating ?: 0)) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = order.reviewComment?.takeIf { it.isNotBlank() } ?: "Отзыв сохранен без комментария",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ProfileHeader(profile: AccountProfileResponse) {
    RoundedCard {
        Text(
            text = profile.fullName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        KeyValueRow("Email", profile.email)
        KeyValueRow("Роль", profile.role)
        KeyValueRow("Статус", profile.status)
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, emphasize: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(0.58f),
            textAlign = TextAlign.End,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ClickableAddress(address: String) {
    val context = LocalContext.current
    Text(
        text = address,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { openAddressOnMap(context, address) },
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ErrorCard(message: String) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Text(text = message, modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@Composable
private fun EmptyCard(message: String) {
    Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
        Text(text = message, modifier = Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatMinorPrice(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU"))
    return "${formatter.format(amount / 100.0)} ₽"
}

private fun formatQuantity(quantity: Double): String {
    return if (quantity % 1.0 == 0.0) quantity.toInt().toString() else quantity.toString()
}

private fun statusLabel(status: String): String = when (status.uppercase(Locale.getDefault())) {
    "AWAITING_STORE_CONFIRMATION" -> "Ждет подтверждения"
    "CREATED" -> "Создан"
    "QUOTED" -> "Рассчитан"
    "CONFIRMED" -> "Подтвержден"
    "ASSEMBLING" -> "Собирают"
    "READY_FOR_PICKUP" -> "Готов к выдаче"
    "COURIER_ASSIGNED" -> "Курьер назначен"
    "PICKED_UP" -> "Забран"
    "ON_THE_WAY" -> "В пути"
    "IN_TRANSIT" -> "В пути"
    "AWAITING_CUSTOMER_CONFIRMATION" -> "Ждет подтверждения"
    "DELIVERED" -> "Доставлен"
    "CANCELLED" -> "Отменен"
    "FAILED" -> "Не доставлен"
    else -> status
}

private data class TimelineStageUi(
    val title: String,
    val caption: String,
    val isDone: Boolean,
    val isActive: Boolean,
)

private data class TimelineStageDefinition(
    val title: String,
    val caption: String,
    val keys: Set<String>,
)

private fun orderTimelineStages(order: OrderResponse): List<TimelineStageUi> {
    val currentStatus = normalizeOrderStatus(order.status)
    val historyStatuses = order.history.map { normalizeOrderStatus(it.status) }.toSet()
    val stageDefinitions = listOf(
        TimelineStageDefinition(
            title = "Принят",
            caption = "Заказ создан",
            keys = setOf("CREATED", "QUOTED", "CONFIRMED", "AWAITING_STORE_CONFIRMATION"),
        ),
        TimelineStageDefinition(
            title = "Сборка",
            caption = "Собирают",
            keys = setOf("ASSEMBLING"),
        ),
        TimelineStageDefinition(
            title = "Курьер",
            caption = "Назначен",
            keys = setOf("READY_FOR_PICKUP", "COURIER_ASSIGNED"),
        ),
        TimelineStageDefinition(
            title = "В пути",
            caption = "Едет к вам",
            keys = setOf("PICKED_UP", "ON_THE_WAY", "IN_TRANSIT"),
        ),
        TimelineStageDefinition(
            title = "Подтверждение",
            caption = "Нужен ваш ответ",
            keys = setOf("AWAITING_CUSTOMER_CONFIRMATION"),
        ),
        TimelineStageDefinition(
            title = "Готово",
            caption = "Завершен",
            keys = setOf("DELIVERED"),
        ),
    )
    val activeIndex = stageDefinitions.indexOfFirst { definition -> currentStatus in definition.keys }
        .let { if (it == -1) 0 else it }

    return stageDefinitions.mapIndexed { index, definition ->
        TimelineStageUi(
            title = definition.title,
            caption = definition.caption,
            isDone = definition.keys.any(historyStatuses::contains) || index < activeIndex,
            isActive = (currentStatus in definition.keys) ||
                (index == activeIndex && currentStatus !in setOf("CANCELLED", "FAILED")),
        )
    }
}

private fun normalizeOrderStatus(status: String): String = when (status.uppercase(Locale.getDefault())) {
    "IN_TRANSIT" -> "ON_THE_WAY"
    else -> status.uppercase(Locale.getDefault())
}

private fun terminalStatusNote(order: OrderResponse): String? = when (normalizeOrderStatus(order.status)) {
    "AWAITING_CUSTOMER_CONFIRMATION" -> buildString {
        append("Курьер завершил доставку.")
        order.deliveryConfirmationDeadlineAt?.let { append(" Подтвердите до ${formatApiDate(it)}.") }
    }
    "DELIVERED" -> "Заказ подтвержден."
    "CANCELLED" -> "Заказ отменен."
    "FAILED" -> "Доставка не завершена."
    else -> null
}

private fun buildStatusMetaLine(order: OrderResponse): String = buildString {
    append("Создан ${formatApiDate(order.createdAt)}")
    order.deliveryConfirmationDeadlineAt?.let { append(" • До ${formatApiDate(it)}") }
    order.customerConfirmedAt?.let { append(" • Подтвержден ${formatApiDate(it)}") }
}

private fun formatEventTime(raw: String): String = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        OffsetDateTime.parse(raw).format(DateTimeFormatter.ofPattern("HH:mm"))
    } else {
        TODO("VERSION.SDK_INT < O")
    }
}.getOrElse { raw.takeLast(8).take(5) }

private fun paymentMethodLabel(method: String): String = when (method.uppercase(Locale.getDefault())) {
    "CASH_ON_DELIVERY" -> "Наличными при получении"
    "CARD_ON_DELIVERY" -> "Картой при получении"
    else -> method
}

private fun String.matchesRestaurantHint(): Boolean {
    val source = lowercase(Locale.getDefault())
    return listOf("restaurant", "ресторан", "кафе", "coffee", "pizza", "бургер", "sushi", "суши", "еда", "food")
        .any { source.contains(it) }
}

private fun Int.russianPlural(many: String, one: String, few: String): String {
    val mod10 = this % 10
    val mod100 = this % 100
    return when {
        mod10 == 1 && mod100 != 11 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}

private fun shortPaymentMethodLabel(method: String): String = when (method.uppercase(Locale.getDefault())) {
    "CASH_ON_DELIVERY" -> "Наличные"
    "CARD_ON_DELIVERY" -> "Карта"
    else -> paymentMethodLabel(method)
}

private fun formatApiDate(raw: String): String = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        OffsetDateTime.parse(raw).format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
    } else {
        TODO("VERSION.SDK_INT < O")
    }
}.getOrElse { raw.replace("T", " ").take(16) }

private fun openAddressOnMap(context: Context, address: String) {
    if (address.isBlank()) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(address)}"))
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun hasLocationPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
}

private fun com.example.whatdelivery_client.data.OrganizationResponse.matchesCategory(category: OrderCategory): Boolean {
    val source = "${name} ${legalName}".lowercase(Locale.getDefault())
    val restaurantHints = listOf(
        "restaurant", "ресторан", "кафе", "coffee", "pizza", "бургер", "sushi", "суши", "еда", "food"
    )
    val productHints = listOf(
        "market", "shop", "store", "лавка", "маркет", "продукты", "гипер", "супермаркет", "магазин"
    )
    return when (category) {
        OrderCategory.RESTAURANTS -> restaurantHints.any { source.contains(it) } || productHints.none { source.contains(it) }
        OrderCategory.PRODUCTS -> productHints.any { source.contains(it) }
    }
}

private data class ResolvedLocation(
    val address: String,
    val latitude: Double,
    val longitude: Double,
)

private suspend fun resolveAddressQuery(context: Context, query: String): ResolvedLocation? = withContext(Dispatchers.IO) {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isBlank()) return@withContext null

    resolveAddressSuggestions(context, normalizedQuery).firstOrNull()
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentAddress(context: Context): ResolvedLocation? = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
    val location = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .asSequence()
        .filter { manager.isProviderEnabled(it) }
        .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time }
        ?: return@withContext null

    val geocoder = Geocoder(context, Locale.forLanguageTag("ru-RU"))
    val resolvedAddress = runCatching {
        @Suppress("DEPRECATION")
        geocoder.getFromLocation(location.latitude, location.longitude, 1)
            ?.firstOrNull()
            ?.getAddressLine(0)
    }.getOrNull()

    ResolvedLocation(
        address = resolvedAddress ?: "${location.latitude}, ${location.longitude}",
        latitude = location.latitude,
        longitude = location.longitude,
    )
}

private suspend fun resolveAddressSuggestions(context: Context, query: String): List<ResolvedLocation> = withContext(Dispatchers.IO) {
    val normalizedQuery = query.trim()
    if (normalizedQuery.length < 3) return@withContext emptyList()

    val yandexSuggestions = resolveAddressSuggestionsFromYandex(normalizedQuery)
    if (yandexSuggestions.isNotEmpty()) return@withContext yandexSuggestions

    val geocoder = Geocoder(context, Locale.forLanguageTag("ru-RU"))
    runCatching {
        @Suppress("DEPRECATION")
        geocoder.getFromLocationName(normalizedQuery, 5).orEmpty()
    }.getOrDefault(emptyList())
        .mapNotNull { result ->
            val resolvedAddress = result.getAddressLine(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ResolvedLocation(
                address = resolvedAddress,
                latitude = result.latitude,
                longitude = result.longitude,
            )
        }
        .distinctBy { suggestion -> suggestion.address.lowercase(Locale.getDefault()) }
}

private fun resolveAddressSuggestionsFromYandex(query: String): List<ResolvedLocation> {
    val apiKey = BuildConfig.PLACES_API_KEY.takeIf { it.isNotBlank() } ?: return emptyList()
    val request = Request.Builder()
        .url(
            "https://geocode-maps.yandex.ru/1.x/?" +
                "apikey=${Uri.encode(apiKey)}&format=json&lang=ru_RU&results=5&geocode=${Uri.encode(query)}"
        )
        .build()

    return runCatching {
        yandexGeoHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use emptyList()
            val body = response.body?.string().orEmpty()
            val root = com.google.gson.JsonParser.parseString(body).asJsonObject
            val members = root
                .getAsJsonObject("response")
                ?.getAsJsonObject("GeoObjectCollection")
                ?.getAsJsonArray("featureMember")
                ?: return@use emptyList()

            members.mapNotNull { member ->
                val geoObject = member.asJsonObject.getAsJsonObject("GeoObject") ?: return@mapNotNull null
                val point = geoObject.getAsJsonObject("Point")?.get("pos")?.asString ?: return@mapNotNull null
                val address = geoObject
                    .getAsJsonObject("metaDataProperty")
                    ?.getAsJsonObject("GeocoderMetaData")
                    ?.getAsJsonObject("Address")
                    ?.get("formatted")
                    ?.asString
                    ?: geoObject.get("name")?.asString
                    ?: return@mapNotNull null
                val parts = point.split(" ")
                val longitude = parts.getOrNull(0)?.toDoubleOrNull() ?: return@mapNotNull null
                val latitude = parts.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
                ResolvedLocation(
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                )
            }
        }
    }.getOrDefault(emptyList())
        .distinctBy { suggestion -> suggestion.address.lowercase(Locale.getDefault()) }
}
