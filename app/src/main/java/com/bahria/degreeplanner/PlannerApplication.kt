package com.bahria.degreeplanner

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatDelegate
import com.bahria.degreeplanner.data.PlannerDatabase
import java.util.concurrent.Executors

class PlannerApplication : Application() {
    lateinit var database: PlannerDatabase
        private set
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("degreeflow_user", MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(prefs.getInt("ui_theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM))
        database = PlannerDatabase(this)
    }
    /** Serial SQLite work off the UI thread; completion on UI thread. */
    fun <T> runDb(job: () -> T, done: (T) -> Unit, failed: (Throwable) -> Unit = {}) {
        worker.execute {
            try { val result = job(); mainHandler.post { done(result) } }
            catch (error: Throwable) { mainHandler.post { failed(error) } }
        }
    }
}
