import Testing
import Domain

/// The title rule, with nothing around it.
struct TodoTitleTests {
    @Test func trimsSpacesAndNewlines() throws {
        #expect(try TodoTitle.normalize("  Buy milk\n") == "Buy milk")
    }

    @Test func trimsUnicodeWhiteSpaceOnly() throws {
        // White_Space holds NEXT LINE (U+0085), the no-break space and the ideographic space...
        #expect(try TodoTitle.normalize("\u{85}\u{A0}Buy milk\u{3000}") == "Buy milk")
        // ...but not the information separators (U+001C–U+001F) or the zero width space (U+200B).
        #expect(try TodoTitle.normalize("\u{1F}Buy milk\u{200B}") == "\u{1F}Buy milk\u{200B}")
    }

    @Test(arguments: ["", "   ", "\n\t ", "\u{85}\u{3000}"])
    func rejectsABlankTitle(_ title: String) {
        #expect(throws: TodoError.invalidTitle) { try TodoTitle.normalize(title) }
    }

    @Test(arguments: ["가", "😀"])
    func countsCodePoints(_ letter: String) throws {
        let longest = String(repeating: letter, count: 200)
        #expect(try TodoTitle.normalize(longest) == longest)
        #expect(throws: TodoError.invalidTitle) { try TodoTitle.normalize(longest + letter) }
    }
}
