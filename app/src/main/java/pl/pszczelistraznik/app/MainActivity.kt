package pl.pszczelistraznik.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import pl.pszczelistraznik.app.ui.AppRoot
import pl.pszczelistraznik.app.ui.AppViewModel
import pl.pszczelistraznik.app.ui.Tab
import pl.pszczelistraznik.app.ui.theme.BeeTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            BeeTheme {
                AppRoot(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_TAB)) {
            "weather" -> vm.selectTab(Tab.WEATHER)
            "map" -> vm.selectTab(Tab.MAP)
        }
    }

    companion object {
        const val EXTRA_TAB = "tab"
    }
}
