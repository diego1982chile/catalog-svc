package cl.dsoto.data.entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryTest {

    @Test
    void builderKeepsActiveDefault() {
        Category category = Category.builder()
                .name("coffee")
                .build();

        assertTrue(category.isActive());
    }
}
