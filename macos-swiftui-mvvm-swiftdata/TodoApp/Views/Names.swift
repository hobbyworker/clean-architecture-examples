import Presentation

/// The words the screen shows. They live with the views: the view model only says what happened.
enum Names {
    static let title = "To-dos"
    static let newTodo = "New to-do"
    static let add = "Add"
    static let rename = "Rename"
    static let delete = "Delete"
    static let save = "Save"
    static let cancel = "Cancel"
    static let ok = "OK"
    static let sync = "Sync"
    static let markDone = "Mark as done"
    static let markNotDone = "Mark as not done"
    static let offline = "Not synced: the server cannot be reached. Changes stay on this device until it can."

    static func problem(_ problem: TodoListViewModel.Problem?) -> String {
        switch problem {
        case .invalidTitle: "Write a title of 1 to 200 characters."
        case .notFound: "This to-do no longer exists."
        case .failed, nil: "Something went wrong. Try again."
        }
    }
}
