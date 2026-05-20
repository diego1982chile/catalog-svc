package cl.dsoto.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseInitializerTest {

    @Test
    void returnsLastTwoWords() {
        assertEquals("red mug", DatabaseInitializer.getLastTwoWords("big red mug"));
    }

    @Test
    void returnsSingleWordWhenOnlyOneExists() {
        assertEquals("mug", DatabaseInitializer.getLastTwoWords("mug"));
    }

    @Test
    void returnsEmptyStringForBlankInput() {
        assertEquals("", DatabaseInitializer.getLastTwoWords(""));
    }
}
