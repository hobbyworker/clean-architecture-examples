import Foundation
import Testing
import Domain
import DataLayer
import Fakes

/// Two devices meeting on a real server from this repository, over HTTP. Runs only when TODO_SERVER_URL
/// points at one (for example `mise run serve` in server-python-fastapi); skipped otherwise.
@Suite(.enabled(if: liveServerURL != nil, "Set TODO_SERVER_URL to a running server"))
struct LiveServerTests {
    @Test func twoDevicesMeetOnARealServer() async throws {
        let remote = URLSessionTodoRemoteDataSource(baseURL: try #require(liveServerURL))
        let clock = TestClock(start: Date())
        let phone = try Device(remote: remote, clock: clock)
        let tablet = try Device(remote: remote, clock: clock)

        let todo = try await phone.add(title: "Made on the phone")
        try await phone.sync()
        try await tablet.sync()
        #expect(await tablet.list().contains { $0.id == todo.id })

        try await tablet.rename(id: todo.id, title: "Renamed on the tablet")
        try await tablet.sync()
        try await phone.sync()
        #expect(await phone.list().first { $0.id == todo.id }?.title == "Renamed on the tablet")

        try await phone.delete(id: todo.id)
        try await phone.sync()
        try await tablet.sync()
        #expect(await tablet.list().contains { $0.id == todo.id } == false)
    }
}

private let liveServerURL = ProcessInfo.processInfo.environment["TODO_SERVER_URL"].flatMap(URL.init(string:))
