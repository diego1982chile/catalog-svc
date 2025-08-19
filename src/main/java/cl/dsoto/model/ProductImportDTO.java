package cl.dsoto.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ProductImportDTO {

    private String category;
    private String subcategory;
    private String sku;
    private String name;
    private String description;
    private BigDecimal price;

    private boolean valid;
    private String error;

    public void setValidationError(String error) {
        this.error = error;
        this.valid = false;
    }

    public void markValid() {
        this.valid = true;
        this.error = "";
    }

}
