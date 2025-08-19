package cl.dsoto.ui.widgets;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.services.EventBusService;
import cl.dsoto.services.ProductService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.quarkus.annotation.UIScoped;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.dom.Element;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import java.util.List;

/**
 * An example how to listen scroll events using JS and how to load more items
 * when reached the end.
 * <p>
 * If using in actual application, it is higly suggested to extract the JS
 * hack to a superclass, or use an add-on like Viritin (VScroller
 */
@UIScoped
public class InfiniteScroller extends Scroller {

    ProductFilter productFilter;

    @Inject
    ProductService productService;

    @Inject
    EventBusService eventBusService;

    @Inject
    ProductForm productForm;

    @Inject
    Sidebar sidebar;

    @Inject
    CardsGrid content;

    private int currentPage = 0;
    private final int pageSize = 8; // Tamaño de página
    private boolean moreDataAvailable = true;

    @PostConstruct
    private void init() {
        setHeightFull();
        setupScrollListener();
        alwaysShowScrollbar();
        setContent(content);
        loadProducts(currentPage, pageSize);
        eventBusService.registerProductSavedListener(event -> {
            // Actualizar la tarjeta con el producto modificado
            updateCard(event.getProduct());
        });
    }


    public InfiniteScroller() {

    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        setupScrollListener(); // <-- Vuelve a registrar el JS cuando el componente se vuelve a adjuntar
    }

    private void setupScrollListener() {
        content.getElement().executeJs("""
            var self = this;
            var parent = this.parentNode;
            this.addEventListener("scroll", function(e) {
                var offset = self.scrollTop + self.clientHeight;
                if (offset >= self.scrollHeight - 10) {                
                    parent.$server.loadMoreProducts();
                }
            });
        """);
    }

    @ClientCallable
    public void loadMoreProducts() {
        if (!moreDataAvailable) {
            return;
        }

        currentPage++;
        List<Product> products = productService.getProducts(productFilter, currentPage, pageSize);
        if (products.isEmpty()) {
            moreDataAvailable = false; // No hay más datos
        } else {
            for (Product product : products) {
                Card card = new Card(product);
                card.addClickListener(e -> {
                    productForm.setSelectedProduct(product);
                    sidebar.setTitle(product.getName());
                    sidebar.open();
                });
                content.add(card);
            }
        }
    }

    /**
     * A css hack to always show scrollbar, to make it easier to understand
     * what is happening on certain platforms that hide scrollbars...
     */
    private void alwaysShowScrollbar() {
        Element style = new Element("style");
        style.setText("""
            ::-webkit-scrollbar {
                -webkit-appearance: none;
                width: 10px;
            }

            ::-webkit-scrollbar-thumb {
                border-radius: 4px;
                background-color: rgba(0,0,0,.5);
                -webkit-box-shadow: 0 0 1px rgba(255,255,255,.5);
            }
                      """);

        UI.getCurrent().getElement().appendChild(style);
    }

    public void resetScroller() {
        currentPage = 0;
        content.removeAll();
        loadProducts(currentPage, pageSize);
    }

    private void loadProducts(int page, int size) {
        List<Product> products = productService.getProducts(productFilter, page, size);

        for (Product product : products) {
            Card card = new Card(product);
            card.addClickListener(e -> {
                productForm.setSelectedProduct(product);
                sidebar.setTitle(product.getName());
                sidebar.open();
            });
            content.add(card);
        }
    }

    public void updateCard(Product updated) {
        content.getChildren().toList().stream()
                .filter(c -> c instanceof Card)
                .map(c -> (Card) c)
                .filter(card -> card.getProduct().getSku().equals(updated.getSku()))
                .findFirst()
                .ifPresent(card -> {
                    Card updatedCard = new Card(updated);
                    updatedCard.addClickListener(e -> {
                        productForm.setSelectedProduct(updated);
                        sidebar.setTitle(updated.getName());
                        sidebar.open();
                    });
                    content.replace(card, updatedCard);
                });
    }

    public void setMoreDataAvailable(boolean moreDataAvailable) {
        this.moreDataAvailable = moreDataAvailable;
    }


    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public void setProductFilter(ProductFilter productFilter) {
        this.productFilter = productFilter;
    }


}
