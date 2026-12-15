package io.github.huig7.shi

import android.app.Application
import io.github.huig7.shi.data.local.AppDatabase
import io.github.huig7.shi.data.repository.TimeLogRepository

class TimeLogApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { io.github.huig7.shi.data.transfer.AutomaticBackup.schedule(this) }
    }

    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val repository: TimeLogRepository by lazy { TimeLogRepository(database, kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)) }
}
