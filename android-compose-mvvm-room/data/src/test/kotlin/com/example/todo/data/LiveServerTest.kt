package com.example.todo.data

import com.example.todo.data.remote.RetrofitTodoRemoteDataSource
import com.example.todo.testing.TestClock
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Two devices meeting on a real server from this repository, over HTTP. Runs only when TODO_SERVER_URL points at
 * one (for example `mise run serve` in server-python-fastapi); skipped otherwise.
 */
@RunWith(RobolectricTestRunner::class)
class LiveServerTest {
    private val serverUrl = System.getenv("TODO_SERVER_URL").orEmpty()

    @BeforeTest
    fun needsAServer() {
        assumeTrue("Set TODO_SERVER_URL to a running server", serverUrl.isNotEmpty())
    }

    @Test
    fun twoDevicesMeetOnARealServer() = runTest {
        val remote = RetrofitTodoRemoteDataSource(serverUrl)
        val clock = TestClock(start = Instant.now().truncatedTo(ChronoUnit.MILLIS))
        val phone = Device(remote, clock)
        val tablet = Device(remote, clock)

        val todo = phone.add("Made on the phone")
        phone.sync()
        tablet.sync()
        assertTrue(tablet.list().any { it.id == todo.id })

        tablet.rename(todo.id, "Renamed on the tablet")
        tablet.sync()
        phone.sync()
        assertEquals("Renamed on the tablet", phone.list().first { it.id == todo.id }.title)

        phone.delete(todo.id)
        phone.sync()
        tablet.sync()
        assertFalse(tablet.list().any { it.id == todo.id })
    }
}
