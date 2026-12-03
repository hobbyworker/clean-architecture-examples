using TodoApp.Domain.Entities;

namespace TodoApp.Domain.Tests;

/// <summary>The title rule, with nothing around it.</summary>
public sealed class TodoTitleTests
{
    /// <summary>Unicode's White_Space property: the 25 characters every sample trims.</summary>
    private const string WhiteSpace =
        "\u0009\u000A\u000B\u000C\u000D\u0020\u0085\u00A0\u1680\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007"
        + "\u2008\u2009\u200A\u2028\u2029\u202F\u205F\u3000";

    [Fact]
    public void TrimsSpacesAndNewlines() => Assert.Equal("Buy milk", TodoTitle.Normalize("  Buy milk\n"));

    [Fact]
    public void TrimsEveryUnicodeWhiteSpace()
    {
        Assert.Equal(25, WhiteSpace.Length);
        Assert.Equal("a", TodoTitle.Normalize("\u0085a\u0085"));
        Assert.Equal("a", TodoTitle.Normalize(WhiteSpace + "a" + WhiteSpace));
    }

    [Fact]
    public void TrimsExactlyUnicodeWhiteSpace()
    {
        // Every character of the Basic Multilingual Plane, where all of White_Space is: only those 25 are trimmed.
        var trimmed = Enumerable.Range(0, 0x10000)
            .Where(code => !char.IsSurrogate((char)code) && TodoTitle.Normalize((char)code + "a") == "a");
        Assert.Equal(WhiteSpace, string.Concat(trimmed.Select(code => (char)code)));
    }

    [Theory]
    [InlineData("\u001Fa")]
    [InlineData("\u200Ba")]
    public void KeepsWhatIsNotWhiteSpace(string title) => Assert.Equal(title, TodoTitle.Normalize(title));

    [Fact]
    public void RejectsAnUnpairedSurrogate()
    {
        // Half of a pair is no code point: a server refuses the title, and with it the push of every later change.
        // The titles are made here: as theory data they would be written out as UTF-8, which has no half pairs.
        string[] titles = ["a\uD800", "\uDC00a", "a\uDC00\uD800b"];
        foreach (var title in titles)
        {
            var error = Assert.Throws<TodoException>(() => TodoTitle.Normalize(title));
            Assert.Equal(TodoError.InvalidTitle, error.Error);
        }
    }

    [Theory]
    [InlineData("")]
    [InlineData("   ")]
    [InlineData("\n\t ")]
    [InlineData(WhiteSpace)]
    public void RejectsABlankTitle(string title)
    {
        var error = Assert.Throws<TodoException>(() => TodoTitle.Normalize(title));
        Assert.Equal(TodoError.InvalidTitle, error.Error);
    }

    [Theory]
    [InlineData("가")]
    [InlineData("😀")]
    public void CountsCodePoints(string letter)
    {
        var longest = string.Concat(Enumerable.Repeat(letter, 200));
        Assert.Equal(longest, TodoTitle.Normalize(longest));
        var error = Assert.Throws<TodoException>(() => TodoTitle.Normalize(longest + letter));
        Assert.Equal(TodoError.InvalidTitle, error.Error);
    }

    [Fact]
    public void TwoHundredEmojiPassThoughTheyAreFourHundredChars()
    {
        var emoji = string.Concat(Enumerable.Repeat("😀", 200));
        Assert.Equal(400, emoji.Length);
        Assert.Equal(emoji, TodoTitle.Normalize(emoji));
    }
}
