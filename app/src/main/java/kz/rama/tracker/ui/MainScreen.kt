package kz.rama.tracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import kz.rama.tracker.R
import kz.rama.tracker.data.Assets
import kz.rama.tracker.data.FavoritePair
import kz.rama.tracker.data.crossRate
import kz.rama.tracker.data.dayChange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val quotes = listOf("KZT" to "Теңгемен", "RUB" to "Рубльмен", "USD" to "Доллармен")
private val thresholds = listOf(0.1, 0.5, 1.0, 3.0, 5.0, 10.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    dark: Boolean,
    onToggleTheme: () -> Unit,
    viewModel: MainViewModel = viewModel(),
) {
    val clock = rememberSceneClock()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Бағам трекері", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            painterResource(if (dark) R.drawable.ic_sun else R.drawable.ic_moon),
                            if (dark) "Жарық темаға ауысу" else "Қараңғы темаға ауысу",
                        )
                    }
                    IconButton(onClick = viewModel::refresh, enabled = !state.loading) {
                        Icon(painterResource(R.drawable.ic_refresh), "Бағамдарды жаңарту")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SecondaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                listOf("Таңдаулылар", "Барлық бағамдар").forEachIndexed { index, title ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
                }
            }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
            }
            if (tab == 0) {
                Favorites(
                    favorites = favorites,
                    state = state,
                    clock = clock,
                    onAdd = { adding = true },
                    onCheck = {
                        viewModel.checkNow()
                        scope.launch { snackbar.showSnackbar("Фондық тексеру іске қосылды") }
                    },
                    onRemove = viewModel::remove,
                    onThreshold = viewModel::setThreshold,
                )
            } else {
                AllRates(state, clock)
            }
        }
    }

    if (adding) {
        AddPairDialog(
            onDismiss = { adding = false },
            onAdd = { base, quote ->
                viewModel.add(base, quote)
                adding = false
            },
        )
    }
}

@Composable
private fun Favorites(
    favorites: List<FavoritePair>,
    state: UiState,
    clock: State<Float>,
    onAdd: () -> Unit,
    onCheck: () -> Unit,
    onRemove: (FavoritePair) -> Unit,
    onThreshold: (FavoritePair, Double) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onAdd) { Text("Жұп қосу") }
                OutlinedButton(onClick = onCheck, enabled = favorites.isNotEmpty()) {
                    Text("Қазір тексеру")
                }
            }
        }
        if (favorites.isEmpty()) {
            item { Text("Әзірге таңдаулы жұп жоқ. «Жұп қосу» батырмасын басыңыз.") }
        }
        items(favorites, key = { "${it.base}/${it.quote}" }) { pair ->
            PairCard(
                pair, dayChange(state.prices, state.previous, pair.base, pair.quote), clock,
                onRemove = { onRemove(pair) }, onThreshold = { onThreshold(pair, it) },
            )
        }
    }
}

@Composable
private fun PairCard(
    pair: FavoritePair,
    change: Double?,
    clock: State<Float>,
    onRemove: () -> Unit,
    onThreshold: (Double) -> Unit,
) {
    RateCard(pair.base, pair.quote, pair.lastRate.takeIf { it > 0 }, change, clock) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
            if (pair.lastRate > 0) {
                Text(
                    "Жаңартылды: " + SimpleDateFormat("dd.MM HH:mm", Locale.US)
                        .format(Date(pair.updatedAt)),
                    Modifier.padding(start = 12.dp, top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box {
                    var open by remember { mutableStateOf(false) }
                    TextButton(onClick = { open = true }) {
                        Text("Хабарлама шегі: ${pair.thresholdPercent}%")
                    }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        thresholds.forEach { value ->
                            DropdownMenuItem(
                                text = { Text("$value%") },
                                onClick = {
                                    onThreshold(value)
                                    open = false
                                },
                            )
                        }
                    }
                }
                TextButton(onClick = onRemove) { Text("Өшіру") }
            }
        }
    }
}

@Composable
private fun AllRates(state: UiState, clock: State<Float>) {
    var quote by rememberSaveable { mutableStateOf("KZT") }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quotes.forEach { (code, title) ->
                    FilterChip(quote == code, onClick = { quote = code }, label = { Text(title) })
                }
            }
        }
        items(Assets.all.filter { it.code != quote }, key = { it.code }) { asset ->
            RateCard(
                asset.code, quote,
                rate = crossRate(state.prices, asset.code, quote),
                change = dayChange(state.prices, state.previous, asset.code, quote),
                clock = clock,
            )
        }
    }
}

@Composable
private fun AddPairDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var base by rememberSaveable { mutableStateOf("USD") }
    var quote by rememberSaveable { mutableStateOf("KZT") }
    val codes = Assets.all.map { it.code }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Жаңа жұп") },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Picker(base, codes) { base = it }
                Text("/")
                Picker(quote, codes) { quote = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(base, quote) }, enabled = base != quote) { Text("Қосу") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Бас тарту") } },
    )
}

@Composable
private fun Picker(selected: String, options: List<String>, onSelect: (String) -> Unit) {
    Box {
        var open by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { open = true }) { Text("$selected ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        open = false
                    },
                )
            }
        }
    }
}
