package pl.zbiorki.app.data

import java.util.UUID

/** Jedna osoba na liście. Kwoty trzymamy w groszach. [kwota] to to, co osoba faktycznie dała. */
data class Wpis(
    val id: String = UUID.randomUUID().toString(),
    val numer: Int,
    val osoba: String,
    val kwota: Long,
)

/**
 * Lista: do czego jest, jaki ma cel i kto ile dał.
 * [skladka] to kwota, którą ma zapłacić każdy (0 = brak stałej składki).
 * [liczbaOsob] to planowana liczba osób (0 = nie wiadomo).
 * [wydano] to kolejne kwoty reszty, które już wydano (odejmują się od sumy).
 */
data class Zbiorka(
    val id: String = UUID.randomUUID().toString(),
    val nazwa: String,
    val cel: Long,
    val skladka: Long = 0,
    val liczbaOsob: Int = 0,
    val wydano: List<Long> = emptyList(),
    val wpisy: List<Wpis> = emptyList(),
    val utworzono: Long = System.currentTimeMillis(),
) {
    /** Reszta, którą trzeba wydać tej osobie (tyle, ile dała ponad składkę). */
    fun reszta(w: Wpis): Long = if (skladka > 0) maxOf(0L, w.kwota - skladka) else 0L

    /** Ile jeszcze brakuje tej osobie do składki. */
    fun brakujeOdOsoby(w: Wpis): Long = if (skladka > 0) maxOf(0L, skladka - w.kwota) else 0L

    /** Suma tego, co ludzie faktycznie dali (bez odejmowania reszty). */
    val suma: Long get() = wpisy.sumOf { it.kwota }

    val resztaRazem: Long get() = wpisy.sumOf { reszta(it) }
    val wydanoRazem: Long get() = wydano.sum()

    /** Ile realnie jest w kasie: to, co dali, minus wydana reszta. Z tym porównujemy cel. */
    val saldo: Long get() = suma - wydanoRazem

    /** Dodatnie = ile jeszcze brakuje, 0 = zgadza się, ujemne = nadwyżka (np. reszta do wydania). */
    val brakuje: Long get() = cel - saldo

    /** Ile reszty zostało do wydania (ujemne = wydano za dużo). */
    val doWydania: Long get() = resztaRazem - wydanoRazem

    val planowanaLiczbaOsob: Int?
        get() = when {
            liczbaOsob > 0 -> liczbaOsob
            skladka > 0 && cel % skladka == 0L -> (cel / skladka).toInt()
            else -> null
        }
}
