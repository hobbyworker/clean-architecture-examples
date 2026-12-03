import Foundation
import Domain
import DataLayer
import Presentation

/// The composition root: the only file that imports Domain and DataLayer, and the only place that knows
/// which store and which server are behind the screen. It also hands the domain its clock and new ids.
@MainActor
final class AppContainer {
    let todoListViewModel: TodoListViewModel

    init(local: any TodoLocalDataSource, serverURL: URL) {
        let repository = OfflineFirstTodoRepository(local: local, remote: URLSessionTodoRemoteDataSource(baseURL: serverURL))
        let now: @Sendable () -> Date = { Date() }
        todoListViewModel = TodoListViewModel(
            observeTodos: ObserveTodos(repository: repository),
            addTodo: AddTodo(repository: repository, now: now, newID: { UUID() }),
            renameTodo: RenameTodo(repository: repository, now: now),
            setTodoDone: SetTodoDone(repository: repository, now: now),
            deleteTodo: DeleteTodo(repository: repository, now: now),
            syncTodos: SyncTodos(repository: repository)
        )
    }

    /// The app as it runs: the store in Application Support; the server from the environment variable
    /// `TODO_SERVER_URL` (set it in the scheme, or with `SIMCTL_CHILD_TODO_SERVER_URL` for `simctl launch`),
    /// else from the Info.plist key `TodoServerURL`.
    static func live() -> AppContainer {
        let address = ProcessInfo.processInfo.environment["TODO_SERVER_URL"]
            ?? Bundle.main.object(forInfoDictionaryKey: "TodoServerURL") as? String
            ?? "http://127.0.0.1:8000"
        guard let serverURL = URL(string: address) else { fatalError("TodoServerURL is not a URL: \(address)") }
        do {
            let folder = URL.applicationSupportDirectory
            try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            let local = try CoreDataTodoLocalDataSource(storeURL: folder.appending(path: "Todo.sqlite"))
            return AppContainer(local: local, serverURL: serverURL)
        } catch {
            // A sample stops here; a real app would explain the problem and offer to start over.
            fatalError("Cannot open the to-do store: \(error)")
        }
    }
}
