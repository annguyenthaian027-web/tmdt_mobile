@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder

private object Images {
    private var loader: ImageLoader? = null
    fun get(ctx: android.content.Context): ImageLoader = loader ?: ImageLoader.Builder(ctx.applicationContext)
        .components { add(SvgDecoder.Factory()) } // ảnh mẫu của server là SVG
        .build().also { loader = it }
}

/** model: URL (String), Uri (ảnh vừa chọn từ máy) hoặc null -> hiện khung trống */
@Composable
fun Img(model: Any?, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    if (model == null) {
        Box(modifier.background(Color(0xFFE2E8F0)), contentAlignment = Alignment.Center) { Text("📦") }
    } else {
        AsyncImage(
            model = model, contentDescription = null, imageLoader = Images.get(ctx),
            contentScale = ContentScale.Crop, modifier = modifier
        )
    }
}

@Composable
fun ProductCard(p: Product, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Img(p.firstImage, Modifier.fillMaxWidth().height(130.dp))
        Column(Modifier.padding(10.dp)) {
            Text(p.title.orEmpty(), maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(money(p.price), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(p.condition, p.location).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Hàng chip chọn 1 giá trị, cuộn ngang. Giá trị null = "không chọn" */
@Composable
fun ChipRow(options: List<Pair<String?, String>>, selected: String?, onSelect: (String?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(selected == value, { onSelect(value) }, label = { Text(label) })
        }
    }
}

/** Ô chọn từ danh sách thả xuống */
@Composable
fun Dropdown(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth()) {
            Text(if (value.isBlank()) label else "$label: $value", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); open = false }) }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirmLabel: String = "Đồng ý", onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton({ onConfirm(); onDismiss() }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } }
    )
}

/** Hàng 5 ngôi sao. onChange = null thì chỉ hiển thị */
@Composable
fun StarRow(rating: Int, size: Int = 24, onChange: ((Int) -> Unit)? = null) {
    Row {
        (1..5).forEach { i ->
            Icon(
                Icons.Default.Star, contentDescription = "$i sao",
                tint = if (i <= rating) Color(0xFFFFB300) else Color(0xFFCBD5E1),
                modifier = Modifier.size(size.dp).then(if (onChange != null) Modifier.clickable { onChange(i) } else Modifier)
            )
        }
    }
}
