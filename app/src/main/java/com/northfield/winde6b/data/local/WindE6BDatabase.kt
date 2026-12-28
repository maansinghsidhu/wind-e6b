package com.northfield.winde6b.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AircraftProfileEntity::class,
        NavlogLegEntity::class,
        DecodedMetarEntity::class,
        AiBriefingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class WindE6BDatabase : RoomDatabase() {
    abstract fun aircraftProfileDao(): AircraftProfileDao
    abstract fun navlogLegDao(): NavlogLegDao
    abstract fun decodedMetarDao(): DecodedMetarDao
    abstract fun aiBriefingDao(): AiBriefingDao

    companion object {
        @Volatile
        private var instance: WindE6BDatabase? = null

        fun getInstance(context: Context): WindE6BDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WindE6BDatabase::class.java,
                    "winde6b.db",
                ).build().also { instance = it }
            }
        }
    }
}
