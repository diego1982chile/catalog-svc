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
import cl.dsoto.ui.products.ProductsView;
import com.vaadin.flow.component.Component;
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
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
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
import com.vaadin.flow.theme.lumo.LumoUtility;
import com.vaadin.quarkus.annotation.UIScoped;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import org.apache.commons.lang3.SerializationUtils;
import org.jboss.logging.Logger;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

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
    Grid<Thumbnail> thumbnails;
    Upload upload;

    private static final Logger LOGGER = Logger.getLogger(ProductForm.class);

    @PostConstruct
    private void init() {


    }


    private void createPriceGrid(Grid<Price> prices, Button addPrice, Product product) {
        prices.setItems(product.getPrices());
        prices.getStyle().set("min-height", "150px");

        Editor<Price> editor = prices.getEditor();

        Random r = new Random();

        addPrice.addClickListener(e -> {
            prices.getSelectionModel().deselectAll();
            Price price = Price.builder().build();
            List<Price> priceList = selectedProduct.getPrices();
            priceList.add(price);
            prices.setItems(priceList);
            prices.getDataProvider().refreshAll();
            editor.editItem(price);
        });

        Grid.Column<Price> removeColumn = prices.addComponentColumn(price -> {
            Button deleteButton = new Button(new Icon(VaadinIcon.TRASH), click -> {
                selectedProduct.getPrices().remove(price);
                prices.setItems(selectedProduct.getPrices());
            });
            deleteButton.addClassName("delete-button");
            return deleteButton;
        }).setAutoWidth(true);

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

        Binder<Price> binder = new Binder<>(Price.class);
        editor.setBinder(binder);
        editor.setBuffered(true);

        NumberField subtotalField = new NumberField();
        subtotalField.setWidthFull();
        binder.forField(subtotalField).asRequired("Subtotal must not be empty")
                .withStatusLabel(new Span("Subtotal must not be empty"))
                .withConverter(new Converter<Double, BigDecimal>() {
                    @Override
                    public Result<BigDecimal> convertToModel(Double value, ValueContext context) {
                        // Convierte Double a BigDecimal
                        return value == null ? Result.ok(null) : Result.ok(BigDecimal.valueOf(value));
                    }

                    @Override
                    public Double convertToPresentation(BigDecimal value, ValueContext context) {
                        // Convierte BigDecimal a Double
                        return value == null ? null : value.doubleValue();
                    }
                })
                .bind(Price::getSubtotal, Price::setSubtotal);

        subtotalColumn.setEditorComponent(subtotalField);

        NumberField taxField = new NumberField();
        taxField.setWidthFull();
        binder.forField(taxField).asRequired("Tax must not be empty")
                .withStatusLabel(new Span("Tax must not be empty"))
                .withConverter(new Converter<Double, BigDecimal>() {
                    @Override
                    public Result<BigDecimal> convertToModel(Double value, ValueContext context) {
                        // Convierte Double a BigDecimal
                        return value == null ? Result.ok(null) : Result.ok(BigDecimal.valueOf(value));
                    }

                    @Override
                    public Double convertToPresentation(BigDecimal value, ValueContext context) {
                        // Convierte BigDecimal a Double
                        return value == null ? null : value.doubleValue();
                    }
                })
                .bind(Price::getTax, Price::setTax);

        taxColumn.setEditorComponent(taxField);

        Checkbox validField = new Checkbox();
        binder.forField(validField)
                .bind(Price::isValid, Price::setValid);

        validColumn.setEditorComponent(validField);

        NumberField totalField = new NumberField();
        totalField.setWidthFull();
        totalField.setReadOnly(true);  // Mantener el total como de solo lectura

        totalColumn.setEditorComponent(totalField);

        Button saveButton = new Button("Save", e -> {
            if (subtotalField.isInvalid() || subtotalField.isEmpty() || taxField.isInvalid() ||
                    taxField.isEmpty()) {
                showErrorNotification("There are invalid fields. Please complete all required fields");
                return;
            }

            // Guardar el objeto editado en el Binder
            binder.writeBeanIfValid(editor.getItem());

            long count = selectedProduct.getPrices().stream()
                    .filter(item -> item.equals(editor.getItem()))
                    .count();

            if (count > 1) {
                showErrorNotification("This price already exists. Please add a different price");
                return;
            }

            // Guardar en la base de datos
            //userService.saveUser(editor.getItem()); // Actualiza la BD
            showInfoNotification("Data saved successfuly");
            // Cerrar el editor
            editor.save();
            editor.closeEditor();
            List<Price> priceList = selectedProduct.getPrices();
            prices.setItems(priceList);
            prices.getDataProvider().refreshAll();
        });
        Button cancelButton = new Button(VaadinIcon.CLOSE.create(),
                e -> editor.cancel());
        cancelButton.addThemeVariants(ButtonVariant.LUMO_ICON,
                ButtonVariant.LUMO_ERROR);
        HorizontalLayout actions = new HorizontalLayout(saveButton,
                cancelButton);
        actions.setPadding(false);
        editColumn.setEditorComponent(actions);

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

        setResponsiveSteps(
                // Use one column by default
                new ResponsiveStep("0", 2),
                // Use two columns, if layout's width exceeds 500px
                new ResponsiveStep("500px", 2));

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
        //horizontalLayout.getStyle().set("max-width","700px");

        prices = new Grid<>(Price.class, false);

        Editor<Price> editor;

        createPriceGrid(prices, addPrice, product);

        thumbnails = new Grid<Thumbnail>();

        thumbnails.addComponentColumn(thumbnail -> {
            Button deleteButton = new Button(new Icon(VaadinIcon.TRASH), click -> {
                product.getThumbnails().remove(thumbnail);
                thumbnails.setItems(product.getThumbnails());
            });
            deleteButton.addClassName("delete-button");
            return deleteButton;
        }).setWidth("10%");
        //thumbnails.addColumn(Thumbnail::getName).setWidth("90%");
        thumbnails.addComponentColumn(thumbnail -> {
            StreamResource resource = new StreamResource(
                    thumbnail.getName() + ".png",
                    () -> new ByteArrayInputStream(thumbnail.getImage())
            );
            Image image = new Image(resource, "thumbnail");
            image.setWidth("200px");   // ajusta el tamaño a gusto
            image.setHeight("200px");
            image.getStyle().set("object-fit", "cover");

            // Envolvemos la imagen en un Div para aplicar clases de estilo
            Div container = new Div(image);
            container.addClassNames(
                    LumoUtility.Display.FLEX,
                    LumoUtility.FlexDirection.COLUMN,
                    LumoUtility.Border.ALL,
                    LumoUtility.BorderColor.CONTRAST_10,
                    LumoUtility.BorderRadius.SMALL,
                    LumoUtility.BoxShadow.SMALL,
                    LumoUtility.Padding.SMALL,
                    LumoUtility.Background.CONTRAST_5
            );

            return container;
        }).setWidth("90%");

        thumbnails.getStyle().set("width", "100%");
        thumbnails.getStyle().set("height", "300px");
        thumbnails.getHeaderRows().clear();

        MultiFileMemoryBuffer buffer = new MultiFileMemoryBuffer();
        upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/gif");

        upload.addSucceededListener(event -> {
            String fileName = event.getFileName();

            try (InputStream inputStream = buffer.getInputStream(fileName);
                 ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                Thread.sleep(1000);
                byte[] byteBuffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(byteBuffer)) != -1) {
                    outputStream.write(byteBuffer, 0, bytesRead);
                }
                Thumbnail thumbnail = Thumbnail.builder()
                        .name(selectedProduct.getName() + "_" + selectedProduct.getThumbnails().size() + 1)
                        .image(outputStream.toByteArray())
                        .build();
                thumbnails.setItems(thumbnail);
                selectedProduct.getThumbnails().add(thumbnail);
            } catch (IOException e) {
                throw new RuntimeException(e);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });

        upload.addFailedListener(event -> {
            showErrorNotification("Some error happened uploading the file");
        });


        upload.setWidthFull();

        upload.addFileRemovedListener(event -> {

        });

        // Stretch the username field over 2 columns
        // Stretch the username field over 2 columns
        setColspan(sku, 2);
        setColspan(category, 2);
        setColspan(subcategory, 2);
        setColspan(description, 2);
        setColspan(name, 2);
        setColspan(horizontalLayout, 2);
        setColspan(prices, 2);
        setColspan(thumbnails, 2);
        setColspan(upload, 2);


        //add(sku, name , description, horizontalLayout, prices, thumbnailLayout, upload, buttonLayout);

        return new Component[] {sku, category, subcategory, name, description, horizontalLayout, prices, thumbnails, upload};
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
                selectedProduct.setThumbnails(new ArrayList<>(((ListDataProvider<Thumbnail>) thumbnails.getDataProvider()).getItems()));
                try {
                    productService.saveProduct(selectedProduct);
                    eventBusService.publishProductSaved(selectedProduct);
                    clearFields();
                    ProductsView productsView = lookupRootView();
                    if (productsView != null) {
                        productsView.initializeFilters();
                    }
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
        sku.setValue("");
        category.setValue(null);
        subcategory.setValue(null);
        name.setValue("");
        description.setValue("");
        prices.setItems(Collections.emptyList());
        upload.clearFileList();
        sku.setInvalid(false);
        category.setInvalid(false);
        subcategory.setInvalid(false);
        name.setInvalid(false);
        description.setInvalid(false);
        selectedProduct = productService.createProduct();
    }

    public void setSelectedProduct(Product selectedProduct) {
        this.selectedProduct = selectedProduct;
        this.backupProduct = SerializationUtils.clone(selectedProduct);
        if (selectedProduct.getSku() != null) {
            this.sku.setValue(selectedProduct.getSku());
            this.category.setValue(selectedProduct.getCategory());
            this.subcategory.setValue(selectedProduct.getSubcategory());
            this.name.setValue(selectedProduct.getName());
            this.description.setValue(selectedProduct.getDescription());
            this.prices.setItems(selectedProduct.getPrices());
            this.thumbnails.setItems(selectedProduct.getThumbnails());
        } else {
            this.sku.setValue("");
            this.category.setValue(null);
            this.subcategory.setValue(null);
            this.name.setValue("");
            this.description.setValue("");
            this.prices.setItems(new ArrayList<>());
            this.thumbnails.setItems(new ArrayList<>());
        }
    }

    private ProductsView lookupRootView() {
        Optional<Component> parent = getParent();

        if (parent.isPresent()) {
            Optional<Component> grandParent = parent.get().getParent();
            if (grandParent.isPresent()) {
                try {
                    ProductsView productsView = (ProductsView) grandParent.get();
                    return productsView;
                } catch (ClassCastException e) {
                    LOGGER.error(e.getMessage());
                }

            }
        }
        return null;
    }

}
