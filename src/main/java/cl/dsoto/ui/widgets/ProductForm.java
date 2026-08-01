package cl.dsoto.ui.widgets;

import cl.dsoto.data.entities.Category;
import cl.dsoto.data.entities.Price;
import cl.dsoto.data.entities.Product;
import cl.dsoto.data.entities.Subcategory;
import cl.dsoto.data.entities.Thumbnail;
import cl.dsoto.services.CategoryService;
import cl.dsoto.services.EventBusService;
import cl.dsoto.services.ProductService;
import cl.dsoto.services.SubcategoryService;
import cl.dsoto.util.ThumbnailUtils;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.editor.Editor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MultiFileMemoryBuffer;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.Result;
import com.vaadin.flow.data.binder.ValueContext;
import com.vaadin.flow.data.converter.Converter;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import org.apache.commons.lang3.SerializationUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@UIScoped
public class ProductForm extends FormLayout {

    private Product selectedProduct;

    private Product backupProduct;

    @Inject
    private ProductService productService;

    @Inject
    private CategoryService categoryService;

    @Inject
    private SubcategoryService subcategoryService;

    @Inject
    EventBusService eventBusService;

    TextField sku;
    TextField name;
    TextArea description;
    ComboBox<Category> category;
    ComboBox<Subcategory> subcategory;
    Grid<Price> prices;
    Div thumbnailsGallery;
    Upload upload;
    Tabs tabs;

    @PostConstruct
    private void init() {


    }


    private void createPriceGrid(Grid<Price> prices, Button addPrice, Product product) {
        prices.setItems(product.getPrices());
        prices.getStyle().set("min-height", "150px");

        Editor<Price> editor = prices.getEditor();

        addPrice.addClickListener(e -> {
            prices.getSelectionModel().deselectAll();
            Price price = Price.builder().build();
            selectedProduct.getPrices().add(price);
            prices.setItems(selectedProduct.getPrices());
            prices.getDataProvider().refreshAll();
            editor.editItem(price);
        });

        Grid.Column<Price> removeColumn = prices.addComponentColumn(this::createDeletePriceButton)
                .setAutoWidth(true);

        Grid.Column<Price> subtotalColumn = prices
                .addColumn(Price::getSubtotal)
                .setHeader("Subtotal")
                .setAutoWidth(true);
        Grid.Column<Price> taxColumn = prices
                .addColumn(Price::getTax)
                .setAutoWidth(true)
                .setHeader("Tax");
        Grid.Column<Price> totalColumn = prices
                .addColumn(Price::getTotal)
                .setAutoWidth(true)
                .setHeader("Total");
        Grid.Column<Price> validColumn = prices
                .addColumn(e -> e.isValid() ? "Yes" : "No")
                .setAutoWidth(true)
                .setHeader("Valid");

        Grid.Column<Price> editColumn = prices.addComponentColumn(price -> {
            Button editButton = new Button("Edit");
            editButton.addClickListener(e -> {
                if (editor.isOpen()) {
                    editor.cancel();
                }
                prices.getEditor().editItem(price);
            });
            return editButton;
        }).setWidth("150px").setFlexGrow(0);

        NumberField subtotalField = new NumberField();
        subtotalField.setWidthFull();

        subtotalColumn.setEditorComponent(subtotalField);

        NumberField taxField = new NumberField();
        taxField.setWidthFull();

        taxColumn.setEditorComponent(taxField);

        Checkbox validField = new Checkbox();
        validColumn.setEditorComponent(validField);

        NumberField totalField = new NumberField();
        totalField.setWidthFull();
        totalField.setReadOnly(true);  // Mantener el total como de solo lectura

        totalColumn.setEditorComponent(totalField);

        Binder<Price> binder = configurePriceEditor(editor, subtotalField, taxField, validField);
        editColumn.setEditorComponent(createPriceEditorActions(prices, editor, binder, subtotalField, taxField));

        editor.addCancelListener(e -> {
            subtotalField.setValue(null);
            taxField.setValue(null);
        });

        // Ajustar la altura del grid a las filas visibles
        prices.setAllRowsVisible(true);

        // Listener para cuando se cierra el editor
        /*
        editor.addCloseListener(event -> {
            grid.setItems(userService.getAllUsers());
            grid.getDataProvider().refreshAll();
        });
        */

    }


