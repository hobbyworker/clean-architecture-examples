import Foundation
import Synchronization

/// A clock that moves one second forward on every reading, so every change is later than the one before.
public final class TestClock: Sendable {
    private let current: Mutex<Date>

    public init(start: Date = Date(timeIntervalSince1970: 1_800_000_000)) {
        current = Mutex(start)
    }

    public func now() -> Date {
        current.withLock { date in
            date += 1
            return date
        }
    }
}
