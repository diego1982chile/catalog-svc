package cl.dsoto.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("access-denied")
@PageTitle("Access Denied")
@AnonymousAllowed
public class AccessDeniedView extends VerticalLayout {

    public AccessDeniedView() {
        addClassNames("alta-page", "alta-error-page");
        setSizeFull();
        setPadding(false);
        setSpacing(false);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        setAlignItems(FlexComponent.Alignment.CENTER);

        add(createPanel());
    }

    private Div createPanel() {
        Span code = new Span("403");
        code.addClassName("alta-error-code");

        H1 title = new H1("Access denied");
        title.addClassNames("m-0", "alta-error-title");

        Paragraph message = new Paragraph("You do not have permission to view this page.");
        message.addClassNames("m-0", "alta-state-text");

        HorizontalLayout actions = new HorizontalLayout(
                action("Back to login", VaadinIcon.SIGN_IN, "login", true),
                action("Go home", VaadinIcon.HOME, "home", false)
        );
        actions.addClassName("alta-error-actions");
        actions.setPadding(false);
        actions.setSpacing(true);

        Div panel = new Div(code, title, message, actions);
        panel.addClassNames("alta-panel", "alta-message-panel");
        return panel;
    }

    private Button action(String label, VaadinIcon icon, String route, boolean primary) {
        Button button = new Button(label, new Icon(icon));
        if (primary) {
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        }
        button.addClickListener(event -> getUI().ifPresent(ui -> ui.navigate(route)));
        return button;
    }
}