    private boolean matchesTerm(String value, String searchTerm) {
        return value.toLowerCase().contains(searchTerm.toLowerCase());
    }

    private Button createDeletePriceButton(Price price) {
        Button deleteButton = new Button(new Icon(VaadinIcon.TRASH), click -> {
            selectedProduct.getPrices().remove(price);
            prices.setItems(selectedProduct.getPrices());
        });
        deleteButton.addClassName("delete-button");
        return deleteButton;
    }

    private Binder<Price> configurePriceEditor(Editor<Price> editor, NumberField subtotalField, NumberField taxField, Checkbox validField) {
        Binder<Price> binder = new Binder<>(Price.class);
        editor.setBinder(binder);
        editor.setBuffered(true);

        bindDecimalField(binder, subtotalField, Price::getSubtotal, Price::setSubtotal, "Subtotal must not be empty");
        bindDecimalField(binder, taxField, Price::getTax, Price::setTax, "Tax must not be empty");
        binder.forField(validField).bind(Price::isValid, Price::setValid);
        return binder;
    }

    private HorizontalLayout createPriceEditorActions(Grid<Price> prices,
                                                      Editor<Price> editor,
                                                      Binder<Price> binder,
                                                      NumberField subtotalField,
                                                      NumberField taxField) {
        Button saveButton = new Button("Save", e -> saveEditedPrice(prices, editor, binder, subtotalField, taxField));
        Button cancelButton = new Button(VaadinIcon.CLOSE.create(), e -> editor.cancel());
        cancelButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR);

