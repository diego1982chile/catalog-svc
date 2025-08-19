package cl.dsoto.ui.widgets;


import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.theme.lumo.LumoUtility;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;

@UIScoped
public class CardsGrid extends Div {

    @PostConstruct
    private void init() {
        addClassNames(LumoUtility.Display.GRID, LumoUtility.Grid.FLOW_ROW,
                LumoUtility.Grid.Column.COLUMNS_1,
                LumoUtility.Grid.Breakpoint.Small.COLUMNS_2,
                LumoUtility.Grid.Breakpoint.Large.COLUMNS_4,
                LumoUtility.Gap.MEDIUM);

        getStyle().set("overflow", "auto");
        getStyle().set("height", "600px");
        // Asignar un ID al componente
        setId("cards-grid");

        //getStyle().set("display", "grid");
        //getStyle().set("grid-template-columns", "repeat(auto-fill, minmax(200px, 1fr))");
    }


}
