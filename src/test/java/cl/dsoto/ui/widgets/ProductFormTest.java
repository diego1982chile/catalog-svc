package cl.dsoto.ui.widgets;

import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.services.CategoryService;
import cl.dsoto.services.EventBusService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import com.vaadin.flow.component.upload.receivers.MultiFileMemoryBuffer;
import com.vaadin.flow.data.provider.ListDataProvider;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

class ProductFormTest {

    @Test
    void setSelectedProductCopiesExistingProductState() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        ProductForm form = form(productService, List.of(category), List.of(subcategory));

        Product product = product("0101001", "Keyboard", "Mechanical keyboard", category, subcategory);
        product.getPrices().add(price(1000, 100, 1100, true));
        product.getThumbnails().add(thumbnail("Keyboard_1", new byte[] {1, 2, 3}));

        form.createForm(product);
        form.setSelectedProduct(product);

        assertEquals("0101001", form.sku.getValue());
        assertEquals("Keyboard", form.name.getValue());
        assertEquals("Mechanical keyboard", form.description.getValue());
        assertSame(category, form.category.getValue());
        assertSame(subcategory, form.subcategory.getValue());
        assertEquals(1, items(form.prices).size());
        assertEquals(1, ((Product) getField(form, "selectedProduct")).getThumbnails().size());
    }

    @Test
    void setSelectedProductClearsNewProductState() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        ProductForm form = form(productService, List.of(category), List.of(subcategory));

        form.createForm(emptyProduct());
        form.setSelectedProduct(emptyProduct());

        assertEquals("", form.sku.getValue());
        assertEquals("", form.name.getValue());
        assertEquals("", form.description.getValue());
        assertNull(form.category.getValue());
        assertNull(form.subcategory.getValue());
        assertTrue(items(form.prices).isEmpty());
        assertTrue(((Product) getField(form, "selectedProduct")).getThumbnails().isEmpty());
    }

    @Test
    void saveProductPersistsAndClearsForm() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        EventBusService eventBusService = mock(EventBusService.class);
        ProductForm form = spy(form(productService, List.of(category), List.of(subcategory)));
        setField(form, "eventBusService", eventBusService);
        doNothing().when(form).showInfoNotification(anyString());
        doNothing().when(form).showErrorNotification(anyString());

        Product created = emptyProduct();
        when(productService.createProduct()).thenReturn(created);
        when(productService.saveProduct(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product product = emptyProduct();
        form.createForm(product);
        form.sku.setValue("0101001");
        form.name.setValue("Keyboard");
        form.description.setValue("Mechanical keyboard");
        form.category.setValue(category);
        form.subcategory.setValue(subcategory);
        form.prices.setItems(List.of(price(1000, 100, 1100, true)));
        product.getThumbnails().add(thumbnail("Keyboard_1", new byte[] {1, 2, 3}));

        form.saveProduct();

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productService).saveProduct(productCaptor.capture());
        verify(productService).createProduct();
        verify(eventBusService).publishProductSaved(productCaptor.getValue());

        Product saved = productCaptor.getValue();
        assertEquals("0101001", saved.getSku());
        assertEquals("Keyboard", saved.getName());
        assertEquals(1, saved.getPrices().size());
        assertEquals(1, saved.getThumbnails().size());
        assertTrue(saved.getThumbnails().getFirst().getPrimaryImage());
        assertEquals("", form.sku.getValue());
        assertEquals("", form.name.getValue());
        assertTrue(items(form.prices).isEmpty());
        Product reset = (Product) getField(form, "selectedProduct");
        assertTrue(reset.getPrices().isEmpty());
        assertTrue(reset.getThumbnails().isEmpty());
    }

    @Test
    void addThumbnailAppendsThumbnailToSelectedProduct() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        ProductForm form = form(productService, List.of(category), List.of(subcategory));

        Product product = product("0101001", "Keyboard", "Mechanical keyboard", category, subcategory);
        form.createForm(product);

        MultiFileMemoryBuffer buffer = new MultiFileMemoryBuffer();
        try (OutputStream outputStream = buffer.receiveUpload("Keyboard_1.png", "image/png")) {
            outputStream.write(new byte[] {9, 8, 7});
        }

        invoke(form, "addThumbnail", new Class<?>[] {MultiFileMemoryBuffer.class, String.class}, buffer, "Keyboard_1.png");

        Product selectedProduct = (Product) getField(form, "selectedProduct");
        assertEquals(1, selectedProduct.getThumbnails().size());
        assertEquals("Keyboard_1", selectedProduct.getThumbnails().getFirst().getName());
        assertTrue(selectedProduct.getThumbnails().getFirst().getPrimaryImage());
    }

    @Test
    void markPrimaryThumbnailKeepsOnlyOnePrimary() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        ProductForm form = form(productService, List.of(category), List.of(subcategory));

        Product product = product("0101001", "Keyboard", "Mechanical keyboard", category, subcategory);
        Thumbnail first = thumbnail("front", new byte[] {1});
        first.setPrimaryImage(true);
        Thumbnail second = thumbnail("back", new byte[] {2});
        product.getThumbnails().add(first);
        product.getThumbnails().add(second);
        form.createForm(product);

        invoke(form, "setPrimaryThumbnail", new Class<?>[] {Thumbnail.class}, second);

        assertFalse(first.getPrimaryImage());
        assertTrue(second.getPrimaryImage());
    }

    @Test
    void deletePrimaryThumbnailPromotesNextThumbnail() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        ProductForm form = form(productService, List.of(category), List.of(subcategory));

        Product product = product("0101001", "Keyboard", "Mechanical keyboard", category, subcategory);
        Thumbnail first = thumbnail("front", new byte[] {1});
        first.setPrimaryImage(true);
        Thumbnail second = thumbnail("back", new byte[] {2});
        product.getThumbnails().add(first);
        product.getThumbnails().add(second);
        form.createForm(product);

        invoke(form, "deleteThumbnail", new Class<?>[] {Thumbnail.class}, first);

        assertEquals(1, product.getThumbnails().size());
        assertTrue(second.getPrimaryImage());
    }

    @Test
    void cancelProductRestoresBackupProduct() throws Exception {
        Category category = category(1L, "peripherals");
        Subcategory subcategory = subcategory(2L, "keyboards");
        ProductService productService = mock(ProductService.class);
        ProductForm form = form(productService, List.of(category), List.of(subcategory));

        Product original = product("0101001", "Keyboard", "Mechanical keyboard", category, subcategory);
        form.createForm(original);
        form.setSelectedProduct(original);

        Product edited = product("0101001", "Keyboard Pro", "Updated", category, subcategory);
        setField(form, "selectedProduct", edited);

        form.cancelProduct();

        Product restored = (Product) getField(form, "selectedProduct");
        assertNotSame(edited, restored);
        assertEquals(original.getSku(), restored.getSku());
        assertEquals(original.getName(), restored.getName());
        assertEquals(original.getDescription(), restored.getDescription());
    }

    private ProductForm form(ProductService productService, List<Category> categories, List<Subcategory> subcategories) throws Exception {
        ProductForm form = new ProductForm();
        setField(form, "productService", productService);
        setField(form, "categoryService", categoryService(categories));
        setField(form, "subcategoryService", subcategoryService(subcategories));
        setField(form, "eventBusService", mock(EventBusService.class));
        return form;
    }

    private CategoryService categoryService(List<Category> categories) {
        CategoryService service = mock(CategoryService.class);
        when(service.getAllCategories()).thenReturn(categories);
        return service;
    }

    private SubcategoryService subcategoryService(List<Subcategory> subcategories) {
        SubcategoryService service = mock(SubcategoryService.class);
        when(service.getAllSubcategories()).thenReturn(subcategories);
        return service;
    }

    private Product emptyProduct() {
        return Product.builder()
                .prices(new ArrayList<>())
                .thumbnails(new ArrayList<>())
                .build();
    }

    private Product product(String sku, String name, String description, Category category, Subcategory subcategory) {
        return Product.builder()
                .sku(sku)
                .name(name)
                .description(description)
                .category(category)
                .subcategory(subcategory)
                .prices(new ArrayList<>())
                .thumbnails(new ArrayList<>())
                .build();
    }

    private Category category(Long id, String name) {
        return Category.builder()
                .id(id)
                .name(name)
                .build();
    }

    private Subcategory subcategory(Long id, String name) {
        return Subcategory.builder()
                .id(id)
                .name(name)
                .build();
    }

    private Price price(double subtotal, double tax, double total, boolean valid) {
        return Price.builder()
                .subtotal(BigDecimal.valueOf(subtotal))
                .tax(BigDecimal.valueOf(tax))
                .total(BigDecimal.valueOf(total))
                .valid(valid)
                .build();
    }

    private Thumbnail thumbnail(String name, byte[] image) {
        return Thumbnail.builder()
                .name(name)
                .image(image)
                .build();
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> items(Object grid) throws Exception {
        return new ArrayList<>(((ListDataProvider<T>) grid.getClass().getMethod("getDataProvider").invoke(grid)).getItems());
    }

    private void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = findField(target.getClass(), fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private Object getField(Object target, String fieldName) throws Exception {
        Field field = findField(target.getClass(), fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    private Field findField(Class<?> type, String fieldName) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    private void invoke(Object target, String methodName, Class<?>[] types, Object... args) throws Exception {
        Method method = target.getClass().getDeclaredMethod(methodName, types);
        method.setAccessible(true);
        method.invoke(target, args);
    }
}
