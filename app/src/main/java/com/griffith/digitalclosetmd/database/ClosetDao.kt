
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

    // CLOTHING ITEMS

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

    // OUTFITS
    @Query("SELECT * FROM outfits ORDER BY id DESC")
    @Transaction
    fun observeOutfits(): Flow<List<OutfitWithItems>>

    @Insert
    suspend fun insertOutfit(outfit: OutfitEntity): Long

    @Update
    suspend fun updateOutfit(outfit: OutfitEntity)

    @Query("DELETE FROM outfits WHERE id = :id")
    suspend fun deleteOutfit(id: Int)

    // OUTFIT RELATIONSHIPS

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOutfitItems(
        items: List<OutfitItemCrossRef>
    )

    @Query(
        "DELETE FROM outfit_item_cross_ref WHERE outfitId = :outfitId"
    )
    suspend fun deleteOutfitItems(outfitId: Int)

    /**
     * Creates an outfit and its clothing relationships
     * within a single database transaction.
     */
    @Transaction
    suspend fun insertOutfitWithItems(
        outfit: OutfitEntity,
        itemIds: List<Int>
    ): Long {

        val outfitId = insertOutfit(outfit)

        val uniqueItemIds = itemIds.distinct()

        if (uniqueItemIds.isNotEmpty()) {
            insertOutfitItems(
                uniqueItemIds.map { itemId ->
                    OutfitItemCrossRef(
                        outfitId = outfitId.toInt(),
                        clothingItemId = itemId
                    )
                }
            )
        }

        return outfitId
    }

    /**
     * Replaces the clothing items belonging to an outfit.
     */
    @Transaction
    suspend fun replaceOutfitItems(
        outfitId: Int,
        itemIds: List<Int>
    ) {
        deleteOutfitItems(outfitId)

        val uniqueItemIds = itemIds.distinct()

        if (uniqueItemIds.isNotEmpty()) {
            insertOutfitItems(
                uniqueItemIds.map { itemId ->
                    OutfitItemCrossRef(
                        outfitId = outfitId,
                        clothingItemId = itemId
                    )
                }
            )
        }
    }

    /**
     * Deletes outfits containing fewer than two items.
     */
    @Query("""
        DELETE FROM outfits
        WHERE id NOT IN (
            SELECT outfitId
            FROM outfit_item_cross_ref
            GROUP BY outfitId
            HAVING COUNT(clothingItemId) >= 2
        )
    """)
    suspend fun deleteOutfitsWithFewerThanTwoItems()

    /**
     * Deletes a clothing item and cleans up invalid outfits
     * atomically.
     */
    @Transaction
    suspend fun deleteItemAndCleanUp(itemId: Int) {
        deleteItem(itemId)
        deleteOutfitsWithFewerThanTwoItems()
    }
}
