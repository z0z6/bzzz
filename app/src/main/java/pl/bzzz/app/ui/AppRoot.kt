package pl.bzzz.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pl.bzzz.app.data.LocationHelper
import pl.bzzz.app.ui.components.BeeBackground
import pl.bzzz.app.ui.components.Dock
import pl.bzzz.app.ui.components.DockItem
import pl.bzzz.app.ui.icons.BeeIcons
import pl.bzzz.app.ui.screens.AdviceScreen
import pl.bzzz.app.ui.screens.DiagnosisScreen
import pl.bzzz.app.ui.screens.HomeScreen
import pl.bzzz.app.ui.screens.MapScreen
import pl.bzzz.app.ui.screens.OnboardingScreen
import pl.bzzz.app.ui.screens.ReportSheet
import pl.bzzz.app.ui.screens.SettingsScreen
import pl.bzzz.app.ui.screens.WeatherScreen
import pl.bzzz.app.ui.theme.BeeType
import pl.bzzz.app.ui.theme.LocalPalette
import pl.bzzz.app.ui.theme.Mac

/** Odstęp od dołu, żeby treść nie chowała się pod dokiem. */
val DockSpace = 112.dp

@Composable
fun AppRoot(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    var onboarding by rememberSaveable { mutableStateOf(vm.isFirstRun) }

    // Powiadomienia (Android 13+)
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val requestLocation = rememberLocationRequest()

    BeeBackground {
        if (onboarding) {
            OnboardingScreen(
                vm = vm,
                st = st,
                onUseGps = { requestLocation { vm.apiaryFromGps() } },
                onDone = {
                    vm.finishOnboarding()
                    onboarding = false
                }
            )
        } else {
            MainContent(vm, st, requestLocation)
        }
    }
}

@Composable
private fun MainContent(vm: AppViewModel, st: UiState, requestLocation: (() -> Unit) -> Unit) {
    run {
        BackHandler(enabled = st.tab != Tab.HOME || st.openDisease != null || st.pickMode != PickMode.NONE) {
            when {
                st.pickMode != PickMode.NONE -> vm.cancelPick()
                st.openDisease != null -> vm.closeDisease()
                st.diag.openHelp != null -> vm.openHelp(null)
                else -> vm.selectTab(Tab.HOME)
            }
        }

        Box(Modifier.fillMaxSize()) {
            Crossfade(targetState = st.tab, label = "tab") { tab ->
                when (tab) {
                    Tab.HOME -> HomeScreen(vm, st, onLocate = { requestLocation { vm.apiaryFromGps() } })
                    Tab.MAP -> MapScreen(vm, st)
                    Tab.DIAGNOSE -> DiagnosisScreen(vm, st)
                    Tab.WEATHER -> WeatherScreen(vm, st)
                    Tab.ADVICE -> AdviceScreen(vm, st)
                    Tab.SETTINGS -> SettingsScreen(vm, st, onLocate = { requestLocation { vm.apiaryFromGps() } })
                }
            }

            if (st.pickMode == PickMode.NONE) {
                val dockTabs = listOf(Tab.HOME, Tab.MAP, Tab.DIAGNOSE, Tab.WEATHER, Tab.ADVICE)
                val items = listOf(
                    DockItem("Pasieka", BeeIcons.Hive),
                    DockItem("Mapa", BeeIcons.Map),
                    DockItem("Diagnoza", BeeIcons.Stethoscope),
                    DockItem("Pogoda", BeeIcons.CloudSun),
                    DockItem("Porady", BeeIcons.Book)
                )
                Dock(
                    items = items,
                    selected = dockTabs.indexOf(st.tab),
                    onSelect = { vm.selectTab(dockTabs[it]) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .fillMaxWidth()
                )
            }

            if (st.showReportSheet) {
                ReportSheet(vm, st, onUseGps = { requestLocation { vm.draftUseGps() } })
            }

            Toast(st.toast, onDone = vm::clearToast)
        }
    }
}

/** Prosi o przybliżoną lokalizację i wywołuje akcję po zgodzie. */
@Composable
fun rememberLocationRequest(): (() -> Unit) -> Unit {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.invoke()
        pending = null
    }
    return { action ->
        if (LocationHelper.hasPermission(ctx)) action()
        else {
            pending = action
            launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
}

@Composable
private fun Toast(message: String?, onDone: () -> Unit) {
    val p = LocalPalette.current
    LaunchedEffect(message) {
        if (message != null) {
            delay(3200)
            onDone()
        }
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it }
        ) {
            Row(
                Modifier
                    .padding(horizontal = 24.dp)
                    .shadow(16.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.cardStrong)
                    .border(0.6.dp, p.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(BeeIcons.Bee, null, Modifier.size(18.dp), tint = Mac.HoneyDeep)
                Spacer(Modifier.width(10.dp))
                Text(message ?: "", style = BeeType.Callout, color = p.text)
            }
        }
    }
}
