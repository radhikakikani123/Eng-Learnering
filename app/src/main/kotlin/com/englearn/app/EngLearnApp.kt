package com.englearn.app

import android.app.Application
import androidx.room.Room
import com.englearn.app.data.ProgressDatabase
import com.englearn.app.data.ProgressRepository

class EngLearnApp : Application() {
    /** One for the whole app, so writes outlive the screen that asked for them. */
    val progress by lazy {
        ProgressRepository(Room.databaseBuilder(this, ProgressDatabase::class.java, "progress.db").build())
    }
}
