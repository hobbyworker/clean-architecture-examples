import Foundation
import Testing
import Domain
import DataLayer
import Fakes

/// The app scenarios of spec/scenarios.md (A1–A12). A `Device` is one copy of the app with its own
/// SwiftData store; the devices of a test share one in-memory server and one clock.
///
/// One at a time: on macOS 26 the test process sometimes crashed (signal 11) while these scenarios ran in parallel,
/// each making its own SwiftData containers.
@Suite(.serialized)
struct SyncScenarioTests {
    let server = FakeTodoServer()
    let clock = TestClock()

    @Test func a1AddedTodoIsOnTopAtOnceAndPending() async throws {
        let device = try Device(remote: server, clock: clock)
        try await device.add(title: "First")
        let second = try await device.add(title: "Second")

        #expect(await device.list().map(\.title) == ["Second", "First"])
        #expect(try await device.local.pending().contains(second))
    }

    @Test func a2BlankTitleSavesNothing() async throws {
        let device = try Device(remote: server, clock: clock)
        await #expect(throws: TodoError.invalidTitle) { try await device.add(title: " \n ") }
        #expect(await device.list().isEmpty)
        #expect(try await device.local.pending().isEmpty)
    }

    @Test func a3RenameMarkDoneAndDeleteShowAtOnce() async throws {
        let device = try Device(remote: server, clock: clock)
        let milk = try await device.add(title: "Buy milk")
        let bread = try await device.add(title: "Buy bread")

        try await device.rename(id: milk.id, title: "Buy oat milk")
        try await device.setDone(id: milk.id, isDone: true)
        try await device.delete(id: bread.id)

        let list = await device.list()
        #expect(list.map(\.title) == ["Buy oat milk"])
        #expect(list.first?.isDone == true)
    }

    @Test func a4ChangesWaitForTheServer() async throws {
        let device = try Device(remote: server, clock: clock)
        await server.setReachable(false)
        let todo = try await device.add(title: "Buy milk")

        await #expect(throws: TodoError.syncFailed) { try await device.sync() }
        #expect(try await device.local.pending() == [todo])

        await server.setReachable(true)
        try await device.sync()
        #expect(try await device.local.pending().isEmpty)
        #expect(await server.todo(id: todo.id) == todo)
    }

    @Test func a5AnotherDeviceSeesTheTodoAfterSyncing() async throws {
        let phone = try Device(remote: server, clock: clock)
        let tablet = try Device(remote: server, clock: clock)

        try await phone.add(title: "Buy milk")
        try await phone.sync()
        try await tablet.sync()

        #expect(await tablet.list().map(\.title) == ["Buy milk"])
    }

    @Test func a6TheChangeTheServerReceivesLastWins() async throws {
        let phone = try Device(remote: server, clock: clock)
        let tablet = try Device(remote: server, clock: clock)
        let todo = try await phone.add(title: "Buy milk")
        try await phone.sync()
        try await tablet.sync()

        await server.setReachable(false)
        try await phone.rename(id: todo.id, title: "From the phone")
        try await tablet.rename(id: todo.id, title: "From the tablet")
        await server.setReachable(true)
        try await phone.sync()
        try await tablet.sync()
        try await phone.sync()

        #expect(await phone.list().map(\.title) == ["From the tablet"])
        #expect(await tablet.list().map(\.title) == ["From the tablet"])
    }

    @Test func a7APullDoesNotOverwriteAPendingChange() async throws {
        let device = try Device(remote: server, clock: clock)
        let todo = try await device.add(title: "Buy milk")
        try await device.sync()
        try await device.rename(id: todo.id, title: "Changed here")

        // The server sends an older version of the same to-do while the change here is still pending.
        try await device.local.apply([todo], latestRevision: 1)
        #expect(await device.list().map(\.title) == ["Changed here"])

        try await device.sync()
        #expect(await server.todo(id: todo.id)?.title == "Changed here")
    }

    @Test func a8ASyncThatFailsWhilePullingLosesNothing() async throws {
        let device = try Device(remote: server, clock: clock)
        let todo = try await device.add(title: "Buy milk")
        try await device.sync()
        let cursor = try await device.local.cursor()

        try await device.rename(id: todo.id, title: "Buy oat milk")
        await server.failNextPullOnce()
        await #expect(throws: TodoError.syncFailed) { try await device.sync() }

        #expect(try await device.local.cursor() == cursor)
        #expect(await server.todo(id: todo.id)?.title == "Buy oat milk")
        try await device.sync()
        #expect(try await device.local.cursor() > cursor)
    }

