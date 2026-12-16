package io.github.huig7.shi.data.local

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.huig7.shi.data.local.entity.CategoryEntity
import io.github.huig7.shi.domain.model.TimeGuess
import io.github.huig7.shi.domain.model.YearWish
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "time_guess", primaryKeys = ["categoryId", "weekDay"],
    foreignKeys = [ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"],
        childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE)])
data class GuessRow(@Embedded val value: TimeGuess)

@Entity(tableName = "year_wish", primaryKeys = ["year"], indices = [Index("categoryId")],
    foreignKeys = [ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"],
        childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE)])
data class WishRow(@Embedded val value: YearWish)

@Dao
interface ReviewDao {
    @Query("SELECT * FROM time_guess ORDER BY revealedAt DESC, categoryId, weekDay")
    fun guesses(): Flow<List<TimeGuess>>

    @Query("SELECT * FROM year_wish ORDER BY year DESC")
    fun wishes(): Flow<List<YearWish>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(row: GuessRow): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun merge(row: WishRow)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(row: WishRow)

    @Query("DELETE FROM time_guess")
    suspend fun clearGuesses()

    @Query("DELETE FROM year_wish WHERE year = :year")
    suspend fun removeWish(year: Int)
}

internal val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val fk = "FOREIGN KEY(categoryId) REFERENCES category(id) ON UPDATE NO ACTION ON DELETE CASCADE"
        db.execSQL("CREATE TABLE time_guess (categoryId INTEGER NOT NULL, weekDay INTEGER NOT NULL, " +
            "guessedMinutes INTEGER NOT NULL, actualMillis INTEGER NOT NULL, revealedAt INTEGER NOT NULL, " +
            "PRIMARY KEY(categoryId, weekDay), $fk)")
        db.execSQL("CREATE TABLE year_wish (year INTEGER NOT NULL, categoryId INTEGER NOT NULL, PRIMARY KEY(year), $fk)")
        db.execSQL("CREATE INDEX index_year_wish_categoryId ON year_wish(categoryId)")
    }
}

internal val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE category ADD COLUMN iconKey TEXT NOT NULL DEFAULT ''")
    }
}
