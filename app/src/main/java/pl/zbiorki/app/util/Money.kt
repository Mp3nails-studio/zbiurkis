package pl.zbiorki.app.util

import pl.zbiorki.app.data.Zbiorka
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

val PL: Locale = Locale.forLanguageTag("pl-PL")

/** "12,50" albo "12.5" -> grosze. Zwraca null, gdy tekst nie jest poprawną kwotą. */
fun parseKwota(text: String): Long? {
    val t = text.trim().replace(" ", "").replace(',', '.')
    if (t.isEmpty()) return null
    val bd = t.toBigDecimalOrNull() ?: return null
    if (bd.signum() < 0) return null
    return bd.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}

/** Grosze -> "1 250,50 zł" (bez groszy, gdy są zerowe). */
fun formatKwota(grosze: Long): String {
    val a = abs(grosze)
    val zl = NumberFormat.getIntegerInstance(PL).format(a / 100)
    val gr = a % 100
    val sign = if (grosze < 0) "-" else ""
    return if (gr == 0L) "$sign$zl zł" else "$sign$zl,${"%02d".format(gr)} zł"
}

/** Grosze -> tekst do pola edycji ("50" albo "50,50"). */
fun kwotaDoPola(grosze: Long): String =
    if (grosze % 100 == 0L) (grosze / 100).toString() else "${grosze / 100},${"%02d".format(grosze % 100)}"

fun statusText(z: Zbiorka): String = when {
    z.brakuje > 0 -> "Brakuje ${formatKwota(z.brakuje)}"
    z.brakuje == 0L -> "Cel osiągnięty – zgadza się"
    else -> "Nadwyżka ${formatKwota(-z.brakuje)}"
}

fun osobyText(n: Int): String = when {
    n == 1 -> "1 osoba"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "$n osoby"
    else -> "$n osób"
}

/** "3 z 17 osób", gdy znamy planowaną liczbę osób, w przeciwnym razie "3 osoby". */
fun osobyOpis(z: Zbiorka): String {
    val n = z.wpisy.size
    val plan = z.planowanaLiczbaOsob
    return if (plan != null) "$n z $plan osób" else osobyText(n)
}

/** Wynik przeliczenia pól cel / osoby / składka. */
data class Wyliczenie(
    val cel: Long,
    val osoby: Int,       // 0 = nieznana
    val skladka: Long,    // 0 = brak
    val info: String?,
    val ostrzezenie: String?,
)

/**
 * Z dwóch podanych wartości liczy trzecią:
 *  - cel i osoby  -> składka = cel / osoby (dzielenie),
 *  - osoby i składka -> cel = osoby × składka (mnożenie),
 *  - cel i składka -> osoby = cel / składka.
 * Samo "cel" też wystarczy. Zwraca null, gdy dane są niepoprawne albo niepełne.
 */
fun wylicz(celT: String, osobyT: String, skladkaT: String): Wyliczenie? {
    val cel: Long? = if (celT.isBlank()) null else (parseKwota(celT) ?: return null)
    val osoby: Int? = if (osobyT.isBlank()) null else (osobyT.trim().toIntOrNull() ?: return null)
    val skladka: Long? = if (skladkaT.isBlank()) null else (parseKwota(skladkaT) ?: return null)

    if (cel != null && cel <= 0L) return null
    if (osoby != null && (osoby <= 0 || osoby > 100_000)) return null
    if (skladka != null && skladka <= 0L) return null

    return when {
        cel != null && osoby != null && skladka != null -> {
            val iloczyn = osoby.toLong() * skladka
            Wyliczenie(
                cel, osoby, skladka, null,
                if (iloczyn != cel) {
                    "Osoby × składka = ${formatKwota(iloczyn)}, a cel to ${formatKwota(cel)}"
                } else {
                    null
                },
            )
        }
        cel != null && osoby != null -> {
            val s = (cel + osoby / 2) / osoby
            val zaokraglone = cel % osoby != 0L
            Wyliczenie(
                cel, osoby, s,
                "Każdy wpłaca ${formatKwota(s)}" + if (zaokraglone) " (po zaokrągleniu)" else "",
                null,
            )
        }
        osoby != null && skladka != null -> {
            val c = osoby.toLong() * skladka
            Wyliczenie(c, osoby, skladka, "Cel: ${formatKwota(c)} ($osoby × ${formatKwota(skladka)})", null)
        }
        cel != null && skladka != null -> {
            if (cel % skladka == 0L) {
                val o = cel / skladka
                if (o > 100_000L) return null
                Wyliczenie(cel, o.toInt(), skladka, "Wychodzi ${osobyText(o.toInt())} po ${formatKwota(skladka)}", null)
            } else {
                Wyliczenie(cel, 0, skladka, null, "Cel nie dzieli się równo przez składkę")
            }
        }
        cel != null -> Wyliczenie(cel, 0, 0L, null, null)
        else -> null
    }
}
