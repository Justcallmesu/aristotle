package io.github.justcallmesu.aristotle.data

/**
 * A [MemoryStore] that counts its writes: [edits] is the number of `edit()` calls (one commit each), [singles] the number
 * of `put`/`remove` calls. The start step of MP3 must change a file with ONE `edit()` and no single write.
 */
class EditCountingStore(initial: Map<String, String> = emptyMap()) : KeyValueStore {
    val map = LinkedHashMap(initial)
    var edits = 0
        private set
    var singles = 0
        private set

    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) {
        singles++
        map[key] = value
    }
    override fun remove(key: String) {
        singles++
        map.remove(key)
    }
    override fun keys(): Set<String> = map.keys.toSet()
    override fun edit(changes: Map<String, String?>, durable: Boolean) {
        edits++
        changes.forEach { (key, value) -> if (value == null) map.remove(key) else map[key] = value }
    }

    fun snapshot(): Map<String, String> = LinkedHashMap(map)
}
