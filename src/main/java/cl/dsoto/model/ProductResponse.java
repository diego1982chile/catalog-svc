package cl.dsoto.model;

import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.util.ThumbnailUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse {

    private String sku;
    private String name;
    private String description;
    private String category;
    private String subcategory;
    private BigDecimal price;
    private String thumbnail;

    public static ProductResponse from(Product product) {
        return ProductResponse.builder()
                .sku(product.getSku())
                .name(product.getName())
                .description(product.getDescription())
                .category(product.getCategory() != null ? product.getCategory().getName() : null)
                .subcategory(product.getSubcategory() != null ? product.getSubcategory().getName() : null)
                .price(nullSafe(product.getPrices()).stream()
                        .filter(Price::isValid)
                        .findFirst()
                        .map(Price::getTotal)
                        .orElse(null))
                .thumbnail(ThumbnailUtils.primaryThumbnail(product.getThumbnails())
                        .map(Thumbnail::getImage)
                        .map(ProductResponse::toBase64)
                        .orElse(null))
                .build();
    }

    private static String toBase64(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            return null;
        }
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
    }

    private static <T> List<T> nullSafe(List<T> items) {
        return items != null ? items : Collections.emptyList();
    }
}
