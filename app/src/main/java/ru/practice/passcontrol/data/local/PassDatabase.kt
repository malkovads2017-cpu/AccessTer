package ru.practice.passcontrol.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import ru.practice.passcontrol.data.model.PassEntity
import ru.practice.passcontrol.data.model.CheckLogEntity

@Database(entities = [PassEntity::class, CheckLogEntity::class], version = 1, exportSchema = true)
abstract class PassDatabase : RoomDatabase() {
    abstract fun passDao(): PassDao

    companion object {
        @Volatile private var INSTANCE: PassDatabase? = null
        fun get(context: Context): PassDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PassDatabase::class.java,
                    "pass_control.db"
                ).build().also { INSTANCE = it }
            }
    }
}
