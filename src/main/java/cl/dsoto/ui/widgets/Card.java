package cl.dsoto.ui.widgets;

import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Thumbnail;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.theme.lumo.LumoUtility;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;


public class Card extends VerticalLayout {

    private Product product;

    public Product getProduct() {
        return product;
    }

    Div div = new Div();
    Div content = new Div();
    Div thumbnail = new Div();
    H4 title = new H4();
    String titleText;

    public Card(String titleText) {
        this.titleText = titleText;
        title.setText(titleText);
        this.addClassName("hoverable");
        title.addClassNames(LumoUtility.Background.CONTRAST_5,
                LumoUtility.TextColor.PRIMARY, LumoUtility.Padding.SMALL,
                LumoUtility.Border.BOTTOM,
                LumoUtility.BorderColor.CONTRAST_10);
        div.addClassNames(LumoUtility.Display.FLEX,
                LumoUtility.FlexDirection.COLUMN, LumoUtility.Border.ALL,
                LumoUtility.BorderColor.CONTRAST_10,
                LumoUtility.BorderRadius.SMALL,
                LumoUtility.BoxShadow.SMALL);
        content.addClassNames(LumoUtility.Flex.GROW,
                LumoUtility.Padding.SMALL);
        add(title, thumbnail);
    }

    public Card(Product product) {
        this(product.getName());
        this.product = product;
        HorizontalLayout horizontalLayout = new HorizontalLayout();
        Optional<Price> price = nullSafe(product.getPrices()).stream().filter(e -> e.isValid()).findFirst();
        // Crear el formateador para Chile
        NumberFormat formatoCLP = NumberFormat.getCurrencyInstance(new Locale("es", "CL"));

        Span categorySpan = new Span(product.getCategory().getName());
        categorySpan.getElement().getThemeList().add("badge");
        Span subcategorySpan = new Span(product.getSubcategory().getName());
        subcategorySpan.getElement().getThemeList().add("badge");
        Span priceSpan = new Span(price.isPresent() ? formatoCLP.format(price.get().getTotal()) : formatoCLP.format(BigDecimal.ZERO));
        //horizontalLayout.setJustifyContentMode(JustifyContentMode.BETWEEN);
        Div spacer = new Div();
        horizontalLayout.setFlexGrow(1, spacer);
        horizontalLayout.add(categorySpan, subcategorySpan, spacer, priceSpan);
        horizontalLayout.setWidthFull();
        add(horizontalLayout);
        add(createThumbnailRenderer(product));
        add(product.getDescription());
    }

    private static HorizontalLayout createThumbnailRenderer(Product product) {

        Optional<Thumbnail> thumbnail = nullSafe(product.getThumbnails()).stream()
                .filter(t -> t.getImage() != null && t.getImage().length > 0)
                .findFirst();
        HorizontalLayout horizontalLayout = new HorizontalLayout();
        if (thumbnail.isPresent()) {
            StreamResource resource = new StreamResource("fileName",
                    () -> new ByteArrayInputStream(thumbnail.get().getImage()));
            Image image = new Image(resource, "Image not found");
            image.setWidth("100%");
            image.setHeight("100%");
            image.setMaxHeight("340px");
            image.getStyle().set("aspect-ratio", "1");
            image.getStyle().set("width", "100%");
            image.getStyle().set("height", "auto");
            image.getStyle().set("object-fit", "cover");
            image.getStyle().set("aspect-ratio", "4 / 3"); // solo si usas Vaadin 24+
            horizontalLayout.add(image);
        }
        return horizontalLayout;

    }

    private static <T> List<T> nullSafe(List<T> items) {
        return items != null ? items : Collections.emptyList();
    }

}
