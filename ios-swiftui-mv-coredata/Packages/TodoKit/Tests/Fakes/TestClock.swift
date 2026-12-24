import Foundation
import Synchronization

/// A clock that moves one second forward on every reading, so every change is later than the one before.
/// With a `step` of zero it stands still, as a clock does for two changes within the same millisecond.
public final class TestClock: Sendable {
    private let current: Mutex<Date>
    private let step: TimeInterval

    public init(start: Date = Date(timeIntervalSince1970: 1_800_000_000), step: TimeInterval = 1) {
        current = Mutex(start)
        self.step = step
    }

    public func now() -> Date {
        current.withLock { date in
            date += step
            return date
        }
    }
}
