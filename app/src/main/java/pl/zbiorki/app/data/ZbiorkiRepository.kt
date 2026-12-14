package pl.zbiorki.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Zapis i odczyt list do prostego pliku JSON w pamięci aplikacji. */
class ZbiorkiRepository(private val file: File) {

    fun load(): List<Zbiorka> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val w = o.getJSONArray("wpisy")
                val wy = o.optJSONArray("wydano")
                Zbiorka(
                    id = o.getString("id"),
                    nazwa = o.getString("nazwa"),
                    cel = o.getLong("cel"),
                    skladka = o.optLong("skladka", 0L),
                    liczbaOsob = o.optInt("liczbaOsob", 0),
                    utworzono = o.optLong("utworzono"),
                    wydano = if (wy == null) emptyList() else List(wy.length()) { k -> wy.getLong(k) },
                    wpisy = List(w.length()) { j ->
                        val p = w.getJSONObject(j)
                        Wpis(
                            id = p.getString("id"),
                            numer = p.getInt("numer"),
                            osoba = p.getString("osoba"),
                            kwota = p.getLong("kwota"),
                        )
                    },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(list: List<Zbiorka>) {
        val arr = JSONArray()
        list.forEach { z ->
            val wpisy = JSONArray()
            z.wpisy.forEach { w ->
                wpisy.put(
                    JSONObject()
                        .put("id", w.id)
                        .put("numer", w.numer)
                        .put("osoba", w.osoba)
                        .put("kwota", w.kwota)
                )
            }
            val wydano = JSONArray()
            z.wydano.forEach { wydano.put(it) }
            arr.put(
                JSONObject()
                    .put("id", z.id)
                    .put("nazwa", z.nazwa)
                    .put("cel", z.cel)
                    .put("skladka", z.skladka)
                    .put("liczbaOsob", z.liczbaOsob)
                    .put("utworzono", z.utworzono)
                    .put("wydano", wydano)
                    .put("wpisy", wpisy)
            )
        }
        // zapis przez plik tymczasowy, żeby przerwany zapis nie uszkodził danych
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(file)
    }
}
