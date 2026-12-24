package com.example.todo.data

import com.example.todo.data.local.RoomTodoLocalDataSource
import com.example.todo.domain.TodoError
import com.example.todo.testing.TestClock
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The app scenarios of spec/scenarios.md (A1–A12). A [Device] is one copy of the app with its own Room database;
 * the devices of a test share one in-memory server and one clock. Robolectric gives Room an Android SQLite on this
 * computer, so the tests run without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
class SyncScenarioTest {
    private val server = FakeTodoServer()
    private val clock = TestClock()

    @Test
    fun a1AddedTodoIsOnTopAtOnceAndPending() = runTest {
        val device = Device(server, clock)
        device.add("First")
        val second = device.add("Second")

        assertEquals(listOf("Second", "First"), device.list().map { it.title })
        assertTrue(second in device.local.pending())
    }

    @Test
    fun a2BlankTitleSavesNothing() = runTest {
        val device = Device(server, clock)

        assertFailsWith<TodoError.InvalidTitle> { device.add(" \n ") }
        assertTrue(device.list().isEmpty())
        assertTrue(device.local.pending().isEmpty())
    }

    @Test
    fun a3RenameMarkDoneAndDeleteShowAtOnce() = runTest {
        val device = Device(server, clock)
        val milk = device.add("Buy milk")
        val bread = device.add("Buy bread")

        device.rename(milk.id, "Buy oat milk")
        device.setDone(milk.id, isDone = true)
        device.delete(bread.id)

        val list = device.list()
        assertEquals(listOf("Buy oat milk"), list.map { it.title })
        assertTrue(list.first().isDone)
    }

    @Test
    fun a4ChangesWaitForTheServer() = runTest {
        val device = Device(server, clock)
        server.reachable = false
        val todo = device.add("Buy milk")

        assertFailsWith<TodoError.SyncFailed> { device.sync() }
        assertEquals(listOf(todo), device.local.pending())

        server.reachable = true
        device.sync()
        assertTrue(device.local.pending().isEmpty())
        assertEquals(todo, server.todo(todo.id))
    }

    @Test
    fun a5AnotherDeviceSeesTheTodoAfterSyncing() = runTest {
        val phone = Device(server, clock)
        val tablet = Device(server, clock)

        phone.add("Buy milk")
        phone.sync()
        tablet.sync()

        assertEquals(listOf("Buy milk"), tablet.list().map { it.title })
    }

    @Test
    fun a6TheChangeTheServerReceivesLastWins() = runTest {
        val phone = Device(server, clock)
        val tablet = Device(server, clock)
        val todo = phone.add("Buy milk")
        phone.sync()
        tablet.sync()

        server.reachable = false
        phone.rename(todo.id, "From the phone")
        tablet.rename(todo.id, "From the tablet")
        server.reachable = true
        phone.sync()
        tablet.sync()
        phone.sync()

        assertEquals(listOf("From the tablet"), phone.list().map { it.title })
        assertEquals(listOf("From the tablet"), tablet.list().map { it.title })
    }

    @Test
    fun a7APullDoesNotOverwriteAPendingChange() = runTest {
        val device = Device(server, clock)
        val todo = device.add("Buy milk")
        device.sync()
        device.rename(todo.id, "Changed here")

        // The server sends an older version of the same to-do while the change here is still pending.
        device.local.apply(listOf(todo), latestRevision = 1)
        assertEquals(listOf("Changed here"), device.list().map { it.title })

        device.sync()
        assertEquals("Changed here", server.todo(todo.id)?.title)
    }

    @Test
    fun a8ASyncThatFailsWhilePullingLosesNothing() = runTest {
        val device = Device(server, clock)
        val todo = device.add("Buy milk")
        device.sync()
        val cursor = device.local.cursor()

        device.rename(todo.id, "Buy oat milk")
        server.failNextPullOnce()
        assertFailsWith<TodoError.SyncFailed> { device.sync() }

        assertEquals(cursor, device.local.cursor())
        assertEquals("Buy oat milk", server.todo(todo.id)?.title)
        device.sync()
        assertTrue(device.local.cursor() > cursor)
    }

    @Test
    fun a9AChangeMadeWhileSendingStaysPending() = runTest {
        val device = Device(server, clock)
        val todo = device.add("Buy milk")
        server.onNextPush { device.rename(todo.id, "Changed while sending") }

        device.sync()
        assertEquals(listOf("Changed while sending"), device.local.pending().map { it.title })
        assertEquals(listOf("Changed while sending"), device.list().map { it.title })

        device.sync()
        assertEquals("Changed while sending", server.todo(todo.id)?.title)
        assertTrue(device.local.pending().isEmpty())
    }

    @Test
    fun a9AChangeInTheSameMillisecondStaysPendingToo() = runTest {
        val device = Device(server, TestClock(step = Duration.ZERO))
        val todo = device.add("Buy milk")

        server.onNextPush { device.rename(todo.id, "Changed while sending") }
        device.sync()
        assertEquals(listOf("Changed while sending"), device.local.pending().map { it.title })

        server.onNextPush { device.setDone(todo.id, isDone = true) }
        device.sync()
        assertEquals(listOf(true), device.local.pending().map { it.isDone })

        server.onNextPush { device.delete(todo.id) }
        device.sync()
        assertEquals(listOf(true), device.local.pending().map { it.deleted })

        device.sync()
        assertEquals(true, server.todo(todo.id)?.deleted)
        assertTrue(device.local.pending().isEmpty())
    }

    @Test
    fun a10TheListAndPendingMarksSurviveARestart() = runTest {
        val first = Device(server, clock, local = RoomTodoLocalDataSource.open(context(), "todo.db"))
        val todo = first.add("Buy milk")
        first.local.close()

        val reopened = Device(server, clock, local = RoomTodoLocalDataSource.open(context(), "todo.db"))

        assertEquals(listOf(todo), reopened.list())
        assertEquals(listOf(todo), reopened.local.pending())
    }

    @Test
    fun a11MorePendingThanOnePushCarriesGoInSeveralPushes() = runTest {
        val device = Device(server, clock)
        val todos = (1..501).map { device.add("To-do $it") }

        device.sync()

        assertEquals(listOf(500, 1), server.pushSizes)
        assertTrue(device.local.pending().isEmpty())
        assertTrue(todos.all { server.todo(it.id) == it })
    }

    @Test
    fun a12ADeletionReachesTheServerAndTheOtherDevice() = runTest {
        val phone = Device(server, clock)
        val tablet = Device(server, clock)
        val todo = phone.add("Buy milk")
        phone.sync()
        tablet.sync()
        assertEquals(listOf("Buy milk"), tablet.list().map { it.title })

        phone.delete(todo.id)
        // The deletion is stored as a pending change, not only hidden, so the next sync sends it.
        assertTrue(phone.local.pending().single { it.id == todo.id }.deleted)
        phone.sync()
        tablet.sync()

        assertEquals(true, server.todo(todo.id)?.deleted)
        assertTrue(tablet.list().isEmpty())
    }
}
