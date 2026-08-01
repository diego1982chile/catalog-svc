package cl.dsoto.ui.imports;

import cl.dsoto.data.entities.Product;
import cl.dsoto.model.ProductImportDTO;
import cl.dsoto.services.ProductService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    void parseImportLineSupportsSemicolonDelimiter() {
        ProductImportDTO dto = ProductsImportView.parseImportLine("coffee;mugs;EXT-1;Cup;Ceramic cup;12990");

        assertEquals("coffee", dto.getCategory());
        assertEquals("mugs", dto.getSubcategory());
        assertEquals("EXT-1", dto.getSku());
        assertEquals("Cup", dto.getName());
        assertEquals("Ceramic cup", dto.getDescription());
        assertEquals(new BigDecimal("12990"), dto.getPrice());
    }

    @Test
    void parseImportRowsUsesHeaderColumnOrder() {
        List<ProductImportDTO> rows = ProductsImportView.parseImportRows(List.of(
                "name;price;description;external sku;subcategory;category",
                "Cup;$12.990;Ceramic cup;EXT-1;mugs;coffee"
        ));

        assertEquals(1, rows.size());
        ProductImportDTO dto = rows.getFirst();
        assertTrue(dto.isValid());
        assertEquals("coffee", dto.getCategory());
        assertEquals("mugs", dto.getSubcategory());
        assertEquals("EXT-1", dto.getSku());
        assertEquals("Cup", dto.getName());
        assertEquals("Ceramic cup", dto.getDescription());
        assertEquals(new BigDecimal("12990"), dto.getPrice());
    }

    @Test
    void parseImportRowsRejectsHeaderMissingRequiredColumns() {
        List<ProductImportDTO> rows = ProductsImportView.parseImportRows(List.of(
                "category,name,price",
                "coffee,Cup,12990"
        ));

        assertEquals(1, rows.size());
        assertFalse(rows.getFirst().isValid());
        assertEquals("Header must include category, subcategory, sku, name, description and price", rows.getFirst().getError());
    }

    @Test
    void parsePriceSupportsChileanDecimalFormat() {
        assertEquals(new BigDecimal("12990.5"), ProductsImportView.parsePrice("$12.990,50"));
    }

    @Test
    void templateCsvContainsRequiredHeaders() {
        String template = ProductsImportView.templateCsv();

        assertTrue(template.startsWith("category;subcategory;external sku;name;description;price"));
        assertTrue(template.contains("EXT-001"));
    }

    @Test
    void saveMessageShowsPartialFailures() {
        ProductsImportView.SaveSummary summary = new ProductsImportView.SaveSummary(2, 1);

        assertEquals("2 productos guardados, 1 fallaron", ProductsImportView.saveMessage(summary));
    }

    @Test
    void saveMessageShowsSuccess() {
        ProductsImportView.SaveSummary summary = new ProductsImportView.SaveSummary(2, 0);

        assertEquals("2 productos guardados exitosamente", ProductsImportView.saveMessage(summary));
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

    @Test
    void saveProductsReturnsSuccessSummary() throws Exception {
        ProductService productService = mock(ProductService.class);
        ProductImportDTO dto = validImport("Cup");
        Product product = Product.builder().name("Cup").build();

        when(productService.map(dto)).thenReturn(product);
        when(productService.saveProduct(product)).thenReturn(product);

        ProductsImportView view = view(productService);

        ProductsImportView.SaveSummary summary = view.saveProducts(List.of(dto));

        assertEquals(1, summary.successes());
        assertEquals(0, summary.failures());
        assertTrue(dto.isValid());
        verify(productService).saveProduct(product);
    }

    @Test
    void saveProductsMarksFailedRowsWithError() throws Exception {
        ProductService productService = mock(ProductService.class);
        ProductImportDTO dto = validImport("Cup");

        when(productService.map(dto)).thenThrow(new RuntimeException("category not found"));

        ProductsImportView view = view(productService);

        ProductsImportView.SaveSummary summary = view.saveProducts(List.of(dto));

        assertEquals(0, summary.successes());
        assertEquals(1, summary.failures());
        assertFalse(dto.isValid());
        assertEquals("Save failed: category not found", dto.getError());
    }

    private ProductImportDTO validImport(String name) {
        ProductImportDTO dto = ProductImportDTO.builder()
                .category("coffee")
                .subcategory("mugs")
                .name(name)
                .description("Ceramic cup")
                .price(BigDecimal.TEN)
                .build();
        dto.markValid();
        return dto;
    }

    private ProductsImportView view(ProductService productService) throws Exception {
        ProductsImportView view = new ProductsImportView();
        Field field = ProductsImportView.class.getDeclaredField("productService");
        field.setAccessible(true);
        field.set(view, productService);
        return view;
    }
}
