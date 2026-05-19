package cl.dsoto.model;

import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductResponseTest {

    @Test
    void mapsProductWithoutPricesOrThumbnails() {
        Product product = Product.builder()
                .sku("0101001")
                .name("test product")
                .description("public description")
                .category(Category.builder().name("category").build())
                .subcategory(Subcategory.builder().name("subcategory").build())
                .prices(null)
                .thumbnails(null)
                .build();

        ProductResponse response = ProductResponse.from(product);

        assertEquals("0101001", response.getSku());
        assertEquals("test product", response.getName());
        assertEquals("public description", response.getDescription());
        assertEquals("category", response.getCategory());
        assertEquals("subcategory", response.getSubcategory());
        assertNull(response.getPrice());
        assertNull(response.getThumbnail());
    }
}
