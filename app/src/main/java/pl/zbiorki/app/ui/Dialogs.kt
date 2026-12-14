package pl.zbiorki.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.zbiorki.app.util.formatKwota
import pl.zbiorki.app.util.parseKwota
import pl.zbiorki.app.util.wylicz

/**
 * Dialog nowej / edytowanej listy.
 * Wystarczy wpisać dwie z trzech rzeczy (cel, liczba osób, składka) – trzecia policzy się sama.
 */
@Composable
fun ListaDialog(
    title: String,
    confirmLabel: String,
    initialNazwa: String = "",
    initialCel: String = "",
    initialOsoby: String = "",
    initialSkladka: String = "",
    onDismiss: () -> Unit,
    onConfirm: (nazwa: String, cel: Long, skladka: Long, osoby: Int) -> Unit,
) {
    var nazwa by rememberSaveable { mutableStateOf(initialNazwa) }
    var cel by rememberSaveable { mutableStateOf(initialCel) }
    var osoby by rememberSaveable { mutableStateOf(initialOsoby) }
    var skladka by rememberSaveable { mutableStateOf(initialSkladka) }

    val w = wylicz(cel, osoby, skladka)
    val ok = nazwa.isNotBlank() && w != null
    val info = w?.info
    val ostrzezenie = w?.ostrzezenie

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = nazwa,
                    onValueChange = { nazwa = it },
                    label = { Text("Do czego jest lista") },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                OutlinedTextField(
                    value = cel,
                    onValueChange = { cel = it },
                    label = { Text("Cel (zł)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    value = osoby,
                    onValueChange = { osoby = it.filter { c -> c.isDigit() } },
                    label = { Text("Ile osób ma wpłacić") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = skladka,
                    onValueChange = { skladka = it },
                    label = { Text("Ile ma zapłacić każdy (zł)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Text(
                    "Wpisz dwie z trzech rzeczy: cel, liczbę osób albo składkę – trzecia policzy się sama. " +
                        "Samo „cel” też wystarczy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (info != null) {
                    Text(
                        info,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (ostrzezenie != null) {
                    Text(
                        ostrzezenie,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = ok,
                onClick = {
                    if (w != null) onConfirm(nazwa.trim(), w.cel, w.skladka, w.osoby)
                },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

/**
 * Dialog osoby na liście: imię i nazwisko oraz ile dała. Numerek jest nadawany sam.
 * Gdy lista ma składkę, na bieżąco pokazuje resztę do wydania.
 */
@Composable
fun WpisDialog(
    numer: Int,
    skladka: Long,
    confirmLabel: String,
    initialOsoba: String = "",
    initialKwota: String = "",
    onDismiss: () -> Unit,
    onConfirm: (osoba: String, kwota: Long) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var osoba by rememberSaveable { mutableStateOf(initialOsoba) }
    var kwota by rememberSaveable { mutableStateOf(initialKwota) }
    val kwotaValue = parseKwota(kwota)
    val ok = osoba.isNotBlank() && kwotaValue != null

    val reszta: Long = if (kwotaValue != null && skladka > 0) maxOf(0L, kwotaValue - skladka) else 0L
    val preview: String? = if (kwotaValue != null && skladka > 0) {
        when {
            kwotaValue > skladka -> "Reszta do wydania: ${formatKwota(reszta)}"
            kwotaValue == skladka -> "Równo – bez reszty"
            else -> "Brakuje ${formatKwota(skladka - kwotaValue)} do składki"
        }
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Numer $numer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (skladka > 0) {
                    Text(
                        "Składka: ${formatKwota(skladka)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = osoba,
                    onValueChange = { osoba = it },
                    label = { Text("Imię i nazwisko") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                OutlinedTextField(
                    value = kwota,
                    onValueChange = { kwota = it },
                    label = { Text("Ile dał(a) (zł)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (preview != null) {
                    Text(
                        preview,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (reszta > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = ok,
                onClick = { if (kwotaValue != null) onConfirm(osoba.trim(), kwotaValue) },
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Usuń", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Anuluj") }
            }
        },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}
