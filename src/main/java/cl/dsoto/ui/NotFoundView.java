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
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.servlet.http.HttpServletResponse;

@Route("not-found")
@PageTitle("Not Found")
@AnonymousAllowed
public class NotFoundView extends VerticalLayout implements HasErrorParameter<NotFoundException> {

    public NotFoundView() {
        addClassNames("alta-page", "alta-error-page");
        setSizeFull();
        setPadding(false);
        setSpacing(false);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        setAlignItems(FlexComponent.Alignment.CENTER);

        add(createPanel());
    }

    private Div createPanel() {
        Span code = new Span("404");
        code.addClassName("alta-error-code");

        H1 title = new H1("Page not found");
        title.addClassNames("m-0", "alta-error-title");

        Paragraph message = new Paragraph("The page you requested does not exist.");
        message.addClassNames("m-0", "alta-state-text");

        HorizontalLayout actions = new HorizontalLayout(
                action("Go home", VaadinIcon.HOME, "home", true),
                action("Back to login", VaadinIcon.SIGN_IN, "login", false)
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

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
