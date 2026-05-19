package cl.dsoto.criteria.filters;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductFilter {

    private String name;
    private Set<String> categories;
    private Set<String> subcategories;
    private Set<String> skus;
    private Boolean active;


}
