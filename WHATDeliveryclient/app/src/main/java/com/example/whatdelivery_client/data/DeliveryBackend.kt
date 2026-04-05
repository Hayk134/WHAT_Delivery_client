package com.example.whatdelivery_client.data

import android.content.Context
import com.google.gson.FieldNamingPolicy
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

private const val BACKEND_HOST = "100.73.27.125:8989"
private const val BASE_HTTP_URL = "http://$BACKEND_HOST/"
private const val BASE_WS_URL = "ws://$BACKEND_HOST/"

data class RegisterRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val role: String = "CUSTOMER",
)

data class LoginRequest(
    val email: String,
    val password: String,
)

data class AuthTokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val role: String,
    val accountId: Int,
    val organizationId: Int?,
)

data class AccountProfileResponse(
    val id: Int,
    val email: String,
    val fullName: String,
    val role: String,
    val status: String,
    val organizationId: Int?,
)

data class OrganizationResponse(
    val id: Int,
    val name: String,
    val legalName: String,
    val status: String,
)

data class ProductResponse(
    val id: Int,
    val organizationId: Int,
    val name: String,
    val measure: String,
    val priceMinor: Long,
    val status: String,
)

data class OrderItemRequest(
    val productId: Int,
    val quantity: Double,
    val measure: String,
)

data class OrderQuoteRequest(
    val destinationAddress: String,
    val destinationLatitude: Double,
    val destinationLongitude: Double,
    val organizationId: Int,
    val items: List<OrderItemRequest>,
)

data class CreateOrderRequest(
    val destinationAddress: String,
    val destinationLatitude: Double,
    val destinationLongitude: Double,
    val organizationId: Int,
    val items: List<OrderItemRequest>,
    val comment: String?,
    val paymentMethod: String,
)

data class OrderQuoteLineResponse(
    val productId: Int,
    val productName: String,
    val measure: String,
    val quantity: Double,
    val priceMinor: Long,
    val lineTotalMinor: Long,
)

data class OrderQuoteResponse(
    val organizationId: Int,
    val branchId: Int,
    val branchName: String,
    val branchAddress: String,
    val branchLatitude: Double,
    val branchLongitude: Double,
    val items: List<OrderQuoteLineResponse>,
    val subtotalMinor: Long,
    val deliveryFeeMinor: Long,
    val courierPayoutMinor: Long,
    val serviceFeeMinor: Long,
    val totalAmountMinor: Long,
    val availablePaymentMethods: List<String>,
    val currency: String,
)

data class OrderItemResponse(
    val productId: Int,
    val productName: String,
    val measure: String,
    val quantity: Double,
    val priceMinor: Long,
    val lineTotalMinor: Long,
)

data class CourierInfoResponse(
    val courierId: Int,
    val courierName: String,
)

data class OrderStatusHistoryResponse(
    val status: String,
    val changedBy: String,
    val changedAt: String,
    val note: String?,
)

data class OrderResponse(
    val id: Int,
    val customerAccountId: Int,
    val organizationId: Int,
    val branchId: Int,
    val branchName: String,
    val branchAddress: String,
    val branchLatitude: Double,
    val branchLongitude: Double,
    val courier: CourierInfoResponse?,
    val courierLatitude: Double?,
    val courierLongitude: Double?,
    val status: String,
    val deliveryAddress: String,
    val deliveryLatitude: Double,
    val deliveryLongitude: Double,
    val customerComment: String?,
    val paymentMethod: String,
    val subtotalMinor: Long,
    val deliveryFeeMinor: Long,
    val serviceFeeMinor: Long,
    val totalAmountMinor: Long,
    val courierPayoutMinor: Long,
    val rating: Int?,
    val reviewComment: String?,
    val cancellationReason: String?,
    val deliveryConfirmationDeadlineAt: String?,
    val customerConfirmedAt: String?,
    val createdAt: String,
    val updatedAt: String,
    val items: List<OrderItemResponse>,
    val history: List<OrderStatusHistoryResponse>,
)

data class OrderRealtimeEvent(
    val type: String,
    val orderId: Int,
    val status: String?,
    val courierLatitude: Double?,
    val courierLongitude: Double?,
    val deliveryConfirmationDeadlineAt: String?,
    val customerConfirmedAt: String?,
    val message: String?,
    val createdAt: String,
)

data class ReviewRequest(
    val rating: Int,
    val comment: String?,
)

data class OrderChatMessageRequest(
    val text: String,
)

