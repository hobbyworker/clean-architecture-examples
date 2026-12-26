"""The words the window shows. They live with the window: the view model only says what happened."""

from todo_app.presentation import TodoProblem

TITLE = "To-dos"
NEW_TODO = "New to-do"
ADD = "Add"
SYNC = "Sync"
RENAME = "Rename"
DELETE = "Delete"
SAVE = "Save"
CANCEL = "Cancel"
OK = "OK"
MARK_DONE = "Mark as done"
MARK_NOT_DONE = "Mark as not done"
OFFLINE = "Not synced: the server cannot be reached. Changes stay on this device until it can."

PROBLEMS = {
    TodoProblem.INVALID_TITLE: "Write a title of 1 to 200 characters.",
    TodoProblem.NOT_FOUND: "This to-do no longer exists.",
    TodoProblem.FAILED: "Something went wrong. Try again.",
}
