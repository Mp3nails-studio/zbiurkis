package pl.zbiorki.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.zbiorki.app.data.Wpis
import pl.zbiorki.app.data.Zbiorka
import pl.zbiorki.app.util.formatKwota
import pl.zbiorki.app.util.kwotaDoPola
import pl.zbiorki.app.util.osobyOpis
import pl.zbiorki.app.util.printZbiorka
import pl.zbiorki.app.util.statusText

/** Kwoty reszty (w groszach), które można szybko odjąć nad paskiem. */
private val KwotyReszty = listOf(100L, 200L, 500L, 1000L, 2000L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    z: Zbiorka,
    onBack: () -> Unit,
    onEditList: (nazwa: String, cel: Long, skladka: Long, osoby: Int) -> Unit,
    onDeleteList: () -> Unit,
    onAddEntry: (osoba: String, kwota: Long) -> Unit,
    onEditEntry: (wpisId: String, osoba: String, kwota: Long) -> Unit,
    onDeleteEntry: (wpisId: String) -> Unit,
    onWydaj: (kwota: Long) -> Unit,
    onCofnij: () -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Wpis?>(null) }
    var deletingEntry by remember { mutableStateOf<Wpis?>(null) }
    var showEditList by remember { mutableStateOf(false) }
    var showDeleteList by remember { mutableStateOf(false) }

    // po dodaniu osoby przewiń na dół listy
    var prevCount by remember { mutableIntStateOf(z.wpisy.size) }
    LaunchedEffect(z.wpisy.size) {
        if (z.wpisy.size > prevCount) listState.animateScrollToItem(z.wpisy.size - 1)
        prevCount = z.wpisy.size
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text(z.nazwa, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
                actions = {
                    IconButton(onClick = { printZbiorka(context, z) }) {
                        Icon(Icons.Default.Print, contentDescription = "Drukuj")
                    }
                    IconButton(onClick = { showEditList = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edytuj listę")
                    }
                    IconButton(onClick = { showDeleteList = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Usuń listę")
                    }
                },
            )
        },
        bottomBar = { SummaryBar(z, onWydaj = onWydaj, onCofnij = onCofnij) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Dodaj osobę") },
            )
        },
    ) { padding ->
        if (z.wpisy.isEmpty()) {
            Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Lista jest pusta.\nDodaj pierwszą osobę i ile dała.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(z.wpisy, key = { it.id }) { w ->
                    WpisRow(z, w, onClick = { editing = w })
                }
            }
        }
    }

    if (showAdd) {
        WpisDialog(
            numer = (z.wpisy.maxOfOrNull { it.numer } ?: 0) + 1,
            skladka = z.skladka,
            initialKwota = if (z.skladka > 0) kwotaDoPola(z.skladka) else "",
            confirmLabel = "Dodaj",
            onDismiss = { showAdd = false },
            onConfirm = { osoba, kwota ->
                onAddEntry(osoba, kwota)
                showAdd = false
            },
        )
    }

    editing?.let { w ->
        WpisDialog(
            numer = w.numer,
            skladka = z.skladka,
            confirmLabel = "Zapisz",
            initialOsoba = w.osoba,
            initialKwota = kwotaDoPola(w.kwota),
            onDismiss = { editing = null },
            onConfirm = { osoba, kwota ->
                onEditEntry(w.id, osoba, kwota)
                editing = null
            },
            onDelete = {
                deletingEntry = w
                editing = null
            },
        )
    }

    deletingEntry?.let { w ->
        ConfirmDialog(
            title = "Usunąć wpis?",
            text = "Numer ${w.numer}: ${w.osoba}. Kolejne numery zostaną przesunięte.",
            confirmLabel = "Usuń",
            onDismiss = { deletingEntry = null },
            onConfirm = {
                onDeleteEntry(w.id)
                deletingEntry = null
            },
        )
    }

    if (showEditList) {
        ListaDialog(
            title = "Edytuj listę",
            confirmLabel = "Zapisz",
            initialNazwa = z.nazwa,
            initialCel = kwotaDoPola(z.cel),
            initialOsoby = if (z.liczbaOsob > 0) z.liczbaOsob.toString() else "",
            initialSkladka = if (z.skladka > 0) kwotaDoPola(z.skladka) else "",
            onDismiss = { showEditList = false },
            onConfirm = { nazwa, cel, skladka, osoby ->
                onEditList(nazwa, cel, skladka, osoby)
                showEditList = false
            },
        )
    }

    if (showDeleteList) {
        ConfirmDialog(
            title = "Usunąć całą listę?",
            text = "Lista „${z.nazwa}” razem ze wszystkimi wpisami zostanie usunięta.",
            confirmLabel = "Usuń",
            onDismiss = { showDeleteList = false },
            onConfirm = {
                showDeleteList = false
                onDeleteList()
            },
        )
    }
}

