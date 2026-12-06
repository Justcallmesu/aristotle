package io.github.justcallmesu.aristotle.ui.pcs

import io.github.justcallmesu.aristotle.data.PcName
import io.github.justcallmesu.aristotle.data.PcView
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.StoredPcInfo
import io.github.justcallmesu.aristotle.data.Network
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** Shared by the MP6 tests: the app's source and string files, and stored PCs to build entries from. */
internal object PcUi {
    const val PKG = "java/io/github/justcallmesu/aristotle"

    fun main(path: String): File = listOf(File("src/main/$path"), File("app/src/main/$path")).first { it.exists() }

    fun source(path: String): String = main("$PKG/$path").readText()

    fun strings(locale: String): Map<String, String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(main("res/$locale/strings.xml")).documentElement
        val nodes = root.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
    }

    fun placeholders(text: String): List<String> = Regex("%\\d\\$[sd]").findAll(text).map { it.value }.toList()

    /** The part of [text] from [from] to the first [to] after it (both kept out). */
    fun between(text: String, from: String, to: String): String = text.substringAfter(from).substringBefore(to)

    fun lan(host: String) = ServerEndpoint(host, 8760, Network.Lan)

    fun tailscale(host: String) = ServerEndpoint(host, 8760, Network.Tailscale)

    fun stored(id: String, host: String, fingerprint: String? = null, lastUsed: Long? = null, device: String? = id) =
        StoredPcInfo(id, fingerprint, listOf(lan(host)), lan(host).baseUrl, lastUsed, device)

    fun entries(vararg stored: StoredPcInfo, names: Map<String, PcName> = emptyMap(), pointer: String? = stored.firstOrNull()?.pcId): List<PcEntry> =
        PcEntries.of(PcView.build(stored.toList(), names, pointer))

    /** A 32-byte pin as the store keeps it: 16 groups of 4 upper-case hex digits. */
    fun pin(first: String): String = (first + "0".repeat(64 - first.length)).chunked(4).joinToString(" ")
}
