package cl.dsoto.resources;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.model.PageRequest;
import cl.dsoto.model.PageResponse;
import cl.dsoto.services.ProductService;
import io.quarkus.logging.Log;
import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.annotations.Body;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Base64;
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
    public Response getAllProducts() {
        try {
            List<Product> products = productService.getAllProducts().stream()
                    .map(e -> Product.builder()
                            .sku(e.getSku())
                            .category(e.getCategory())
                            .subcategory(e.getSubcategory())
                            .name(e.getName())
                            .prices(e.getPrices())
                            .thumbnails(e.getThumbnails().stream()
                                    .map(t -> Thumbnail.builder().image(null).imageBase64(toBase64(t.getImage())).build())
                                    .toList())
                            .description(e.getDescription())
                            .active(e.isActive())
                            .build()).toList();

            return Response.ok(products).build();
        }
        catch (Exception e) {
            Log.error(e.getMessage());
        }
        return Response.serverError().build();
    }

    @POST
    public PageResponse getProducts(PageRequest pageRequest) {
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

            Page<Product> results = productService.getProductsPaginated(ProductFilter.builder().name(pageRequest.getFilter()).build(),
                    pageable.getPageNumber(), pageable.getPageSize());

            List<Product> products = results.getContent().stream()
                    .map(e -> Product.builder()
                            .sku(e.getSku())
                            .category(e.getCategory())
                            .subcategory(e.getSubcategory())
                            .name(e.getName())
                            .prices(e.getPrices())
                            .thumbnails(e.getThumbnails().stream()
                                    .map(t -> Thumbnail.builder().image(null).imageBase64(toBase64(t.getImage())).build())
                                    .toList())
                            .description(e.getDescription())
                            .active(e.isActive())
                            .build()).toList();

            return PageResponse.builder()
                    .items(products)
                    .totalResults(results.getTotalElements())
                    .limit(results.getNumberOfElements())
                    .build();
        }
        catch (Exception e) {
            Log.error(e.getMessage());
        }
        return null;
    }

    public static String toBase64(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            return null;
        }
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
    }

}
