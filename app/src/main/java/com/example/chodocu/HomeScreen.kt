@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(vm: AppViewModel, onOpen: (String) -> Unit, onSell: () -> Unit) {
    LaunchedEffect(Unit) { vm.loadCategories(); vm.search() }
    var showFilter by remember { mutableStateOf(false) }
    val grid = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val last = grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= grid.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd) { if (nearEnd) vm.loadMore() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = vm.query, onValueChange = { vm.query = it },
                    placeholder = { Text("Tìm món đồ bạn cần...") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search() }),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                val n = vm.filters.activeCount
                OutlinedButton({ showFilter = true }) { Text(if (n > 0) "Lọc ($n)" else "Lọc") }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(vm.category == null, { vm.search(null) }, label = { Text("Tất cả") }) }
                items(vm.categories) { c -> FilterChip(vm.category == c, { vm.search(c) }, label = { Text(c) }) }
            }
            if (vm.busy && vm.products.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            if (!vm.busy && vm.products.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Không có sản phẩm nào") }
            } else {
                Text(
                    "${vm.total} sản phẩm", style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 14.dp, top = 8.dp)
                )
                LazyVerticalGrid(
                    state = grid, columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(vm.products, key = { it.id }) { p -> ProductCard(p) { onOpen(p.id) } }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onSell,
            icon = { Icon(Icons.Default.Add, null) }, text = { Text("Đăng bán") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
    if (showFilter) FilterDialog(vm) { showFilter = false }
}

@Composable
private fun FilterDialog(vm: AppViewModel, onClose: () -> Unit) {
    var f by remember { mutableStateOf(vm.filters) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Bộ lọc") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sắp xếp", fontWeight = FontWeight.Bold)
                ChipRow(listOf(null to "Mới nhất", "lo" to "Giá thấp → cao", "hi" to "Giá cao → thấp"), f.sort) { f = f.copy(sort = it) }
                Text("Tình trạng", fontWeight = FontWeight.Bold)
                ChipRow(listOf<Pair<String?, String>>(null to "Tất cả") + vm.conditions.map { it to it }, f.condition) { f = f.copy(condition = it) }
                Text("Khu vực", fontWeight = FontWeight.Bold)
                ChipRow(listOf<Pair<String?, String>>(null to "Toàn quốc") + LOCS.map { it to it }, f.location) { f = f.copy(location = it) }
                Text("Khoảng giá (đ)", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(f.min, { f = f.copy(min = it.filter(Char::isDigit)) }, label = { Text("Từ") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(f.max, { f = f.copy(max = it.filter(Char::isDigit)) }, label = { Text("Đến") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = { TextButton({ vm.search(vm.category, f); onClose() }) { Text("Áp dụng") } },
        dismissButton = { TextButton({ f = Filters() }) { Text("Đặt lại") } }
    )
}
