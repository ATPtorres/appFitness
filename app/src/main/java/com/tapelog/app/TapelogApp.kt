package com.tapelog.app

import android.app.Application
import com.tapelog.app.data.BackupManager
import com.tapelog.app.data.PhotoManager
import com.tapelog.app.data.ProfileStore
import com.tapelog.app.data.RecordRepository
import com.tapelog.app.data.ReminderScheduler
import com.tapelog.app.data.StrengthRecordRepository
import com.tapelog.app.data.RestTimerNotifications
import com.tapelog.app.data.WorkoutRepository
import com.tapelog.app.data.WorkoutRoutineRepository
import com.tapelog.app.data.local.TapelogDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Contenedor de dependencias mínimo, sin inyección externa (app personal offline). */
class AppContainer(context: Application) {
    private val db = TapelogDatabase.get(context)
    val photoManager = PhotoManager(context)
    val profileStore = ProfileStore(context)
    val repository = RecordRepository(db.recordDao(), photoManager)
    val strengthRepository = StrengthRecordRepository(db.strengthRecordDao())
    val workoutRepository = WorkoutRepository(db.workoutDao(), db, context)
    val workoutRoutineRepository = WorkoutRoutineRepository(db.workoutRoutineDao(), db.workoutDao(), db)
    val backupManager = BackupManager(db.recordDao(), photoManager, workoutRepository, workoutRoutineRepository, db.strengthRecordDao(), context)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Siembra el catálogo de fábrica solo si la tabla de ejercicios está vacía.
        // runCatching evita un bucle de crash: si la siembra falla, la app sigue sin
        // catálogo (la transacción revierte) en vez de no arrancar nunca.
        appScope.launch { runCatching { workoutRepository.ensureDefaultCatalog() } }
    }
}

class TapelogApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        RestTimerNotifications.createChannel(this)
        RestTimerNotifications.reschedule(this)
        ReminderScheduler.scheduleAll(this)
    }
}

