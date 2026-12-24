package com.vs.schoolmessenger.Utils

/**
 * For reports whose answer does not say what was asked: one request runs at a time, and a newer pick waits for the
 * running one, so an old answer is never shown for a new filter.
 */
class LatestRequest<T : Any>(private val send: (T) -> Unit) {

    private var wanted: T? = null
    private var running: T? = null

    fun ask(request: T) {
        wanted = request
        if (running == null) start(request)
    }

    /** Call when an answer arrives. False: it is for an older pick, and the latest one is now on its way. */
    fun isAnswered(): Boolean {
        val answered = running
        running = null
        val latest = wanted
        if (latest == null || answered == latest) return true
        start(latest)
        return false
    }

    private fun start(request: T) {
        running = request
        send(request)
    }
}
