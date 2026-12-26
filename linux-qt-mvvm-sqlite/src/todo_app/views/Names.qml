import QtQml

// The words the window shows. They live with the window: the view model only says what happened.
QtObject {
    readonly property string title: "To-dos"
    readonly property string newTodo: "New to-do"
    readonly property string add: "Add"
    readonly property string sync: "Sync"
    readonly property string rename: "Rename"
    readonly property string remove: "Delete"
    readonly property string save: "Save"
    readonly property string cancel: "Cancel"
    readonly property string ok: "OK"
    readonly property string markDone: "Mark as done"
    readonly property string markNotDone: "Mark as not done"
    readonly property string offline: "Not synced: the server cannot be reached. Changes stay on this device until it can."

    readonly property var problems: ({
        invalidTitle: "Write a title of 1 to 200 characters.",
        notFound: "This to-do no longer exists.",
        failed: "Something went wrong. Try again."
    })
}