@Composable
private fun WpisRow(z: Zbiorka, w: Wpis, onClick: () -> Unit) {
    val reszta = z.reszta(w)
    val brak = z.brakujeOdOsoby(w)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(16.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        w.numer.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            },
            headlineContent = {
                Text(w.osoba, maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            supportingContent = if (reszta > 0L || brak > 0L) {
                { WpisSupport(reszta, brak) }
            } else {
                null
            },
            trailingContent = {
                Text(
                    formatKwota(w.kwota),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            },
        )
    }
}

@Composable
private fun WpisSupport(reszta: Long, brak: Long) {
    val cs = MaterialTheme.colorScheme
    if (reszta > 0L) {
        Text(
            "Reszta do wydania: ${formatKwota(reszta)}",
            fontWeight = FontWeight.Bold,
            color = cs.primary,
        )
    } else {
        Text(
            "Brakuje ${formatKwota(brak)} do składki",
            fontWeight = FontWeight.SemiBold,
            color = cs.error,
        )
    }
}

/** Dolny pasek: suma, cel, szybkie przyciski reszty, pasek postępu i status. */
@Composable
private fun SummaryBar(z: Zbiorka, onWydaj: (Long) -> Unit, onCofnij: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val progress = if (z.cel > 0) (z.saldo.toFloat() / z.cel).coerceIn(0f, 1f) else 0f
    val statusColor = when {
        z.brakuje > 0 -> cs.onSurfaceVariant
        z.brakuje == 0L -> cs.primary
        else -> cs.tertiary
    }

    Surface(
        color = cs.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text("Suma", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    Text(
                        formatKwota(z.suma),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Cel", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    Text(formatKwota(z.cel), style = MaterialTheme.typography.titleLarge)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Wydano resztę" +
                    if (z.wydanoRazem > 0L) " · razem ${formatKwota(z.wydanoRazem)}" else "",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KwotyReszty.forEach { grosze ->
                    AssistChip(
                        onClick = { onWydaj(grosze) },
                        label = { Text(formatKwota(grosze)) },
                        leadingIcon = {
                            Icon(
                                if (grosze <= 500L) Icons.Default.Paid else Icons.Default.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                AssistChip(
                    onClick = onCofnij,
                    enabled = z.wydano.isNotEmpty(),
                    label = { Text("Cofnij") },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }

            Spacer(Modifier.height(10.dp))
            WavyProgressBar(progress = progress, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Text(
                statusText(z),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
            )
            if (z.wydanoRazem > 0L) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "W kasie po wydaniu reszty: ${formatKwota(z.saldo)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
            if (z.skladka > 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "Po ${formatKwota(z.skladka)} od osoby · ${osobyOpis(z)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
            if (z.resztaRazem > 0L || z.wydanoRazem > 0L) {
                Spacer(Modifier.height(2.dp))
                when {
                    z.doWydania > 0L -> Text(
                        "Do wydania: ${formatKwota(z.doWydania)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                    )
                    z.doWydania == 0L -> Text(
                        "Cała reszta wydana",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                    )
                    else -> Text(
                        "Wydano o ${formatKwota(-z.doWydania)} za dużo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.error,
                    )
                }
            }
        }
    }
}
