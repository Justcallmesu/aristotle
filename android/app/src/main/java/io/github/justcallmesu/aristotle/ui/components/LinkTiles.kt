package io.github.justcallmesu.aristotle.ui.components

import io.github.justcallmesu.aristotle.R

/** The tiles the error pages share: a name and its status word, in the state the page says. */
object LinkTiles {
    val phoneConnected = PathTile(R.string.link_phone, R.string.link_ok_connected, TileState.Fine)
    val phoneRefused = PathTile(R.string.link_phone, R.string.link_refused, TileState.Fine)
    val serverAnswered = PathTile(R.string.link_server, R.string.link_ok_answered, TileState.Fine)
    val hermesAnswered = PathTile(R.string.link_hermes, R.string.link_ok_answered, TileState.Fine)

    fun server(status: Int, state: TileState) = PathTile(R.string.link_server, status, state)

    fun hermes(status: Int, state: TileState) = PathTile(R.string.link_hermes, status, state)

    fun chat(status: Int, state: TileState) = PathTile(R.string.link_chat, status, state)
}
