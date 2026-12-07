package com.griffith.digitalclosetmd

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class ItemDetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val itemId = intent.getIntExtra(EXTRA_ITEM_ID, -1)
        setContent { DigitalClosetTheme { ItemDetailRoute(itemId, onClose = { finish() }) } }
    }
}

@Composable
private fun ItemDetailRoute(itemId: Int, onClose: () -> Unit) {
    var item by remember { mutableStateOf<ClothingItem?>(null) }
    LaunchedEffect(itemId) { item = ClosetRepository.getItem(itemId) }
    val current = item
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        ItemDetailScreen(item = current, onClose = onClose, onItemUpdated = { updatedItem ->
            item = updatedItem } )
        }
    }

@Composable
fun ItemDetailScreen(item: ClothingItem, onClose: () -> Unit, onItemUpdated: (ClothingItem) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isEditing by remember(item.id) { mutableStateOf(false) }
    var name by remember(item.id) { mutableStateOf(item.name) }
    var color by remember(item.id) { mutableStateOf(item.color) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var season by remember(item.id) { mutableStateOf(item.season) }
    Scaffold(topBar = {
        BackTopBar(
            if (isEditing) "Edit item" else item.name,
            onClose
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ItemPhoto(item, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)))
            Text("Category: ${item.category.label}")
            Text("Colour: ${item.color}")
            Text("Season: ${item.season}")
            Button(
                onClick = {
                    context.startActivity(
                        Intent(context, OutfitBuilderActivity::class.java).putExtra(EXTRA_ITEM_ID, item.id)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Use in an outfit") }
            OutlinedButton(
                onClick = { shareText(context, "Look at my ${item.color} ${item.name}! (Digital Closet)") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Share item") }
            TextButton(
                onClick = {
                    scope.launch {
                        ClosetRepository.deleteItem(item.id)
                        Toast.makeText(context, "Item deleted", Toast.LENGTH_SHORT).show()
                        onClose()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Delete item", color = MaterialTheme.colorScheme.error) }
        }
    }
}
