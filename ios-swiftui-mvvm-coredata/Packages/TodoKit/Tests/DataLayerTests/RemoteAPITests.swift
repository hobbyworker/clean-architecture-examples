import Foundation
import Testing
import Domain
@testable import DataLayer

/// The HTTP side: the JSON the app sends matches spec/openapi.yaml, and the requests go where they should.
/// `StubURLProtocol` answers instead of a server, so these tests need no network.
@Suite(.serialized)
struct RemoteAPITests {
    let todo = Todo(
        id: UUID(uuidString: "0B9C7E3A-2D4F-4B1C-9E8A-7F6D5C4B3A21")!,
        title: "Buy milk",
        isDone: false,
        updatedAt: try! Date.ISO8601FormatStyle(includingFractionalSeconds: true).parse("2026-12-03T10:15:30.123Z"),
        deleted: false
    )

    @Test func aTodoIsSentInTheAPIForm() throws {
        let json = try JSONSerialization.jsonObject(with: JSONEncoder().encode(PushDTO(changes: [TodoMapper.dto(from: todo)])))
        let change = try #require(((json as? [String: Any])?["changes"] as? [[String: Any]])?.first)

        #expect(change["id"] as? String == "0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21")
        #expect(change["updatedAt"] as? String == "2026-12-03T10:15:30.123Z")
        #expect(change["revision"] == nil)
        #expect(Set(change.keys) == ["id", "title", "isDone", "updatedAt", "deleted"])
    }

    @Test func pushPostsTheChangesAndReadsTheAnswer() async throws {
        let remote = URLSessionTodoRemoteDataSource(baseURL: URL(string: "http://server.test")!, session: StubURLProtocol.session)
        StubURLProtocol.answer = (200, #"{"changes":[{"id":"0b9c7e3a-2d4f-4b1c-9e8a-7f6d5c4b3a21","title":"Buy milk","isDone":false,"updatedAt":"2026-12-03T10:15:30.123Z","deleted":false,"revision":7}],"latestRevision":7}"#)

        let changes = try await remote.push([todo])

        let request = try #require(StubURLProtocol.lastRequest)
        #expect(request.httpMethod == "POST")
        #expect(request.url?.absoluteString == "http://server.test/todos/changes")
        #expect(changes == RemoteChanges(todos: [todo], latestRevision: 7))
    }

    @Test func changesAsksForTheChangesAfterTheCursor() async throws {
        let remote = URLSessionTodoRemoteDataSource(baseURL: URL(string: "http://server.test")!, session: StubURLProtocol.session)
        StubURLProtocol.answer = (200, #"{"changes":[],"latestRevision":3}"#)

        let changes = try await remote.changes(since: 3)

        #expect(StubURLProtocol.lastRequest?.url?.absoluteString == "http://server.test/todos/changes?since=3")
        #expect(changes == RemoteChanges(todos: [], latestRevision: 3))
    }

    @Test func anErrorAnswerIsASyncFailure() async throws {
        let remote = URLSessionTodoRemoteDataSource(baseURL: URL(string: "http://server.test")!, session: StubURLProtocol.session)
        StubURLProtocol.answer = (400, #"{"error":{"code":"invalid_request","message":"bad"}}"#)

        await #expect(throws: TodoError.syncFailed) { try await remote.changes(since: 0) }
    }
}

/// Answers every request with `answer` and remembers the request. The suite runs its tests one at a time.
final class StubURLProtocol: URLProtocol {
    nonisolated(unsafe) static var answer: (status: Int, body: String) = (200, "{}")
    nonisolated(unsafe) static var lastRequest: URLRequest?

    static let session: URLSession = {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [StubURLProtocol.self]
        return URLSession(configuration: configuration)
    }()

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }

    override func startLoading() {
        Self.lastRequest = request
        let response = HTTPURLResponse(url: request.url!, statusCode: Self.answer.status, httpVersion: nil, headerFields: nil)!
        client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: Data(Self.answer.body.utf8))
        client?.urlProtocolDidFinishLoading(self)
    }

    override func stopLoading() {}
}
