package cl.dsoto.ui.widgets;


import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.theme.lumo.LumoUtility;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;

@UIScoped
public class CardsGrid extends Div {

    @PostConstruct
    private void init() {
        addClassName("alta-products-grid");
        addClassNames(LumoUtility.Display.GRID, LumoUtility.Gap.MEDIUM);

        getStyle().set("overflow-y", "auto");
        getStyle().set("overflow-x", "hidden");
        getStyle().set("height", "100%");
        getStyle().set("min-height", "0");
        getStyle().set("width", "100%");
        getStyle().set("max-width", "100%");
        getStyle().set("box-sizing", "border-box");
        getStyle().set("grid-template-columns", "repeat(auto-fit, minmax(min(320px, 100%), 1fr))");
        // Asignar un ID al componente
        setId("cards-grid");

        //getStyle().set("display", "grid");
        //getStyle().set("grid-template-columns", "repeat(auto-fill, minmax(200px, 1fr))");
    }


}
