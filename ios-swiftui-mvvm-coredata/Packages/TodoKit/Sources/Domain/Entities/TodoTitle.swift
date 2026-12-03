/// The title rule: leading and trailing whitespace removed, then 1–200 Unicode code points.
///
/// Whitespace is the Unicode White_Space property: 25 code points, newlines included. Foundation's
/// `.whitespacesAndNewlines` also holds U+200B, so the rule asks each scalar's property instead.
public enum TodoTitle {
    public static let maxLength = 200

    public static func normalize(_ title: String) throws(TodoError) -> String {
        let scalars = title.unicodeScalars
        guard let first = scalars.firstIndex(where: { !$0.properties.isWhitespace }),
              let last = scalars.lastIndex(where: { !$0.properties.isWhitespace })
        else { throw .invalidTitle }
        let trimmed = String(String.UnicodeScalarView(scalars[first...last]))
        // Count code points (unicodeScalars), not Swift Characters, so every sample counts the same way.
        guard trimmed.unicodeScalars.count <= maxLength else { throw .invalidTitle }
        return trimmed
    }
}
