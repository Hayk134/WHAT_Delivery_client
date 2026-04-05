package com.example.whatdelivery_client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.whatdelivery_client.ui.client.DeliveryClientApp
import com.example.whatdelivery_client.ui.theme.WHATDeliveryclientTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WHATDeliveryclientTheme {
                DeliveryClientApp()
            }
        }
    }
}
