/// Every error the use cases report. The data layer turns its own errors into these before they leave it.
public enum TodoError: Error, Equatable, Sendable {
    /// The title is empty after trimming, or longer than 200 code points. Nothing is saved.
    case invalidTitle
    /// There is no to-do with that id.
    case notFound
    /// The server could not be reached or refused the request. Local changes stay pending.
    case syncFailed
}
