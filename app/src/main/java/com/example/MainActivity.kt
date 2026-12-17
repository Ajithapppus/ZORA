package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.PendingSessionStore
import com.example.ui.SomnaApp
import com.example.ui.components.UiClickSoundPlayer
import com.example.ui.theme.SomnaTheme
import com.example.ui.theme.SomnaThemeOption
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Immutable
private data class MainThemeConfig(
    val themeOption: String = SomnaThemeOption.CORAL_AMOLED.name,
    val customAccentArgb: Long? = null,
    val nightModeEnabled: Boolean = false,
    val clickSoundsEnabled: Boolean = true
)

class MainActivity : ComponentActivity() {
    private val requestedNavDestination = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        UiClickSoundPlayer.warmUp(applicationContext)
        requestedNavDestination.value = SomnaNotificationManager.sanitizeDestination(
            intent?.getStringExtra(SomnaNotificationManager.EXTRA_NAV_DESTINATION)
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val pendingStore = remember(applicationContext) {
                PendingSessionStore(applicationContext)
            }
            val themeConfigFlow = remember(pendingStore) {
                pendingStore.stateFlow
                    .map { state ->
                        MainThemeConfig(
                            themeOption = state.themeOption,
                            customAccentArgb = state.customAccentArgb,
                            nightModeEnabled = state.nightModeEnabled,
                            clickSoundsEnabled = state.clickSoundsEnabled
                        )
                    }
                    .distinctUntilChanged()
            }
            val themeConfig by themeConfigFlow.collectAsStateWithLifecycle(
                initialValue = MainThemeConfig()
            )
            LaunchedEffect(themeConfig.clickSoundsEnabled) {
                UiClickSoundPlayer.setEnabled(themeConfig.clickSoundsEnabled)
            }
            SomnaTheme(
                themeOption = SomnaThemeOption.fromRaw(themeConfig.themeOption),
                customAccentArgb = themeConfig.customAccentArgb,
                nightMode = themeConfig.nightModeEnabled
            ) {
                SomnaApp(
                    requestedDestination = requestedNavDestination.value,
                    onConsumeRequestedDestination = { requestedNavDestination.value = null },
                    clickSoundsEnabled = themeConfig.clickSoundsEnabled
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedNavDestination.value = SomnaNotificationManager.sanitizeDestination(
            intent.getStringExtra(SomnaNotificationManager.EXTRA_NAV_DESTINATION)
        )
    }
}