data class OrderChatMessageResponse(
    val id: Int,
    val chatId: Int,
    val senderAccountId: Int,
    val senderRole: String,
    val text: String,
    val createdAt: String,
)

data class OrderChatResponse(
    val id: Int,
    val orderId: Int,
    val customerAccountId: Int,
    val courierAccountId: Int,
    val status: String,
    val createdAt: String,
    val archivedAt: String?,
    val messages: List<OrderChatMessageResponse>,
)

data class OrderChatRealtimeEvent(
    val type: String,
    val chatId: Int,
    val status: String?,
    val message: OrderChatMessageResponse?,
    val createdAt: String,
)

data class SupportChatCreateRequest(
    val orderId: Int?,
    val openingMessage: String,
)

data class SupportMessageRequest(
    val text: String,
)

data class SupportMessageResponse(
    val id: Int,
    val chatId: Int,
    val senderAccountId: Int,
    val senderRole: String,
    val text: String,
    val createdAt: String,
)

data class SupportChatResponse(
    val id: Int,
    val customerAccountId: Int,
    val orderId: Int?,
    val status: String,
    val createdAt: String,
    val updatedAt: String?,
    val messages: List<SupportMessageResponse>,
)

data class SupportChatRealtimeEvent(
    val type: String,
    val chatId: Int,
    val status: String?,
    val message: SupportMessageResponse?,
    val createdAt: String,
)

interface DeliveryApi {
    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthTokenResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthTokenResponse

    @GET("api/v1/auth/me")
    suspend fun me(): AccountProfileResponse

    @GET("api/v1/customer/organizations")
    suspend fun organizations(): List<OrganizationResponse>

    @GET("api/v1/customer/organizations/{organizationId}/catalog")
    suspend fun catalog(@Path("organizationId") organizationId: Int): List<ProductResponse>

    @POST("api/v1/customer/orders/quote")
    suspend fun quote(@Body body: OrderQuoteRequest): OrderQuoteResponse

    @POST("api/v1/customer/orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): OrderResponse

    @GET("api/v1/customer/orders/current")
    suspend fun currentOrder(): OrderResponse

    @GET("api/v1/customer/orders")
    suspend fun orders(): List<OrderResponse>

    @POST("api/v1/customer/orders/{orderId}/review")
    suspend fun leaveReview(
        @Path("orderId") orderId: Int,
        @Body body: ReviewRequest,
    ): OrderResponse

    @POST("api/v1/customer/orders/{orderId}/confirm-delivery")
    suspend fun confirmDelivery(@Path("orderId") orderId: Int): OrderResponse

    @GET("api/v1/customer/orders/{orderId}/chat")
    suspend fun orderChat(@Path("orderId") orderId: Int): OrderChatResponse

    @POST("api/v1/customer/orders/{orderId}/chat/messages")
    suspend fun sendOrderChatMessage(
        @Path("orderId") orderId: Int,
        @Body body: OrderChatMessageRequest,
    ): OrderChatResponse

    @POST("api/v1/customer/support/chats")
    suspend fun openSupportChat(@Body body: SupportChatCreateRequest): SupportChatResponse

    @GET("api/v1/customer/support/chats")
    suspend fun supportChats(): List<SupportChatResponse>

    @GET("api/v1/customer/support/chats/{chatId}")
    suspend fun supportChat(@Path("chatId") chatId: Int): SupportChatResponse

    @POST("api/v1/customer/support/chats/{chatId}/messages")
    suspend fun sendSupportMessage(
        @Path("chatId") chatId: Int,
        @Body body: SupportMessageRequest,
    ): SupportChatResponse

    @POST("api/v1/customer/support/chats/{chatId}/close")
    suspend fun closeSupportChat(@Path("chatId") chatId: Int): SupportChatResponse
}

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("delivery_session", Context.MODE_PRIVATE)

    var accessToken: String?
        get() = prefs.getString("access_token", null)
        set(value) = prefs.edit().putString("access_token", value).apply()

    var refreshToken: String?
        get() = prefs.getString("refresh_token", null)
        set(value) = prefs.edit().putString("refresh_token", value).apply()

    fun clear() {
        prefs.edit()
            .remove("access_token")
            .remove("refresh_token")
            .apply()
    }

}

