package cl.dsoto.resources;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.model.PageRequest;
import cl.dsoto.model.PageResponse;
import cl.dsoto.model.ProductResponse;
import cl.dsoto.services.ProductService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductResourceTest {

    @Test
    void searchProductsReturnsPublicProductResponse() {
        ProductResource resource = new ProductResource();
        resource.productService = mock(ProductService.class);

        Product product = Product.builder()
                .sku("0101001")
                .name("keyboard")
                .description("mechanical keyboard")
                .active(true)
                .category(Category.builder().name("peripherals").build())
                .subcategory(Subcategory.builder().name("keyboards").build())
                .prices(List.of(Price.builder()
                        .total(BigDecimal.valueOf(19990))
                        .valid(true)
                        .build()))
                .build();

        when(resource.productService.getProductsPaginated(
                org.mockito.ArgumentMatchers.any(ProductFilter.class), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(product)));

        Response response = resource.searchProducts(PageRequest.builder()
                .page(0)
                .fetchSize(10)
                .filter("key")
                .build());

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        PageResponse pageResponse = assertInstanceOf(PageResponse.class, response.getEntity());
        assertEquals(1, pageResponse.getTotalResults());
        assertEquals(1, pageResponse.getLimit());

        ProductResponse productResponse = assertInstanceOf(ProductResponse.class, pageResponse.getItems().getFirst());
        assertEquals("0101001", productResponse.getSku());
        assertEquals("keyboard", productResponse.getName());
        assertEquals("peripherals", productResponse.getCategory());
        assertEquals("keyboards", productResponse.getSubcategory());
        assertEquals(BigDecimal.valueOf(19990), productResponse.getPrice());
        assertNull(productResponse.getThumbnail());
    }

    @Test
    void searchProductsUsesActivePublicFilterAndNormalizesPagination() {
        ProductResource resource = new ProductResource();
        resource.productService = mock(ProductService.class);

        when(resource.productService.getProductsPaginated(
                org.mockito.ArgumentMatchers.any(ProductFilter.class), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(List.of()));

        resource.searchProducts(PageRequest.builder()
                .page(-1)
                .fetchSize(0)
                .filter("mouse")
                .build());

        ArgumentCaptor<ProductFilter> filterCaptor = ArgumentCaptor.forClass(ProductFilter.class);
        verify(resource.productService).getProductsPaginated(filterCaptor.capture(), org.mockito.ArgumentMatchers.eq(0),
                org.mockito.ArgumentMatchers.eq(20));

        ProductFilter filter = filterCaptor.getValue();
        assertEquals("mouse", filter.getName());
        assertEquals(Boolean.TRUE, filter.getActive());
    }

    @Test
    void searchProductsRejectsMissingRequest() {
        ProductResource resource = new ProductResource();
        resource.productService = mock(ProductService.class);

        Response response = resource.searchProducts(null);

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());
    }

    @Test
    void searchProductsReturnsServerErrorWhenServiceFails() {
        ProductResource resource = new ProductResource();
        resource.productService = mock(ProductService.class);

        when(resource.productService.getProductsPaginated(
                org.mockito.ArgumentMatchers.any(ProductFilter.class), anyInt(), anyInt()))
                .thenThrow(new RuntimeException("database unavailable"));

        Response response = resource.searchProducts(PageRequest.builder()
                .page(0)
                .fetchSize(10)
                .build());

        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), response.getStatus());
    }
}
