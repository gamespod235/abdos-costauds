package com.local.abs30

import android.app.Application
import com.local.abs30.data.AppDatabase
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AbsApp : Application() {
    lateinit var repo: Repository
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ExerciseCatalog.load(this)
        repo = Repository(this, AppDatabase.create(this).dao())
        appScope.launch { repo.seedIfEmpty() }
        ReminderReceiver.schedule(this, repo.reminder())
    }
}
