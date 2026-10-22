package com.ganpanchange.domain.port

/** Wall-clock time, injected so tests can fix it (design §4.2). */
fun interface Clock {
    fun nowMillis(): Long
}
