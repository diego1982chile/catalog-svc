package cl.dsoto.ui.widgets;

import cl.dsoto.criteria.filters.ProductFilter;
import cl.dsoto.data.entities.Product;
import cl.dsoto.services.EventBusService;
import cl.dsoto.services.ProductService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.quarkus.annotation.UIScoped;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.dom.Element;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import org.springframework.data.domain.Page;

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

    private VerticalLayout container;
    private Div loadingState;
    private Div emptyState;
    private Span resultSummary;

    private int currentPage = 0;
    private final int pageSize = 8; // Tamaño de página
    private boolean moreDataAvailable = true;
    private boolean loading = false;
    private long totalResults = 0;
    private int loadedResults = 0;

    @PostConstruct
    private void init() {
        addClassName("alta-products-scroller");
        setHeightFull();
        getStyle().set("overflow-x", "hidden");
        getStyle().set("max-width", "100%");
        setupScrollListener();
        alwaysShowScrollbar();
        createStates();
        container = new VerticalLayout(loadingState, emptyState, content);
        container.setPadding(false);
        container.setSpacing(false);
        container.setWidthFull();
        container.setHeightFull();
        container.setFlexGrow(1, content);
        setContent(container);
        loadProducts(true);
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
            var parent = this.parentNode && this.parentNode.parentNode;
            this.addEventListener("scroll", function(e) {
                var offset = self.scrollTop + self.clientHeight;
                if (offset >= self.scrollHeight - 10) {                
                    if (parent && parent.$server) {
                        parent.$server.loadMoreProducts();
                    }
                }
            });
        """);
    }

    @ClientCallable
    public void loadMoreProducts() {
        if (!moreDataAvailable || loading) {
            return;
        }

        loading = true;
        currentPage++;
        Page<Product> page = productService.getProductsPaginated(productFilter, currentPage, pageSize);
        List<Product> products = page.getContent();
        totalResults = page.getTotalElements();

        if (products.isEmpty()) {
            moreDataAvailable = false; // No hay más datos
            setLoadingVisible(false);
            updateSummary();
        } else {
            for (Product product : products) {
                content.add(createCard(product));
            }
            loadedResults += products.size();
            moreDataAvailable = loadedResults < totalResults;
            content.setVisible(true);
            emptyState.setVisible(false);
            setLoadingVisible(false);
            updateSummary();
        }
        loading = false;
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
        loadedResults = 0;
        totalResults = 0;
        moreDataAvailable = true;
        loading = true;
        content.removeAll();
        content.setVisible(false);
        emptyState.setVisible(false);
        setLoadingVisible(true);
        loadProducts(false);
    }

    private void loadProducts(boolean initialLoad) {
        Page<Product> page = productService.getProductsPaginated(productFilter, currentPage, pageSize);
        List<Product> products = page.getContent();
        totalResults = page.getTotalElements();

        if (products.isEmpty()) {
            content.setVisible(false);
            emptyState.setVisible(true);
            setLoadingVisible(false);
            updateSummary();
            loading = false;
            return;
        }

        for (Product product : products) {
            content.add(createCard(product));
        }

        loadedResults = products.size();
        content.setVisible(true);
        emptyState.setVisible(false);
        setLoadingVisible(false);
        moreDataAvailable = loadedResults < totalResults;
        updateSummary();
        loading = false;
    }

    public void updateCard(Product updated) {
        content.getChildren().toList().stream()
                .filter(c -> c instanceof Card)
                .map(c -> (Card) c)
                .filter(card -> card.getProduct().getSku().equals(updated.getSku()))
                .findFirst()
                .ifPresent(card -> {
                    content.replace(card, createCard(updated));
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

    public Span getResultSummary() {
        if (resultSummary == null) {
            resultSummary = new Span();
        }
        return resultSummary;
    }

    private Card createCard(Product product) {
        Card card = new Card(product);
        card.addClickListener(e -> {
            productForm.setSelectedProduct(product);
            sidebar.setTitle(product.getName());
            sidebar.open();
        });
        return card;
    }

    private void createStates() {
        if (resultSummary == null) {
            resultSummary = new Span();
        }
        resultSummary.addClassName("alta-state-text");

        loadingState = new Div(new Span("Loading products..."));
        loadingState.addClassName("alta-state-text");

        emptyState = new Div(new Span("No products match the current filters."));
        emptyState.addClassName("alta-state-text");
        emptyState.setVisible(false);
        content.setVisible(false);
    }

    private void setLoadingVisible(boolean visible) {
        loadingState.setVisible(visible);
    }

    private void updateSummary() {
        if (resultSummary == null) {
            return;
        }

        if (totalResults == 0) {
            resultSummary.setText("No results");
            return;
        }

        resultSummary.setText(String.format("Showing %d of %d products", loadedResults, totalResults));
    }


}
