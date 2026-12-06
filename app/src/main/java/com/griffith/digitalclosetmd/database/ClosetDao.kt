package com.griffith.digitalclosetmd.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClosetDao {
    @Query("SELECT * FROM clothing_items ORDER BY id DESC")
    fun observeItems(): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE id = :id LIMIT 1")
    suspend fun getItem(id: Int): ClothingItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ClothingItemEntity): Long

    @Update
    suspend fun updateItem(item: ClothingItemEntity)

    @Query("DELETE FROM clothing_items WHERE id = :id")
    suspend fun deleteItem(id: Int)

    @Query("SELECT * FROM outfits ORDER BY id DESC")
    @Transaction
    fun observeOutfits(): Flow<List<OutfitWithItems>>

    @Insert
    suspend fun insertOutfit(outfit: OutfitEntity): Long

    @Update
    suspend fun updateOutfit(outfit: OutfitEntity)

    @Insert
    suspend fun insertOutfitItems(items: List<OutfitItemCrossRef>)

    @Transaction
    suspend fun insertOutfitWithItems(outfit: OutfitEntity, itemIds: List<Int>): Long {
        val outfitId = insertOutfit(outfit).toInt()
        if (itemIds.isNotEmpty()) {
            insertOutfitItems(itemIds.distinct().map { OutfitItemCrossRef(outfitId, it) })
        }
        return outfitId.toLong()
    }

    @Query("""
        DELETE FROM outfits
        WHERE id NOT IN (
            SELECT outfitId FROM outfit_items
            GROUP BY outfitId
            HAVING COUNT(clothingItemId) >= 2
        )
    """)
    suspend fun deleteOutfitsWithFewerThanTwoItems()

    @Query("DELETE FROM outfits WHERE id = :id")
    suspend fun deleteOutfit(id: Int)
}
