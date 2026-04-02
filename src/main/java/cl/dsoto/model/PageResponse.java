package cl.dsoto.model;

import cl.dsoto.data.entities.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PageResponse {

    /**
     * Los registros de la página
     */
    private List<Product> items;

    /**
     * Cantidad total de registros
     */
    private long totalResults;

    /**
     * Cantidad de registros de la página
     */
    private int limit;


}