        HorizontalLayout actions = new HorizontalLayout(saveButton, cancelButton);
        actions.setPadding(false);
        return actions;
    }

    private void saveEditedPrice(Grid<Price> prices,
                                 Editor<Price> editor,
                                 Binder<Price> binder,
                                 NumberField subtotalField,
                                 NumberField taxField) {
        if (subtotalField.isInvalid() || subtotalField.isEmpty() || taxField.isInvalid() || taxField.isEmpty()) {
            showErrorNotification("There are invalid fields. Please complete all required fields");
            return;
        }

        binder.writeBeanIfValid(editor.getItem());

        long count = selectedProduct.getPrices().stream()
                .filter(item -> item.equals(editor.getItem()))
                .count();

        if (count > 1) {
            showErrorNotification("This price already exists. Please add a different price");
            return;
        }

        showInfoNotification("Data saved successfuly");
        editor.save();
        editor.closeEditor();
        prices.setItems(selectedProduct.getPrices());
        prices.getDataProvider().refreshAll();
    }

    private void bindDecimalField(Binder<Price> binder,
                                  NumberField field,
                                  com.vaadin.flow.function.ValueProvider<Price, BigDecimal> getter,
                                  com.vaadin.flow.data.binder.Setter<Price, BigDecimal> setter,
                                  String message) {
        field.setWidthFull();
        binder.forField(field)
                .asRequired(message)
                .withStatusLabel(new Span(message))
                .withConverter(new Converter<Double, BigDecimal>() {
                    @Override
                    public Result<BigDecimal> convertToModel(Double value, ValueContext context) {
                        return value == null ? Result.ok(null) : Result.ok(BigDecimal.valueOf(value));
                    }

                    @Override
                    public Double convertToPresentation(BigDecimal value, ValueContext context) {
                        return value == null ? null : value.doubleValue();
                    }
                })
                .bind(getter, setter);
    }

    public void showErrorNotification(String message) {
        // Crea un ícono de información
        Icon infoIcon = new Icon(VaadinIcon.INFO_CIRCLE);
        infoIcon.setColor("white");
        // Ajusta el tamaño del ícono (ej. 32px x 32px)
        infoIcon.setSize("32px");

        // Crea el mensaje de texto
        Span messageText = new Span(message);

        // Combina el ícono y el mensaje en un HorizontalLayout
        HorizontalLayout layout = new HorizontalLayout(infoIcon, messageText);
        layout.setAlignItems(FlexComponent.Alignment.CENTER);  // Alinea el ícono y el texto verticalmente

        // Establece un ancho fijo para el layout
        layout.setWidth("300px");

        // Crea la notificación
        Notification notification = new Notification(layout);

        // Añade un tema de "contraste" para que se destaque como informativa
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);

        // Configura la duración en milisegundos
        notification.setDuration(3000);

        // Muestra la notificación en el centro de la pantalla
        notification.setPosition(Notification.Position.TOP_END);

        // Muestra la notificación
        notification.open();
    }

    public void showInfoNotification(String message) {
        // Crea un ícono de información
        Icon infoIcon = new Icon(VaadinIcon.INFO_CIRCLE);
        infoIcon.setColor("white");
        // Ajusta el tamaño del ícono (ej. 32px x 32px)
        infoIcon.setSize("32px");

        // Crea el mensaje de texto
        Span messageText = new Span(message);

        // Combina el ícono y el mensaje en un HorizontalLayout
        HorizontalLayout layout = new HorizontalLayout(infoIcon, messageText);
        layout.setAlignItems(FlexComponent.Alignment.CENTER);  // Alinea el ícono y el texto verticalmente

        // Establece un ancho fijo para el layout
        layout.setWidth("300px");

        // Crea la notificación
        Notification notification = new Notification(layout);

        // Añade un tema de "contraste" para que se destaque como informativa
        notification.addThemeVariants(NotificationVariant.LUMO_PRIMARY);

        // Configura la duración en milisegundos
        notification.setDuration(3000);

        // Muestra la notificación en el centro de la pantalla
        notification.setPosition(Notification.Position.TOP_END);

        // Muestra la notificación
        notification.open();
    }

    public Component[] createForm(final Product product) {

        this.selectedProduct = product;

        sku = new TextField("SKU");
        sku.setValue("XXXXXXX");
        sku.setRequired(true);
        sku.setReadOnly(true);
        sku.setWidthFull();

        name = new TextField("Name");
        name.setWidthFull();
        name.setRequired(true);

        description = new TextArea("Description");
        description.setWidthFull();
        description.setRequired(true);

        category = new ComboBox<>("Category");
        category.setWidthFull();
        category.setRequired(true);
        category.setItems(categoryService.getAllCategories());

        subcategory = new ComboBox<>("Subcategory");
        subcategory.setWidthFull();
        subcategory.setRequired(true);
        subcategory.setItems(subcategoryService.getAllSubcategories());

        Button addPrice = new Button("Add Price");

        HorizontalLayout horizontalLayout = new HorizontalLayout(addPrice);

        prices = new Grid<>(Price.class, false);
        createPriceGrid(prices, addPrice, product);
        createThumbnailSection(product);

        FormLayout basicSection = new FormLayout();
        basicSection.addClassName("alta-form-section");
        basicSection.setResponsiveSteps(
                new ResponsiveStep("0", 1),
                new ResponsiveStep("700px", 2));
        basicSection.add(sku, category, subcategory, name, description);
        basicSection.setColspan(description, 2);

        VerticalLayout pricesSection = new VerticalLayout(horizontalLayout, prices);
        pricesSection.addClassName("alta-form-section");
        pricesSection.setPadding(false);
        pricesSection.setSpacing(false);
        pricesSection.setWidthFull();
        pricesSection.setAlignItems(Alignment.STRETCH);
        horizontalLayout.setWidthFull();
        prices.setWidthFull();

        VerticalLayout thumbnailsSection = new VerticalLayout(upload, thumbnailsGallery);
        thumbnailsSection.addClassName("alta-form-section");
        thumbnailsSection.setPadding(false);
        thumbnailsSection.setSpacing(false);
        thumbnailsSection.setWidthFull();
        thumbnailsSection.setAlignItems(Alignment.STRETCH);
        upload.setWidthFull();
        thumbnailsGallery.setWidthFull();

        tabs = new Tabs(
                new Tab("Info básica"),
                new Tab("Precios"),
                new Tab("Imágenes")
        );
        tabs.addClassName("alta-form-tabs");
        tabs.setWidthFull();

        tabs.addSelectedChangeListener(event -> {
            int selectedIndex = tabs.getSelectedIndex();
            basicSection.setVisible(selectedIndex == 0);
            pricesSection.setVisible(selectedIndex == 1);
            thumbnailsSection.setVisible(selectedIndex == 2);
        });
        tabs.setSelectedIndex(0);
        pricesSection.setVisible(false);
        thumbnailsSection.setVisible(false);

        VerticalLayout formContainer = new VerticalLayout(tabs, basicSection, pricesSection, thumbnailsSection);
        formContainer.addClassName("alta-form-shell");
        formContainer.setPadding(false);
        formContainer.setSpacing(false);
        formContainer.setWidthFull();
        formContainer.setAlignItems(Alignment.STRETCH);
        basicSection.setWidthFull();
        tabs.setWidthFull();
        setColspan(formContainer, 2);

        return new Component[] {formContainer};
    }


    public Runnable saveProduct() {
        if (sku != null && name != null && category != null && subcategory != null && prices != null && upload != null) {
            if (sku.getValue() != null && name.getValue() != null && category.getValue() != null && subcategory.getValue() != null) {
                selectedProduct.setSku(sku.getValue());
                selectedProduct.setName(name.getValue());
                selectedProduct.setCategory(category.getValue());
                selectedProduct.setSubcategory(subcategory.getValue());
                selectedProduct.setDescription(description.getValue());
                selectedProduct.setPrices(new ArrayList<>(((ListDataProvider<Price>) prices.getDataProvider()).getItems()));
                ThumbnailUtils.ensureSinglePrimary(selectedProduct.getThumbnails());
                try {
                    productService.saveProduct(selectedProduct);
                    eventBusService.publishProductSaved(selectedProduct);
                    clearFields();
                    showInfoNotification("Product saved successfully!");
                } catch (Exception e) {
                    showErrorNotification(e.getMessage());
                }

            }
        }
        return null;
    }

    public Runnable cancelProduct() {
        selectedProduct = backupProduct;
        return null;
    }

    private void clearFields() {
        clearFormFields();
        prices.setItems(Collections.emptyList());
        selectedProduct = productService.createProduct();
        renderThumbnailGallery();
        upload.clearFileList();
        sku.setInvalid(false);
        category.setInvalid(false);
        subcategory.setInvalid(false);
        name.setInvalid(false);
        description.setInvalid(false);
    }

    private void addThumbnail(MultiFileMemoryBuffer buffer, String fileName) {
        try (InputStream inputStream = buffer.getInputStream(fileName);
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            byte[] byteBuffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(byteBuffer)) != -1) {
                outputStream.write(byteBuffer, 0, bytesRead);
            }

            Thumbnail thumbnail = Thumbnail.builder()
                    .name(selectedProduct.getName() + "_" + (selectedProduct.getThumbnails().size() + 1))
                    .image(outputStream.toByteArray())
                    .primaryImage(selectedProduct.getThumbnails().isEmpty())
                    .build();

            selectedProduct.getThumbnails().add(thumbnail);
            ThumbnailUtils.ensureSinglePrimary(selectedProduct.getThumbnails());
            renderThumbnailGallery();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void createThumbnailSection(Product product) {
        ThumbnailUtils.ensureSinglePrimary(product.getThumbnails());

        thumbnailsGallery = new Div();
        thumbnailsGallery.addClassName("alta-thumbnail-gallery");
        renderThumbnailGallery();

        MultiFileMemoryBuffer buffer = new MultiFileMemoryBuffer();
        upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/gif", "image/webp");
        upload.addSucceededListener(event -> addThumbnail(buffer, event.getFileName()));
        upload.addFailedListener(event -> showErrorNotification("Some error happened uploading the file"));
        upload.setWidthFull();
    }

    private void renderThumbnailGallery() {
        if (thumbnailsGallery == null) {
            return;
        }

        thumbnailsGallery.removeAll();
        if (selectedProduct == null || selectedProduct.getThumbnails().isEmpty()) {
            Span emptyState = new Span("No thumbnails yet");
            emptyState.addClassName("alta-state-text");
            thumbnailsGallery.add(emptyState);
            return;
        }

        selectedProduct.getThumbnails().forEach(thumbnail -> thumbnailsGallery.add(createThumbnailTile(thumbnail)));
    }

    private Div createThumbnailTile(Thumbnail thumbnail) {
        Div tile = new Div();
        tile.addClassName("alta-thumbnail-tile");
        if (ThumbnailUtils.isPrimary(thumbnail)) {
            tile.addClassName("is-primary");
        }

        Div imageWrap = createThumbnailPreview(thumbnail);
        HorizontalLayout actions = new HorizontalLayout(createPrimaryThumbnailButton(thumbnail), createDeleteThumbnailButton(thumbnail));
        actions.addClassName("alta-thumbnail-actions");
        actions.setPadding(false);
        actions.setSpacing(false);

        Span label = new Span(thumbnail.getName());
        label.addClassName("alta-thumbnail-label");

        Optional<Thumbnail> primary = ThumbnailUtils.primaryThumbnail(selectedProduct.getThumbnails());
        if (primary.filter(selected -> selected == thumbnail).isPresent()) {
            Span badge = new Span("Primary");
            badge.addClassNames("alta-import-status", "is-valid", "alta-thumbnail-primary-badge");
            tile.add(imageWrap, actions, badge, label);
        } else {
            tile.add(imageWrap, actions, label);
        }

        return tile;
    }

    private Button createPrimaryThumbnailButton(Thumbnail thumbnail) {
        Button primaryButton = new Button(new Icon(ThumbnailUtils.isPrimary(thumbnail) ? VaadinIcon.STAR : VaadinIcon.STAR_O), click -> setPrimaryThumbnail(thumbnail));
        primaryButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY);
        primaryButton.getElement().setAttribute("aria-label", "Set as primary thumbnail");
        return primaryButton;
    }

    private void setPrimaryThumbnail(Thumbnail thumbnail) {
        ThumbnailUtils.markPrimary(selectedProduct.getThumbnails(), thumbnail);
        renderThumbnailGallery();
    }

    private Button createDeleteThumbnailButton(Thumbnail thumbnail) {
        Button deleteButton = new Button(new Icon(VaadinIcon.TRASH), click -> deleteThumbnail(thumbnail));
        deleteButton.addThemeVariants(ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
        deleteButton.getElement().setAttribute("aria-label", "Delete thumbnail");
        return deleteButton;
    }

    private void deleteThumbnail(Thumbnail thumbnail) {
        boolean wasPrimary = ThumbnailUtils.isPrimary(thumbnail);
        selectedProduct.getThumbnails().remove(thumbnail);
        if (wasPrimary) {
            ThumbnailUtils.ensureSinglePrimary(selectedProduct.getThumbnails());
        }
        renderThumbnailGallery();
    }

    private Div createThumbnailPreview(Thumbnail thumbnail) {
        if (UI.getCurrent() == null) {
            Div placeholder = new Div();
            placeholder.addClassName("alta-thumbnail-image");
            return placeholder;
        }

        StreamResource resource = new StreamResource(
                thumbnail.getName() + ".png",
                () -> new ByteArrayInputStream(thumbnail.getImage())
        );
        Image image = new Image(resource, "thumbnail");
        image.setWidth("100%");
        image.setHeight("100%");
        image.getStyle().set("object-fit", "cover");

        Div container = new Div(image);
        container.addClassName("alta-thumbnail-image");

        return container;
    }

    public void setSelectedProduct(Product selectedProduct) {
        this.selectedProduct = selectedProduct;
        this.backupProduct = SerializationUtils.clone(selectedProduct);
        if (selectedProduct.getSku() != null) {
            applyProductToFields(selectedProduct);
            return;
        }

        clearFormFields();
        prices.setItems(new ArrayList<>());
        renderThumbnailGallery();
    }

    private void applyProductToFields(Product product) {
        sku.setValue(product.getSku());
        category.setValue(product.getCategory());
        subcategory.setValue(product.getSubcategory());
        name.setValue(product.getName());
        description.setValue(product.getDescription());
        prices.setItems(product.getPrices());
        ThumbnailUtils.ensureSinglePrimary(product.getThumbnails());
        renderThumbnailGallery();
    }

    private void clearFormFields() {
        sku.setValue("");
        category.setValue(null);
        subcategory.setValue(null);
        name.setValue("");
        description.setValue("");
    }

}
