package cl.dsoto.services.impl;

import cl.dsoto.data.entities.Product;
import cl.dsoto.events.ProductSavedEvent;
import cl.dsoto.services.EventBusService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@ApplicationScoped
public class EventBusServiceImpl implements EventBusService {

    private final List<Consumer<ProductSavedEvent>> productSavedListeners = new ArrayList<>();

    public void registerProductSavedListener(Consumer<ProductSavedEvent> listener) {
        productSavedListeners.add(listener);
    }

    public void publishProductSaved(Product product) {
        ProductSavedEvent event = new ProductSavedEvent(product);
        productSavedListeners.forEach(listener -> listener.accept(event));
    }

}
