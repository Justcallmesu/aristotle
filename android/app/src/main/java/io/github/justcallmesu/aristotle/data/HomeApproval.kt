package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.withTimeoutOrNull

/**
 * Which listed sessions wait for an approval (design.md §5 Home, Q175). `session.list` carries no approval state, so Home
 * asks `session.active_list` for the same profile each time it lists, and matches rows by id ([SessionSummary.ids] against
 * [ActiveSession.ids]).
 */
object HomeApproval {
    /** Every id of the sessions whose status is `waiting`; a failed read (null) names none. */
    fun waitingIds(active: List<ActiveSession>?): Set<String> =
        active.orEmpty().filter { RunningStatus.of(it.status) == RunningStatus.Waiting }.flatMapTo(HashSet()) { it.ids }

    fun isWaiting(session: SessionSummary, waiting: Set<String>): Boolean = session.ids.any { it in waiting }

    /**
     * One `session.active_list` of [profile] (null = launch profile). Any failure, a closed link and a slow answer included,
     * reads as nobody waiting: the list stays, no error is shown, and the next list load asks again. Cancellation passes.
     */
    suspend fun read(link: RelayLink, profile: String?): Set<String> {
        val active = withTimeoutOrNull(READ_TIMEOUT_MS) {
            try {
                HermesJson.decodeFromJsonElement(ActiveListResult.serializer(), link.call(RunningWork.ACTIVE_LIST, RunningFrames.activeList(profile))).sessions
            } catch (_: RpcException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        return waitingIds(active)
    }

    const val READ_TIMEOUT_MS = 5_000L
}
