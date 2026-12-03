package com.example.todo.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The title rule in the domain, with no web or database around it. */
class TodoTitleTest {

    @Test
    void trimsSpacesAndNewlines() {
        assertThat(TodoTitle.normalize("  Buy milk\n")).isEqualTo("Buy milk");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\n\t "})
    void rejectsABlankTitle(String title) {
        assertThatThrownBy(() -> TodoTitle.normalize(title)).isInstanceOf(InvalidTitle.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"가", "😀"})
    void countsCodePoints(String letter) {
        assertThat(TodoTitle.normalize(letter.repeat(200))).isEqualTo(letter.repeat(200));
        assertThatThrownBy(() -> TodoTitle.normalize(letter.repeat(201))).isInstanceOf(InvalidTitle.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0x0085, 0x00A0, 0x3000})
    void trimsUnicodeWhitespace(int space) {
        String around = Character.toString(space);
        assertThat(TodoTitle.normalize(around + "Tea" + around)).isEqualTo("Tea");
    }

    @ParameterizedTest
    @ValueSource(ints = {0x001F, 0x200B})
    void keepsCharactersThatAreNotWhitespace(int other) {
        String around = Character.toString(other);
        assertThat(TodoTitle.normalize(around + "Tea" + around)).isEqualTo(around + "Tea" + around);
    }
}
