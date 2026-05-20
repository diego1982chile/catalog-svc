package cl.dsoto.data.entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SubcategoryTest {

    @Test
    void builderKeepsActiveDefaultTrue() {
        Subcategory subcategory = Subcategory.builder()
                .name("accessories")
                .build();

        assertTrue(subcategory.isActive());
    }
}
