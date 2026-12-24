namespace TodoApp.Fakes;

/// <summary>
/// A clock that moves one second forward on every reading, so every change is later than the one before.
/// With a <see cref="Step"/> of zero it stands still, as a clock does for two changes within the same millisecond.
/// </summary>
public sealed class TestClock(DateTimeOffset start) : TimeProvider
{
    private long ticks = start.UtcTicks;

    public TestClock()
        : this(DateTimeOffset.FromUnixTimeSeconds(1_800_000_000))
    {
    }

    public TimeSpan Step { get; init; } = TimeSpan.FromSeconds(1);

    public override DateTimeOffset GetUtcNow() => new(Interlocked.Add(ref ticks, Step.Ticks), TimeSpan.Zero);
}
