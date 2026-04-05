package com.example.whatdelivery_client.ui.client

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.vector.ImageVector

internal enum class ClientTab(
    val index: Int,
    val label: String,
    val icon: ImageVector,
) {
    ORDER(0, "Заказать", Icons.Rounded.ShoppingBag),
    TRACKING(1, "Статус", Icons.Rounded.DeliveryDining),
    CURRENT_ORDER(2, "Заказ", Icons.AutoMirrored.Rounded.ReceiptLong),
    PROFILE(3, "Профиль", Icons.Rounded.Person),
}
