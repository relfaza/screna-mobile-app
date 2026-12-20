package com.example.healio.ui.education

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healio.ui.result.Chip
import com.example.healio.ui.theme.WarnBg
import com.example.healio.ui.theme.WarnText

@Composable
fun EducationListScreen(
    vm: EducationViewModel,
    onOpenDetail: (String) -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Edukasi pencernaan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "Panduan non-farmakologis tervalidasi dokter untuk 5 gangguan pencernaan. Dapat dibaca tanpa internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "search") {
            OutlinedTextField(
                value = state.query,
                onValueChange = { vm.onEvent(EducationEvent.QueryChanged(it)) },
                label = { Text("Cari kondisi atau gejala") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = state.selectedCode == null,
                        onClick = { vm.onEvent(EducationEvent.FilterSelected(null)) },
                        label = { Text("Semua") },
                    )
                }
                items(state.allItems, key = { it.diseaseCode }) { item ->
                    FilterChip(
                        selected = state.selectedCode == item.diseaseCode,
                        onClick = {
                            val next = if (state.selectedCode == item.diseaseCode) null else item.diseaseCode
                            vm.onEvent(EducationEvent.FilterSelected(next))
                        },
                        label = { Text(item.title.substringBefore(" (")) },
                    )
                }
            }
        }

        if (state.filteredItems.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Tidak ada materi yang cocok dengan pencarian Anda.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            items(state.filteredItems, key = { it.diseaseCode }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(item.diseaseCode) },
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Chip(item.triageRange.ifBlank { item.diseaseCode })
                        }
                        Text(
                            item.shortDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EducationDetailScreen(
    vm: EducationViewModel,
    diseaseCode: String,
    onBack: () -> Unit,
    onStartScreening: () -> Unit,
) {
    val detailFlow = remember(diseaseCode) { vm.observeDetail(diseaseCode) }
    val item by detailFlow.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable(diseaseCode) { mutableIntStateOf(0) }

    if (item == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val data = item!!
    val tabs = listOf("Lakukan", "Hindari", "Ke Dokter / IGD")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                data.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }
        Chip("Rentang triase: ${data.triageRange.ifBlank { "-" }} · KB v${data.kbVersion}")
        Text(data.shortDescription, style = MaterialTheme.typography.bodyLarge)

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(label) },
                )
            }
        }

        val bullets = when (selectedTab) {
            0 -> data.doList
            1 -> data.avoidList
            else -> data.seeDoctorList
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bullets.isEmpty()) {
                    Text(
                        "Tidak ada perawatan mandiri yang disarankan untuk kondisi ini. Ikuti arahan tenaga medis.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    bullets.forEach { point ->
                        Text("•  $point", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Surface(color = WarnBg, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Edukasi ini bersifat non-farmakologis dan tidak menggantikan pemeriksaan dokter. Healio tidak merekomendasikan obat atau dosis.",
                color = WarnText,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
            )
        }

        Button(
            onClick = onStartScreening,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Punya gejala serupa? Mulai Skrining")
        }
    }
}
