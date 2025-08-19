package cl.dsoto.services;

import cl.dsoto.data.entities.Product;
import cl.dsoto.events.ProductSavedEvent;

import java.util.function.Consumer;

public interface EventBusService {

    public void registerProductSavedListener(Consumer<ProductSavedEvent> listener);

    public void publishProductSaved(Product product);

}
