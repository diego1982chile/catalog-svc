package cl.dsoto.events;

import cl.dsoto.data.entities.Product;

public class ProductSavedEvent {
    private final Product product;

    public ProductSavedEvent(Product product) {
        this.product = product;
    }

    public Product getProduct() {
        return product;
    }
}