class DeliveryRepository(context: Context) {
    private val sessionStore = SessionStore(context.applicationContext)
    private val gson: Gson = GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.IDENTITY)
        .create()

    private val authInterceptor = okhttp3.Interceptor { chain ->
        val token = sessionStore.accessToken
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder().addHeader("Authorization", "Bearer $token").build()
        }
        chain.proceed(request)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_HTTP_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    val api: DeliveryApi = retrofit.create(DeliveryApi::class.java)

    fun currentToken(): String? = sessionStore.accessToken

    suspend fun login(email: String, password: String): AuthTokenResponse {
        val response = api.login(LoginRequest(email, password))
        persistTokens(response)
        return response
    }

    suspend fun register(fullName: String, email: String, password: String): AuthTokenResponse {
        val response = api.register(RegisterRequest(email = email, password = password, fullName = fullName))
        persistTokens(response)
        return response
    }

    suspend fun me(): AccountProfileResponse = api.me()

    suspend fun organizations(): List<OrganizationResponse> = api.organizations().filter { it.status == "ACTIVE" }

    suspend fun catalog(organizationId: Int): List<ProductResponse> =
        api.catalog(organizationId).filter { it.status == "ACTIVE" }

    suspend fun quote(body: OrderQuoteRequest): OrderQuoteResponse = api.quote(body)

    suspend fun createOrder(body: CreateOrderRequest): OrderResponse = api.createOrder(body)

    suspend fun currentOrder(): OrderResponse? = try {
        api.currentOrder()
    } catch (error: HttpException) {
        if (error.code() == 404) null else throw error
    }

    suspend fun orderHistory(): List<OrderResponse> = api.orders()

    suspend fun leaveReview(orderId: Int, rating: Int, comment: String?): OrderResponse =
        api.leaveReview(orderId, ReviewRequest(rating = rating, comment = comment?.takeIf { it.isNotBlank() }))

    suspend fun confirmDelivery(orderId: Int): OrderResponse = api.confirmDelivery(orderId)

    suspend fun orderChat(orderId: Int): OrderChatResponse? = try {
        api.orderChat(orderId)
    } catch (error: HttpException) {
        if (error.code() == 404) null else throw error
    }

    suspend fun sendOrderChatMessage(orderId: Int, text: String): OrderChatResponse =
        api.sendOrderChatMessage(orderId, OrderChatMessageRequest(text))

    suspend fun supportChats(): List<SupportChatResponse> = api.supportChats()

    suspend fun supportChat(chatId: Int): SupportChatResponse = api.supportChat(chatId)

    suspend fun openSupportChat(orderId: Int?, openingMessage: String): SupportChatResponse =
        api.openSupportChat(SupportChatCreateRequest(orderId = orderId, openingMessage = openingMessage))

    suspend fun sendSupportMessage(chatId: Int, text: String): SupportChatResponse =
        api.sendSupportMessage(chatId, SupportMessageRequest(text = text))

    suspend fun closeSupportChat(chatId: Int): SupportChatResponse = api.closeSupportChat(chatId)

    fun logout() = sessionStore.clear()

    fun observeOrder(orderId: Int, onEvent: (OrderRealtimeEvent) -> Unit): WebSocket {
        val token = sessionStore.accessToken.orEmpty()
        val request = Request.Builder()
            .url("${BASE_WS_URL}ws/orders/$orderId?access_token=$token")
            .build()
        return okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { gson.fromJson(text, OrderRealtimeEvent::class.java) }
                    .onSuccess(onEvent)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                // keep silent in repository; UI can continue polling/rest refresh
            }
        })
    }

    fun observeSupportChat(chatId: Int, onEvent: (SupportChatRealtimeEvent) -> Unit): WebSocket {
        val token = sessionStore.accessToken.orEmpty()
        val request = Request.Builder()
            .url("${BASE_WS_URL}ws/support/chats/$chatId?access_token=$token")
            .build()
        return okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { gson.fromJson(text, SupportChatRealtimeEvent::class.java) }
                    .onSuccess(onEvent)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                // keep silent, UI can refresh explicitly
            }
        })
    }

    fun observeOrderChat(chatId: Int, onEvent: (OrderChatRealtimeEvent) -> Unit): WebSocket {
        val token = sessionStore.accessToken.orEmpty()
        val request = Request.Builder()
            .url("${BASE_WS_URL}ws/order-chats/$chatId?access_token=$token")
            .build()
        return okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { gson.fromJson(text, OrderChatRealtimeEvent::class.java) }
                    .onSuccess(onEvent)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                // keep silent, UI can refresh explicitly
            }
        })
    }

    private fun persistTokens(response: AuthTokenResponse) {
        sessionStore.accessToken = response.accessToken
        sessionStore.refreshToken = response.refreshToken
    }
}
