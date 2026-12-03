package com.example.todo.testing

import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

/** A clock that moves one second forward on every reading, so every change is later than the one before. */
class TestClock(start: Instant = Instant.ofEpochSecond(1_800_000_000)) {
    private val current = AtomicReference(start)

    fun now(): Instant = current.updateAndGet { it.plusSeconds(1) }
}