    @Test func a9AChangeMadeWhileSendingStaysPending() async throws {
        let device = try Device(remote: server, clock: clock)
        let todo = try await device.add(title: "Buy milk")
        await server.onNextPush {
            try? await device.rename(id: todo.id, title: "Changed while sending")
        }

        try await device.sync()
        #expect(try await device.local.pending().map(\.title) == ["Changed while sending"])
        #expect(await device.list().map(\.title) == ["Changed while sending"])

        try await device.sync()
        #expect(await server.todo(id: todo.id)?.title == "Changed while sending")
        #expect(try await device.local.pending().isEmpty)
    }

    @Test func a9AChangeInTheSameMillisecondStaysPendingToo() async throws {
        let device = try Device(remote: server, clock: TestClock(step: 0))
        let todo = try await device.add(title: "Buy milk")

        await server.onNextPush { try? await device.rename(id: todo.id, title: "Changed while sending") }
        try await device.sync()
        #expect(try await device.local.pending().map(\.title) == ["Changed while sending"])

        await server.onNextPush { try? await device.setDone(id: todo.id, isDone: true) }
        try await device.sync()
        #expect(try await device.local.pending().map(\.isDone) == [true])

        await server.onNextPush { try? await device.delete(id: todo.id) }
        try await device.sync()
        #expect(try await device.local.pending().map(\.deleted) == [true])

        try await device.sync()
        #expect(await server.todo(id: todo.id)?.deleted == true)
        #expect(try await device.local.pending().isEmpty)
    }

    @Test func a10TheListAndPendingMarksSurviveARestart() async throws {
        let folder = FileManager.default.temporaryDirectory.appending(path: UUID().uuidString)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        defer { try? FileManager.default.removeItem(at: folder) }
        let store = folder.appending(path: "Todo.store")

        let todo = try await Device(remote: server, clock: clock, local: SwiftDataTodoLocalDataSource(storeURL: store))
            .add(title: "Buy milk")
        let reopened = try Device(remote: server, clock: clock, local: SwiftDataTodoLocalDataSource(storeURL: store))

        #expect(await reopened.list() == [todo])
        #expect(try await reopened.local.pending() == [todo])
    }

    @Test func a11MoreThanOnePushCarriesGoesInSeveralPushes() async throws {
        let device = try Device(remote: server, clock: clock)
        for number in 1...501 {
            try await device.add(title: "To-do \(number)")
        }

        try await device.sync()

        #expect(await server.pushSizes == [500, 1])
        #expect(await server.count == 501)
        #expect(try await device.local.pending().isEmpty)
    }
    @Test func a12ADeletionReachesTheOtherDevice() async throws {
        let phone = try Device(remote: server, clock: clock)
        let tablet = try Device(remote: server, clock: clock)
        let todo = try await phone.add(title: "Buy milk")
        try await phone.sync()
        try await tablet.sync()

        try await phone.delete(id: todo.id)
        #expect(try await phone.local.pending().first?.deleted == true)
        try await phone.sync()
        try await tablet.sync()

        #expect(await server.todo(id: todo.id)?.deleted == true)
        #expect(await tablet.list().isEmpty)
    }
}

/// One copy of the app: its own store and repository, and the use cases wired the way the app wires them.
struct Device: Sendable {
    let local: SwiftDataTodoLocalDataSource
    let repository: OfflineFirstTodoRepository
    let clock: TestClock

    init(remote: any TodoRemoteDataSource, clock: TestClock, local: SwiftDataTodoLocalDataSource? = nil) throws {
        self.local = try local ?? SwiftDataTodoLocalDataSource.inMemory()
        self.repository = OfflineFirstTodoRepository(local: self.local, remote: remote)
        self.clock = clock
    }

    @discardableResult
    func add(title: String) async throws -> Todo {
        try await AddTodo(repository: repository, now: clock.now, newID: UUID.init)(title: title)
    }

    func rename(id: UUID, title: String) async throws {
        try await RenameTodo(repository: repository, now: clock.now)(id: id, title: title)
    }

    func setDone(id: UUID, isDone: Bool) async throws {
        try await SetTodoDone(repository: repository, now: clock.now)(id: id, isDone: isDone)
    }

    func delete(id: UUID) async throws {
        try await DeleteTodo(repository: repository, now: clock.now)(id: id)
    }

    func sync() async throws {
        try await SyncTodos(repository: repository)()
    }

    /// What the screen would show now: the first list the repository sends.
    func list() async -> [Todo] {
        var lists = ObserveTodos(repository: repository)().makeAsyncIterator()
        return await lists.next() ?? []
    }
}
