package com.example.todo.domain

/** Every error the use cases report. The data layer turns its own errors into these before they leave it. */
sealed class TodoError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** The title is empty after trimming, or longer than 200 code points. Nothing is saved. */
    class InvalidTitle : TodoError("The title must be 1 to 200 characters after trimming.")

    /** There is no to-do with that id. */
    class NotFound : TodoError("There is no to-do with that id.")

    /** The server could not be reached or refused the request. Local changes stay pending. */
    class SyncFailed(cause: Throwable? = null) : TodoError("The server could not be reached or refused the request.", cause)
}
