package com.openmonetis.android

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.openmonetis.feature.companion.CompanionAccessHelper

class MainActivity : FragmentActivity() {

    private var pendingPairingDeepLink by mutableStateOf<String?>(null)
    private var pendingSharedUris by mutableStateOf<List<Uri>>(emptyList())
    private var pendingOpenTab by mutableStateOf<String?>(null)
    private var pendingOpenNewTransaction by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.animate()
                    .alpha(0f)
                    .setDuration(140L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction { splashScreenView.remove() }
                    .start()
            }
        }
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            OpenMonetisApp(
                pendingPairingDeepLink = pendingPairingDeepLink,
                onDeepLinkConsumed = { pendingPairingDeepLink = null },
                pendingSharedUris = pendingSharedUris,
                onSharedUrisConsumed = { pendingSharedUris = emptyList() },
                pendingOpenTab = pendingOpenTab,
                onOpenTabConsumed = { pendingOpenTab = null },
                pendingOpenNewTransaction = pendingOpenNewTransaction,
                onOpenNewTransactionConsumed = { pendingOpenNewTransaction = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val tabExtra = intent.getStringExtra(EXTRA_OPEN_TAB)
            ?: intent.getStringExtra(CompanionAccessHelper.EXTRA_OPEN_TAB)
        if (!tabExtra.isNullOrBlank()) {
            pendingOpenTab = tabExtra
        }

        if (intent.getBooleanExtra(EXTRA_OPEN_NEW_TRANSACTION, false)) {
            pendingOpenNewTransaction = true
        }

        // Pairing QR deep link
        val data = intent.data
        if (data != null && data.scheme.equals("openmonetis", ignoreCase = true) && data.host == "mobile") {
            pendingPairingDeepLink = data.toString()
            return
        }

        // Share Intent (receipt image or PDF shared from banking app)
        if (intent.action == Intent.ACTION_SEND) {
            val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (streamUri != null) {
                pendingSharedUris = listOf(streamUri)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "openmonetis_open_tab"
        const val EXTRA_OPEN_NEW_TRANSACTION = "openmonetis_open_new_transaction"
    }
}
