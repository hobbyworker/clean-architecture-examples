import Foundation
import Domain

/// `TodoRemoteDataSource` over HTTP with `URLSession`.
public struct URLSessionTodoRemoteDataSource: TodoRemoteDataSource {
    private let baseURL: URL
    private let session: URLSession

    public init(baseURL: URL, session: URLSession = .shared) {
        self.baseURL = baseURL
        self.session = session
    }

    public func push(_ todos: [Todo]) async throws -> RemoteChanges {
        var request = URLRequest(url: baseURL.appending(path: "todos/changes"))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try JSONEncoder().encode(PushDTO(changes: todos.map(TodoMapper.dto(from:))))
        return try await send(request)
    }

    public func changes(since revision: Int) async throws -> RemoteChanges {
        let url = baseURL.appending(path: "todos/changes").appending(queryItems: [URLQueryItem(name: "since", value: String(revision))])
        return try await send(URLRequest(url: url))
    }

    private func send(_ request: URLRequest) async throws -> RemoteChanges {
        let (data, response) = try await session.data(for: request)
        guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw TodoError.syncFailed }
        let body = try JSONDecoder().decode(ChangesDTO.self, from: data)
        return RemoteChanges(todos: try body.changes.map(TodoMapper.todo(from:)), latestRevision: body.latestRevision)
    }
}
