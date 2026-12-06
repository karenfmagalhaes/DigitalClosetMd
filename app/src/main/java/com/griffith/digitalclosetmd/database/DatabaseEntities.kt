package com.griffith.digitalclosetmd.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Junction
import androidx.room.Relation

@Entity(tableName = "clothing_items")
data class ClothingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String,
    val color: String,
    val season: String,
    val photoUri: String?
)

@Entity(tableName = "outfits")
data class OutfitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(
    tableName = "outfit_items",
    primaryKeys = ["outfitId", "clothingItemId"],
    foreignKeys = [
        ForeignKey(entity = OutfitEntity::class, parentColumns = ["id"], childColumns = ["outfitId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ClothingItemEntity::class, parentColumns = ["id"], childColumns = ["clothingItemId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("outfitId"), Index("clothingItemId")]
)
data class OutfitItemCrossRef(
    val outfitId: Int,
    val clothingItemId: Int
)

data class OutfitWithItems(
    @androidx.room.Embedded val outfit: OutfitEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = OutfitItemCrossRef::class,
            parentColumn = "outfitId",
            entityColumn = "clothingItemId"
        )
    )
    val items: List<ClothingItemEntity>
)
