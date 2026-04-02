package cl.dsoto.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PageRequest {

    /**
     * N° de página
     */
    private int page;

    /**
     * Cantidad de registros de una página
     */
    private int fetchSize;

    /**
     * Campo atributo del alumno de ordenamiento
     */
    private String sort;

    /**
     * Dirección de ordenamiento ascendente o descendente
     */
    private String sortDir;

    /**
     * Cadena de filtro
     */
    private String filter;


}
