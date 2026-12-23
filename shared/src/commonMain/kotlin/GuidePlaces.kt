package repository

import AppSettings
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Where someone stopped reading: [item] list items after the start of the section [anchor], and [offset] pixels into
 * that item. Counting from the section keeps the place right if trophies above are hidden or the guide gets longer.
 * [index] in the whole list is used if the section is gone or there is none.
 */
@Serializable
data class GuidePlace(val anchor: String?, val item: Int, val index: Int, val offset: Int)

/** Turns a position in the list into a place, with the result of [anchorIndexes]. */
fun Map<String, Int>.placeAt(index: Int, offset: Int): GuidePlace {
    val section = entries.filter { it.value <= index }.maxByOrNull { it.value }
    return GuidePlace(section?.key, index - (section?.value ?: 0), index, offset)
}

/** The opposite of [placeAt], for a list that may have changed since. */
fun Map<String, Int>.indexOf(place: GuidePlace): Int {
    val start = get(place.anchor) ?: return place.index
    // The section may have become shorter: stay inside of it.
    val next = values.filter { it > start }.minOrNull() ?: Int.MAX_VALUE
    return (start + place.item).coerceAtMost(next - 1)
}

/** Remembers the place in the guides read last. */
class GuidePlaces(private val settings: Settings, private val limit: Int = 50) {
    operator fun get(guideUrl: String): GuidePlace? = load()[guideUrl.key()]

    /** The start of a guide needs no memory, so it only makes room for others. */
    operator fun set(guideUrl: String, place: GuidePlace) {
        val places = load() - guideUrl.key()
        val isStart = place.index == 0 && place.offset == 0
        save(if (isStart) places else places + (guideUrl.key() to place))
    }

    fun clear() = settings.remove(KEY)

    private fun load(): Map<String, GuidePlace> = try {
        settings.getStringOrNull(KEY)?.let { Json.decodeFromString(it) } ?: emptyMap()
    } catch (_: IllegalArgumentException) { // written by another version
        emptyMap()
    }

    /** The newest are at the end. */
    private fun save(places: Map<String, GuidePlace>) {
        val newest = places.entries.toList().takeLast(limit).associate { it.toPair() }
        settings.putString(KEY, Json.encodeToString(newest))
    }

    private fun String.key() = substringBefore("#")

    private companion object {
        const val KEY = "guide_places"
    }
}

val guidePlaces by lazy { GuidePlaces(AppSettings.settings) }
