package cl.dsoto.ui.imports;

import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.services.ProductService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ThumbnailsImportViewTest {

    @Test
    void extractSkuUsesFlatFileNameBeforeUnderscore() {
        assertEquals("010203010605", ThumbnailsImportView.extractSku("010203010605_1.png"));
    }

    @Test
    void extractSkuUsesTopLevelFolder() {
        assertEquals("010203010605", ThumbnailsImportView.extractSku("010203010605/front.png"));
    }

    @Test
    void parseZipMatchesProductsBySku() throws Exception {
        ProductService productService = mock(ProductService.class);
        Product product = product("010203010605", "Alta Mug");
        when(productService.getProduct("010203010605")).thenReturn(Optional.of(product));

        List<ThumbnailsImportView.ThumbnailImportRow> rows = ThumbnailsImportView.parseZip(
                new ByteArrayInputStream(zip(
                        entry("010203010605_1.png", new byte[]{1, 2, 3}),
                        entry("010203010605/back.jpg", new byte[]{4, 5, 6})
                )),
                productService
        );

        assertEquals(2, rows.size());
        assertTrue(rows.get(0).isValid());
        assertTrue(rows.get(1).isValid());
        assertEquals("Alta Mug", rows.get(0).productName());
        assertArrayEquals(new byte[]{4, 5, 6}, rows.get(1).image());
    }

    @Test
    void parseZipMarksUnsupportedFilesAsInvalid() throws Exception {
        ProductService productService = mock(ProductService.class);

        List<ThumbnailsImportView.ThumbnailImportRow> rows = ThumbnailsImportView.parseZip(
                new ByteArrayInputStream(zip(entry("010203010605.txt", new byte[]{1}))),
                productService
        );

        assertEquals(1, rows.size());
        assertFalse(rows.getFirst().isValid());
        assertEquals("Unsupported file type", rows.getFirst().error());
    }

    @Test
    void parseZipMarksMissingProductsAsInvalid() throws Exception {
        ProductService productService = mock(ProductService.class);
        when(productService.getProduct("010203010605")).thenReturn(Optional.empty());

        List<ThumbnailsImportView.ThumbnailImportRow> rows = ThumbnailsImportView.parseZip(
                new ByteArrayInputStream(zip(entry("010203010605.png", new byte[]{1}))),
                productService
        );

        assertEquals(1, rows.size());
        assertFalse(rows.getFirst().isValid());
        assertEquals("No product found for SKU 010203010605", rows.getFirst().error());
    }

    @Test
    void parseZipCanMatchSkuInsideWrapperFolder() throws Exception {
        ProductService productService = mock(ProductService.class);
        Product product = product("010203010605", "Alta Mug");
        when(productService.getProduct("thumbnails")).thenReturn(Optional.empty());
        when(productService.getProduct("010203010605")).thenReturn(Optional.of(product));

        List<ThumbnailsImportView.ThumbnailImportRow> rows = ThumbnailsImportView.parseZip(
                new ByteArrayInputStream(zip(entry("thumbnails/010203010605_1.png", new byte[]{1}))),
                productService
        );

        assertEquals(1, rows.size());
        assertTrue(rows.getFirst().isValid());
        assertEquals("010203010605", rows.getFirst().sku());
    }

    @Test
    void parseZipIgnoresMacOsMetadata() throws Exception {
        ProductService productService = mock(ProductService.class);
        Product product = product("010203010605", "Alta Mug");
        when(productService.getProduct("010203010605")).thenReturn(Optional.of(product));

        List<ThumbnailsImportView.ThumbnailImportRow> rows = ThumbnailsImportView.parseZip(
                new ByteArrayInputStream(zip(
                        entry("__MACOSX/010203010605.png", new byte[]{0}),
                        entry("010203010605.png", new byte[]{1})
                )),
                productService
        );

        assertEquals(1, rows.size());
        assertTrue(rows.getFirst().isValid());
    }

    @Test
    void saveThumbnailsAppendsByDefault() throws Exception {
        ProductService productService = mock(ProductService.class);
        Product product = product("010203010605", "Alta Mug");
        product.getThumbnails().add(thumbnail("old", new byte[]{9}));
        ThumbnailsImportView view = view(productService);

        ThumbnailsImportView.ThumbnailImportRow row = validRow(product, "010203010605_1", new byte[]{1, 2, 3});

        ThumbnailsImportView.ThumbnailSaveSummary summary = view.saveThumbnails(List.of(row), false);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productService).saveProduct(captor.capture());
        assertEquals(1, summary.productsUpdated());
        assertEquals(1, summary.thumbnailsSaved());
        assertEquals(2, captor.getValue().getThumbnails().size());
        assertEquals("old", captor.getValue().getThumbnails().get(0).getName());
        assertEquals("010203010605_1", captor.getValue().getThumbnails().get(1).getName());
        assertTrue(captor.getValue().getThumbnails().get(0).getPrimaryImage());
        assertFalse(captor.getValue().getThumbnails().get(1).getPrimaryImage());
    }

    @Test
    void saveThumbnailsCanReplaceExistingThumbnails() throws Exception {
        ProductService productService = mock(ProductService.class);
        Product product = product("010203010605", "Alta Mug");
        product.getThumbnails().add(thumbnail("old", new byte[]{9}));
        ThumbnailsImportView view = view(productService);

        ThumbnailsImportView.ThumbnailImportRow row = validRow(product, "front", new byte[]{1, 2, 3});

        view.saveThumbnails(List.of(row), true);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productService).saveProduct(captor.capture());
        assertEquals(1, captor.getValue().getThumbnails().size());
        assertEquals("front", captor.getValue().getThumbnails().getFirst().getName());
        assertTrue(captor.getValue().getThumbnails().getFirst().getPrimaryImage());
    }

    @Test
    void saveMessageShowsSuccessfulImport() {
        ThumbnailsImportView.ThumbnailSaveSummary summary = new ThumbnailsImportView.ThumbnailSaveSummary(2, 4, 0);

        assertEquals("2 productos actualizados, 4 thumbnails guardados", ThumbnailsImportView.saveMessage(summary));
    }

    private ThumbnailsImportView.ThumbnailImportRow validRow(Product product, String name, byte[] image) {
        ThumbnailsImportView.ThumbnailImportRow row = new ThumbnailsImportView.ThumbnailImportRow(
                name + ".png",
                product.getSku(),
                name,
                product.getName(),
                image,
                product,
                false,
                ""
        );
        row.markValid();
        return row;
    }

    private Product product(String sku, String name) {
        return Product.builder()
                .sku(sku)
                .name(name)
                .thumbnails(new ArrayList<>())
                .build();
    }

    private Thumbnail thumbnail(String name, byte[] image) {
        return Thumbnail.builder()
                .name(name)
                .image(image)
                .primaryImage(true)
                .build();
    }

    private ThumbnailsImportView view(ProductService productService) throws Exception {
        ThumbnailsImportView view = new ThumbnailsImportView();
        Field field = ThumbnailsImportView.class.getDeclaredField("productService");
        field.setAccessible(true);
        field.set(view, productService);
        return view;
    }

    private ZipFileEntry entry(String name, byte[] content) {
        return new ZipFileEntry(name, content);
    }

    private byte[] zip(ZipFileEntry... entries) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (ZipFileEntry entry : entries) {
                zip.putNextEntry(new ZipEntry(entry.name()));
                zip.write(entry.content());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private record ZipFileEntry(String name, byte[] content) {
    }
}
