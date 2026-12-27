package kz.rama.tracker.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_pairs", primaryKeys = ["base", "quote"])
data class FavoritePair(
    val base: String,
    val quote: String,
    val thresholdPercent: Double,
    val lastRate: Double = 0.0,
    val updatedAt: Long = 0,
    val referenceRate: Double = 0.0,
    val referenceAt: Long = 0,
)

@Dao
interface PairDao {
    @Query("SELECT * FROM favorite_pairs ORDER BY base, quote")
    fun observeAll(): Flow<List<FavoritePair>>

    @Query("SELECT * FROM favorite_pairs")
    suspend fun getAll(): List<FavoritePair>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(pair: FavoritePair)

    @Query("DELETE FROM favorite_pairs WHERE base = :base AND quote = :quote")
    suspend fun delete(base: String, quote: String)

    @Query("UPDATE favorite_pairs SET lastRate = :rate, updatedAt = :at WHERE base = :base AND quote = :quote")
    suspend fun updateRate(base: String, quote: String, rate: Double, at: Long)

    @Query("UPDATE favorite_pairs SET referenceRate = :rate, referenceAt = :at WHERE base = :base AND quote = :quote")
    suspend fun updateReference(base: String, quote: String, rate: Double, at: Long)

    @Query("UPDATE favorite_pairs SET thresholdPercent = :threshold WHERE base = :base AND quote = :quote")
    suspend fun updateThreshold(base: String, quote: String, threshold: Double)
}

@Database(entities = [FavoritePair::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pairDao(): PairDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "rates.db"
            ).build().also { instance = it }
        }
    }
}
