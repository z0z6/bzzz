package pl.pszczelistraznik.app

import android.app.Application
import android.content.Context
import org.osmdroid.config.Configuration
import pl.pszczelistraznik.app.work.GuardianWorker
import java.io.File

class BeeApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // osmdroid: identyfikacja wg zasad korzystania z kafelków OpenStreetMap
        val osm = Configuration.getInstance()
        osm.load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        osm.userAgentValue = "$packageName/${BuildConfig.VERSION_NAME}"
        val base = File(cacheDir, "osmdroid")
        osm.osmdroidBasePath = base
        osm.osmdroidTileCache = File(base, "tiles")

        GuardianWorker.createChannels(this)
        GuardianWorker.schedule(this)
    }
}
