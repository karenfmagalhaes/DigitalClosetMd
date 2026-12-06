package com.griffith.digitalclosetmd

import android.content.Context
import android.content.Intent
import com.griffith.digitalclosetmd.database.AppDatabase
import com.griffith.digitalclosetmd.database.ClothingItemEntity
import com.griffith.digitalclosetmd.database.OutfitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val EXTRA_ITEM_ID = "item_id"
val SEASONS = listOf("Spring/Summer", "Autumn/Winter", "All year")

enum class Category(val label: String) {
    TOP("Top"), BOTTOM("Bottom"), SHOES("Shoes"), ACCESSORY("Accessory")
}

data class ClothingItem(
    val id: Int,
    val name: String,
    val category: Category,
    val color: String,
    val season: String,
    val photoUri: String?
)

data class Outfit(val id: Int, val name: String, val itemIds: List<Int>)

object ClosetRepository {
    @Volatile private var database: AppDatabase? = null
    private fun dao() = checkNotNull(database) { "ClosetRepository has not been initialized" }.closetDao()

    fun initialize(db: AppDatabase) { database = db }

    val items: Flow<List<ClothingItem>>
        get() = dao().observeItems().map { rows -> rows.map { it.toModel() } }

    val outfits: Flow<List<Outfit>>
        get() = dao().observeOutfits().map { rows ->
            rows.map { relation ->
                Outfit(relation.outfit.id, relation.outfit.name, relation.items.map { it.id })
            }
        }

    suspend fun addItem(name: String, category: Category, color: String, season: String, photoUri: String?) {
        dao().insertItem(ClothingItemEntity(
            name = name,
            category = category.name,
            color = color,
            season = season,
            photoUri = photoUri
        ))
    }

    suspend fun addOutfit(name: String, itemIds: List<Int>) {
        val uniqueIds = itemIds.distinct()

        require(uniqueIds.size >= 2) {
            "An outfit must contain at least two different items."
        }

        val existingItems = uniqueIds.mapNotNull {
            dao().getItem(it)
        }

        require(existingItems.size == uniqueIds.size) {
            "One or more clothing items no longer exist."
        }

        dao().insertOutfitWithItems(
            OutfitEntity(name = name),
            uniqueIds
        )
    }

    suspend fun getItem(id: Int): ClothingItem? = dao().getItem(id)?.toModel()

    suspend fun updateItem(item: ClothingItem) {
        dao().updateItem(
            ClothingItemEntity(
                id = item.id,
                name = item.name,
                category = item.category.name,
                color = item.color,
                season = item.season,
                photoUri = item.photoUri
            )
        )
    }

    suspend fun renameOutfit(id: Int, name: String) {
        dao().updateOutfit(OutfitEntity(id = id, name = name))
    }

    suspend fun deleteOutfit(id: Int) {
        dao().deleteOutfit(id)
    }

    suspend fun deleteItem(itemId: Int) {
        dao().deleteItemAndCleanUp(itemId)
    }

    private fun ClothingItemEntity.toModel() = ClothingItem(
        id = id,
        name = name,
        category = runCatching { Category.valueOf(category) }.getOrDefault(Category.TOP),
        color = color,
        season = season,
        photoUri = photoUri
    )
}

fun outfitSummary(outfit: Outfit, items: List<ClothingItem>): String {
    val byId = items.associateBy { it.id }
    val lines = outfit.itemIds.mapNotNull { byId[it] }
        .joinToString("\n") { "- ${it.name} (${it.category.label}, ${it.color})" }
    return "My outfit \"${outfit.name}\":\n$lines\nBuilt with Digital Closet App"
}

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Share"))
}
