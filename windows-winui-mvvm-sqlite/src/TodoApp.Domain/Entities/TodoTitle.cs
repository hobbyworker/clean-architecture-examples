using System.Buffers;
using System.Text;

namespace TodoApp.Domain.Entities;

/// <summary>
/// The title rule: leading and trailing white space removed, then 1–200 Unicode code points. White space is Unicode's
/// White_Space property, 25 characters, newlines included: exactly what <see cref="char.IsWhiteSpace(char)"/> and so
/// <see cref="string.Trim()"/> know.
/// </summary>
public static class TodoTitle
{
    public const int MaxLength = 200;

    /// <exception cref="TodoException"><see cref="TodoError.InvalidTitle"/> when the title breaks the rule.</exception>
    public static string Normalize(string title)
    {
        var trimmed = title.Trim();
        if (trimmed.Length == 0 || CodePoints(trimmed) is not (> 0 and <= MaxLength))
        {
            throw new TodoException(TodoError.InvalidTitle);
        }
        return trimmed;
    }

    /// <summary>
    /// The code points of the text, not its UTF-16 chars: an emoji is one code point but two chars. A C# string can
    /// hold half of a pair (an unpaired surrogate), which is no code point at all: that counts as -1, so the title is
    /// refused here rather than by the server, where a change it never accepts would block every later push.
    /// </summary>
    private static int CodePoints(ReadOnlySpan<char> text)
    {
        var count = 0;
        while (!text.IsEmpty)
        {
            if (Rune.DecodeFromUtf16(text, out _, out var length) != OperationStatus.Done)
            {
                return -1;
            }
            text = text[length..];
            count++;
        }
        return count;
    }
}
