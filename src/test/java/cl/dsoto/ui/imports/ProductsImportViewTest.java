package cl.dsoto.ui.imports;

import cl.dsoto.model.ProductImportDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductsImportViewTest {

    @Test
    void parseCsvLineSupportsQuotedCommas() {
        List<String> values = ProductsImportView.parseCsvLine("coffee,mugs,EXT-1,Cup,\"Ceramic, black\",12990");

        assertEquals(List.of("coffee", "mugs", "EXT-1", "Cup", "Ceramic, black", "12990"), values);
    }

    @Test
    void parseCsvLineSupportsEscapedQuotes() {
        List<String> values = ProductsImportView.parseCsvLine("coffee,mugs,EXT-1,Cup,\"12\"\" cup\",12990");

        assertEquals("12\" cup", values.get(4));
    }

    @Test
    void parseImportLineBuildsValidDtoFromQuotedDescription() {
        ProductImportDTO dto = ProductsImportView.parseImportLine("coffee,mugs,EXT-1,Cup,\"Ceramic, black\",12990");

        assertEquals("coffee", dto.getCategory());
        assertEquals("mugs", dto.getSubcategory());
        assertEquals("EXT-1", dto.getSku());
        assertEquals("Cup", dto.getName());
        assertEquals("Ceramic, black", dto.getDescription());
        assertEquals(BigDecimal.valueOf(12990), dto.getPrice());
    }

    @Test
    void validateImportRejectsMissingRequiredFields() {
        ProductImportDTO dto = ProductImportDTO.builder()
                .category("coffee")
                .subcategory("mugs")
                .name("")
                .description("Ceramic cup")
                .price(BigDecimal.TEN)
                .build();

        ProductsImportView.validateImport(dto, new HashSet<>());

        assertFalse(dto.isValid());
        assertEquals("Name is required", dto.getError());
    }

    @Test
    void validateImportRejectsNonPositivePrice() {
        ProductImportDTO dto = ProductImportDTO.builder()
                .category("coffee")
                .subcategory("mugs")
                .name("Cup")
                .description("Ceramic cup")
                .price(BigDecimal.ZERO)
                .build();

        ProductsImportView.validateImport(dto, new HashSet<>());

        assertFalse(dto.isValid());
        assertEquals("Price must be greater than zero", dto.getError());
    }

    @Test
    void validateImportRejectsDuplicatesWithinFile() {
        Set<String> seenProducts = new HashSet<>();
        ProductImportDTO first = ProductImportDTO.builder()
                .category("Coffee")
                .subcategory("Mugs")
                .name("Cup")
                .description("Ceramic cup")
                .price(BigDecimal.TEN)
                .build();
        ProductImportDTO second = ProductImportDTO.builder()
                .category("coffee")
                .subcategory("mugs")
                .name("cup")
                .description("Other description")
                .price(BigDecimal.TEN)
                .build();

        ProductsImportView.validateImport(first, seenProducts);
        ProductsImportView.validateImport(second, seenProducts);

        assertTrue(first.isValid());
        assertFalse(second.isValid());
        assertEquals("Duplicated product in file", second.getError());
    }

    @Test
    void parseImportLineRejectsIncompleteRows() {
        ProductImportDTO dto = ProductsImportView.parseImportLine("coffee,mugs,EXT-1");

        assertFalse(dto.isValid());
        assertEquals("La fila debe contener category, subcategory, external sku, name, description y price", dto.getError());
    }
}
