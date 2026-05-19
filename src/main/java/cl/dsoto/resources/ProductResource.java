package cl.dsoto.resources;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.model.PageRequest;
import cl.dsoto.model.PageResponse;
import cl.dsoto.model.ProductResponse;
import cl.dsoto.services.ProductService;
import io.quarkus.logging.Log;
import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;

/**
 * Created by des01c7 on 12-12-19.
 */
@RequestScoped
@Produces(APPLICATION_JSON)
@Path("products")
@PermitAll()
public class ProductResource {

    @Inject
    ProductService productService;

    @GET
    public Response getProducts(@QueryParam("page") Integer page,
                                @QueryParam("size") Integer size,
                                @QueryParam("filter") String filter) {
        try {
            Page<Product> results = productService.getProductsPaginated(publicFilter(filter),
                    normalizePage(page), normalizeSize(size));

            return Response.ok(toPageResponse(results)).build();
        }
        catch (Exception e) {
            Log.error(e.getMessage());
        }
        return Response.serverError().build();
    }

    @POST
    public PageResponse searchProducts(PageRequest pageRequest) {
        try {
            Pageable pageable = org.springframework.data.domain.PageRequest.of(pageRequest.getPage(), pageRequest.getFetchSize(), Sort.by("id").ascending());

            // Si viene especificado el ordenamiento, setear esta información en la búsqueda
            if(pageRequest.getSort() != null) {
                if(pageRequest.getSortDir().equalsIgnoreCase("asc")) {
                    pageable = org.springframework.data.domain.PageRequest.of(pageRequest.getPage(), pageRequest.getFetchSize(), Sort.by(pageRequest.getSort()).ascending());
                } else {
                    pageable = org.springframework.data.domain.PageRequest.of(pageRequest.getPage(), pageRequest.getFetchSize(), Sort.by(pageRequest.getSort()).descending());
                }
            }

            Page<Product> results = productService.getProductsPaginated(publicFilter(pageRequest.getFilter()),
                    pageable.getPageNumber(), pageable.getPageSize());

            return toPageResponse(results);
        }
        catch (Exception e) {
            Log.error(e.getMessage());
        }
        return null;
    }

    private ProductFilter publicFilter(String filter) {
        return ProductFilter.builder()
                .name(filter)
                .active(true)
                .build();
    }

    private PageResponse toPageResponse(Page<Product> results) {
        List<ProductResponse> products = results.getContent().stream()
                .map(ProductResponse::from)
                .toList();

        return PageResponse.builder()
                .items(products)
                .totalResults(results.getTotalElements())
                .limit(results.getNumberOfElements())
                .build();
    }

    private int normalizePage(Integer page) {
        return page == null || page < 0 ? 0 : page;
    }

    private int normalizeSize(Integer size) {
        if (size == null || size < 1) {
            return 20;
        }
        return Math.min(size, 100);
    }

}
