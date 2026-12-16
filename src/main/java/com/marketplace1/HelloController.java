package com.marketplace1;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.layout.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import java.io.File;
import java.io.InputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.Properties;
import java.net.URI;
import java.util.prefs.Preferences;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class HelloController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;

    private BorderPane mainLayout;
    private StackPane contentArea;
    private Button notificationsButton;
    private Button messagesButton;
    private Animation pageTransition;
    private Timeline chatRefreshTimeline;
    private Timeline badgeRefreshTimeline;
    private Timeline presenceRefreshTimeline;
    private String activeChatPresenceEmail;
    private String signedInPresenceEmail;
    private static final Preferences APPEARANCE = Preferences.userNodeForPackage(HelloController.class);
    private static final String ORIGINAL_INLINE_STYLE_KEY = "studentmarketplace.originalInlineStyle";

    // "ID: 1 | Title: X | Desc: Y ..." থেকে নির্দিষ্ট key-এর value বের করে
    static String field(String item, String key) {
        for (String part : item.split("\\|")) {
            String p = part.trim();
            if (p.startsWith(key + ":")) return p.substring(key.length() + 1).trim();
        }
        return "";
    }

    private static Double parseOptionalPrice(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try { double parsed = Double.parseDouble(value.trim().replace(",", "")); return Double.isFinite(parsed) && parsed >= 0 ? parsed : null; }
        catch (NumberFormatException ex) { return null; }
    }
    static int idOf(String item) {
        try { return Integer.parseInt(field(item, "ID")); } catch (NumberFormatException e) { return -1; }
    }

    private static String stars(int count) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count; i++) result.append('★');
        return result.toString();
    }

    private static StackPane icon(String name, double size, String color) {
        String path;
        switch (name) {
            case "cap": path = "M2 9 12 3l10 6-10 6L2 9zm4 3.2V17c3.8 2.8 8.2 2.8 12 0v-4.8l-6 3.6-6-3.6z"; break;
            case "user": path = "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm-8 9a8 8 0 0 1 16 0H4z"; break;
            case "bag": path = "M4 8h16l1 13H3L4 8zm4 0V6a4 4 0 0 1 8 0v2h-2V6a2 2 0 0 0-4 0v2H8z"; break;
            case "box": path = "M3 7 12 2l9 5v10l-9 5-9-5V7zm2 1v8l6 3.3v-8L5 8zm8 11.3 6-3.3V8l-6 3.3v8zM6.7 6.7l5.3 3 5.3-3L12 3.8l-5.3 2.9z"; break;
            case "plus": path = "M10 2h4v8h8v4h-8v8h-4v-8H2v-4h8z"; break;
            case "cart": path = "M2 3h3l2.2 12.2a2 2 0 0 0 2 1.8h9.3l3-9H6M9 21a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3zm9 0a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3z"; break;
            case "history": path = "M12 3a9 9 0 1 1-8.5 6H1l4-5 4 5H5.6A7 7 0 1 0 12 5V3zm-1 4h2v5l4 2-1 1.7-5-2.7V7z"; break;
            case "bell": path = "M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9zm-8 11h4a2 2 0 0 1-4 0z"; break;
            case "check": path = "M9 16.2 4.8 12l-1.4 1.4L9 19l12-12-1.4-1.4z"; break;
            case "logout": path = "M4 3h9v2H6v14h7v2H4V3zm12 4 5 5-5 5v-3H9v-4h7V7z"; break;
            case "trash": path = "M5 7h14l-1 14H6L5 7zm3-4h8l1 2h4v2H3V5h4l1-2zm1 6v9h2V9H9zm4 0v9h2V9h-2z"; break;
            case "book": path = "M4 4c3-1 6 0 8 2v15c-2-2-5-3-8-2V4zm16 0c-3-1-6 0-8 2v15c2-2 5-3 8-2V4z"; break;
            case "monitor": path = "M3 4h18v13H3V4zm7 15h4v2h4v1H6v-1h4v-2z"; break;
            case "chair": path = "M7 3h10v8H7V3zm-2 9h14v3H5v-3zm2 3h2v7H7v-7zm8 0h2v7h-2v-7z"; break;
            case "pencil": path = "M4 16.5 16.8 3.7a2.4 2.4 0 0 1 3.4 3.4L7.4 19.9 3 21l1-4.5zM14.8 5.7l3.5 3.5"; break;
            case "shirt": path = "M8 3 4 5l-3 5 4 2 2-3v12h10V9l2 3 4-2-3-5-4-2a5 5 0 0 1-8 0z"; break;
            case "sparkle": path = "m12 2 2.1 7.9L22 12l-7.9 2.1L12 22l-2.1-7.9L2 12l7.9-2.1L12 2zm8 13 .8 2.2L23 18l-2.2.8L20 21l-.8-2.2L17 18l2.2-.8L20 15z"; break;
            case "camera": path = "M8 4 6.5 7H4a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-2.5L16 4H8zm4 4a5 5 0 1 1 0 10 5 5 0 0 1 0-10zm0 2a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"; break;
            case "message": path = "M4 4h16a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H9l-5 3v-3a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zm2 5h12v2H6V9zm0 4h8v2H6v-2z"; break;
            case "palette": path = "M12 2a10 10 0 1 0 0 20h1.2a2.8 2.8 0 0 0 2.1-4.6c-.6-.7-.1-1.4.8-1.4H18a4 4 0 0 0 4-4C22 6.5 17.5 2 12 2zM6.5 12a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3-4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm5 0a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3 4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"; break;
            case "send": path = "M2 21 23 12 2 3l.1 7 15 2-15 2L2 21z"; break;
            case "shield": path = "M12 2 21 6v6c0 5.2-3.6 9.7-9 11-5.4-1.3-9-5.8-9-11V6l9-4zm0 3.2L6 7.5V12c0 3.8 2.4 7.2 6 8.5 3.6-1.3 6-4.7 6-8.5V7.5l-6-2.3z"; break;
            case "lock": path = "M6 10V7a6 6 0 0 1 12 0v3h2v12H4V10h2zm2 0h8V7a4 4 0 0 0-8 0v3z"; break;
            case "bookmark": path = "M6 3h12a1 1 0 0 1 1 1v18l-7-4-7 4V4a1 1 0 0 1 1-1z"; break;
            default: path = "M12 2 14 9 21 12 14 14 12 22 10 14 3 12 10 9z";
        }
        SVGPath shape = new SVGPath();
        shape.setContent(path);
        shape.setFill(Color.web(color));
        shape.setScaleX(size / 24.0);
        shape.setScaleY(size / 24.0);
        StackPane iconBox = new StackPane(shape);
        iconBox.setMinSize(size, size);
        iconBox.setPrefSize(size, size);
        iconBox.setMaxSize(size, size);
        return iconBox;
    }

    /** Selected Student Marketplace mark: a white shopping bag, Instagram-gradient shopping bag mark. */
    private static StackPane marketplaceLogo(double size) {
        StackPane logo = new StackPane();
        logo.setMinSize(size, size);
        logo.setPrefSize(size, size);
        logo.setMaxSize(size, size);
        logo.setStyle("-fx-background-color: linear-gradient(to bottom right, #833AB4, #E1306C, #F77737); -fx-background-radius: " + (size * 0.25) + ";");

        SVGPath bag = new SVGPath();
        bag.setContent("M4 8h16l1.5 13h-19L4 8zm4 0V6a4 4 0 0 1 8 0v2h-2V6a2 2 0 0 0-4 0v2H8z");
        bag.setFill(Color.WHITE);
        bag.setScaleX(size / 27.0);
        bag.setScaleY(size / 27.0);

        Label letter = new Label("S");
        letter.setStyle("-fx-font-size: " + (size * 0.39) + "px; -fx-font-weight: 900; -fx-text-fill: #29242E;");
        letter.setTranslateY(size * 0.04);

        Circle accent = new Circle(size * 0.07, Color.web("#FCAF45"));
        StackPane.setAlignment(accent, Pos.TOP_RIGHT);
        StackPane.setMargin(accent, new Insets(size * 0.10, size * 0.10, 0, 0));
        logo.getChildren().addAll(bag, letter, accent);
        return logo;
    }

    private static String categoryIcon(String category) {
        switch (category) {
            case "Books": return "book";
            case "Electronics": return "monitor";
            case "Furniture": return "chair";
            case "Stationery": return "pencil";
            case "Clothing": return "shirt";
            default: return "sparkle";
        }
    }

    /** Swap dashboard pages with a short, subtle fade and horizontal motion. */
    private void showPage(javafx.scene.Node page) {
        if (contentArea == null) return;
        if (pageTransition != null) pageTransition.stop();
        if (chatRefreshTimeline != null) { chatRefreshTimeline.stop(); chatRefreshTimeline = null; }
        if (activeChatPresenceEmail != null) { DatabaseHandler.updateChatPresence(activeChatPresenceEmail,true,false); activeChatPresenceEmail=null; }
        javafx.scene.Node visiblePage = page;
        boolean fixedPage = page.getStyleClass().contains("chat-page");
        if (!(page instanceof ScrollPane) && !fixedPage) {
            ScrollPane pageScroll = new ScrollPane(page);
            pageScroll.setFitToWidth(true);
            // Keep the page at its natural height so overflow produces a real vertical scrollbar.
            pageScroll.setFitToHeight(false);
            pageScroll.setPannable(true);
            pageScroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;-fx-border-color:transparent;");
            visiblePage = pageScroll;
        }
        contentArea.getChildren().setAll(visiblePage);
        applyAppearanceToNode(visiblePage);
        visiblePage.setOpacity(0);
        visiblePage.setTranslateX(12);

        FadeTransition fade = new FadeTransition(Duration.millis(190), visiblePage);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), visiblePage);
        slide.setFromX(12);
        slide.setToX(0);
        pageTransition = new ParallelTransition(fade, slide);
        pageTransition.play();
    }

    private static class ProductCell extends ListCell<String> {
        private final VBox cardContainer = new VBox(4);
        private final Label titleLabel = new Label();
        private final Label descLabel = new Label();
        private final Label priceLabel = new Label();
        private final Label categoryLabel = new Label();
        private final Label sellerLabel = new Label();
        private final Label listingStatusLabel = new Label();
        private final Label conditionLabel = new Label();
        private final Label listingStateLabel = new Label();
        private final ImageView photoView = new ImageView();
        private final StackPane photoPlaceholder = icon("camera", 26, "#918895");
        private final StackPane photoFrame = new StackPane();
        private final HBox topRow = new HBox();
        private final HBox badgeRow = new HBox(8);
        private final HBox bodyRow = new HBox(12);
        private final VBox textContent = new VBox(5);

        public ProductCell() {
            titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #2B242D;");
            priceLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #C13584;");
            descLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #716873;");
            descLabel.setWrapText(true);

            categoryLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #833AB4; -fx-background-color: #F5EAF2; -fx-padding: 2 6; -fx-background-radius: 4; -fx-font-weight: bold;");
            sellerLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #716873; -fx-background-color: #F5F1F5; -fx-padding: 2 6; -fx-background-radius: 4;");
            categoryLabel.setGraphicTextGap(5);
            sellerLabel.setGraphicTextGap(5);

            badgeRow.getChildren().addAll(categoryLabel, sellerLabel, conditionLabel, listingStatusLabel, listingStateLabel);

            HBox.setHgrow(titleLabel, Priority.ALWAYS);
            topRow.setSpacing(12);
            topRow.getChildren().addAll(titleLabel, priceLabel);

            cardContainer.setPadding(new Insets(12));
            cardContainer.setStyle("-fx-background-color: #ffffff; -fx-border-color: #E7E0E8; -fx-border-radius: 12px; -fx-background-radius: 12px; -fx-effect: dropshadow(three-pass-box, rgba(15, 23, 42, 0.05), 8, 0, 0, 2);");
            photoView.setFitWidth(104);
            photoView.setFitHeight(88);
            photoView.setPreserveRatio(true);
            photoView.setSmooth(true);
            photoFrame.setMinSize(112, 96);
            photoFrame.setPrefSize(112, 96);
            photoFrame.setMaxSize(112, 96);
            photoFrame.setStyle("-fx-background-color: #F5F1F5; -fx-background-radius: 9px;");
            photoFrame.getChildren().addAll(photoPlaceholder, photoView);
            textContent.getChildren().addAll(topRow, descLabel, badgeRow);
            HBox.setHgrow(textContent, Priority.ALWAYS);
            bodyRow.getChildren().addAll(photoFrame, textContent);
            cardContainer.getChildren().add(bodyRow);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                setText(null);
            } else {
                try {
                    String title = field(item, "Title");
                    String desc = field(item, "Desc");
                    String price = field(item, "Price");
                    String category = field(item, "Category");
                    if (category.isEmpty()) category = "General";
                    String seller = field(item, "Seller");
                    String imagePath = field(item, "Image");
                    String listingStatus = field(item, "Status");
                    if (listingStatus.isEmpty()) listingStatus = "Available";

                    titleLabel.setText(title);
                    descLabel.setText(desc);
                    priceLabel.setText("BDT " + price + ("Yes".equalsIgnoreCase(field(item,"Negotiable")) ? " · Negotiable" : ""));
                    categoryLabel.setText(category);
                    categoryLabel.setGraphic(icon(categoryIcon(category), 12, "#833AB4"));
                    sellerLabel.setText("Seller: " + seller);
                    sellerLabel.setGraphic(icon("user", 11, "#716873"));
                    conditionLabel.setText(field(item,"Condition").isEmpty()?"Good":field(item,"Condition"));
                    conditionLabel.setStyle("-fx-font-size:11px;-fx-text-fill:#5B4B5B;-fx-background-color:#F3EEF5;-fx-padding:2 7;-fx-background-radius:8;");
                    listingStatusLabel.setText(listingStatus);
                    listingStatusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: " + ("Reserved".equalsIgnoreCase(listingStatus) ? "#9A6700; -fx-background-color: #FFF4CC;" : "#16803C; -fx-background-color: #E9F8EF;") + " -fx-padding: 2 7; -fx-background-radius: 8; -fx-font-weight: bold;");
                    String state=field(item,"Listing"); listingStateLabel.setText("DRAFT".equals(state)?"Draft":"EXPIRED".equals(state)?"Expired":"");
                    listingStateLabel.setVisible(!listingStateLabel.getText().isEmpty()); listingStateLabel.setManaged(listingStateLabel.isVisible()); listingStateLabel.setStyle("-fx-font-size:11px;-fx-text-fill:#7441A6;-fx-background-color:#F3EAF8;-fx-padding:2 7;-fx-background-radius:8;");
                    if (imagePath.trim().isEmpty()) {
                        photoView.setImage(null);
                        photoView.setVisible(false);
                        photoPlaceholder.setVisible(true);
                    } else {
                        photoView.setVisible(true);
                        photoPlaceholder.setVisible(false);
                        Image productPhoto = new Image(Paths.get(imagePath).toAbsolutePath().toUri().toString(), 104, 88, true, true, true);
                        photoView.setImage(productPhoto);
                        photoPlaceholder.setVisible(productPhoto.isError());
                    }

                    setGraphic(cardContainer);
                } catch (Exception e) {
                    setText(item);
                    setGraphic(null);
                }
            }
        }
    }

    private static class NotificationCell extends ListCell<DatabaseHandler.Notification> {
        private final VBox card = new VBox(6);
        private final Label title = new Label();
        private final Label message = new Label();
        private final Label time = new Label();
        private final Label status = new Label();
        private final HBox heading = new HBox(10);
        private final Region spacer = new Region();

        NotificationCell() {
            title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #29242E;");
            message.setWrapText(true);
            message.setStyle("-fx-font-size: 12px; -fx-text-fill: #665D68;");
            time.setStyle("-fx-font-size: 11px; -fx-text-fill: #918895;");
            status.setText("NEW");
            status.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #29242E; -fx-background-color: #F6EDF8; -fx-background-radius: 99px; -fx-padding: 4 8;");
            HBox.setHgrow(spacer, Priority.ALWAYS);
            heading.getChildren().addAll(title, spacer, status);
            card.setPadding(new Insets(14, 16, 14, 16));
            card.getChildren().addAll(heading, message, time);
        }

        @Override
        protected void updateItem(DatabaseHandler.Notification notification, boolean empty) {
            super.updateItem(notification, empty);
            if (empty || notification == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            String type = notification.getType();
            boolean sold = "SOLD".equals(type);
            boolean savedAlert = type != null && type.startsWith("SAVED_");
            boolean signup = "ADMIN_NEW_USER".equals(type);
            title.setText(signup ? "New student joined" : sold ? "Your product was sold" : savedAlert ? ("SAVED_PRICE".equals(type) ? "Saved listing price changed" : "Saved listing status changed") : "Purchase confirmed");
            title.setGraphic(icon(signup ? "user" : sold ? "bag" : savedAlert ? "bookmark" : "cart", 15, signup ? "#833AB4" : sold ? "#833AB4" : "#C13584"));
            title.setGraphicTextGap(8);
            message.setText(notification.getProductName() + " — " + notification.getMessage());
            time.setText(signup ? "Account signup  ·  " + notification.getCreatedAt() : "Product #" + notification.getProductId() + "  ·  " + notification.getCreatedAt());
            status.setVisible(!notification.isRead());
            status.setManaged(!notification.isRead());
            card.setStyle(notification.isRead()
                    ? "-fx-background-color: #ffffff; -fx-border-color: #E7E0E8; -fx-border-radius: 12px; -fx-background-radius: 12px;"
                    : "-fx-background-color: #F6EDF8; -fx-border-color: #EBD5E5; -fx-border-radius: 12px; -fx-background-radius: 12px;");
            setGraphic(card);
            setText(null);
        }
    }

    @FXML
    protected void onLoginButtonClick() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password == null || password.isEmpty()) {
            showAlert("Missing login details", "Enter both your email and password to sign in.", AlertType.WARNING);
            return;
        }

        if (DatabaseHandler.loginUser(email, password)) {
            Stage stage = (Stage) emailField.getScene().getWindow();
            openMainDashboardLayout(stage, email);
        } else {
            showAlert("Error", "Invalid Email or Password!", AlertType.ERROR);
        }
    }

    private void openMainDashboardLayout(Stage stage, String userEmail) {
        mainLayout = new BorderPane();
        contentArea = new StackPane();
        contentArea.setPadding(new Insets(22));

        VBox sidebar = createSidebar(stage, userEmail);
        mainLayout.setLeft(sidebar);
        mainLayout.setCenter(contentArea);
        mainLayout.setBottom(createFooter());

        showViewProducts(userEmail);

        Scene scene = new Scene(mainLayout, 1080, 700);
        attachStyle(scene);

        stage.setTitle("Student Marketplace - Dashboard");
        stage.setScene(scene);
    }

    private HBox createFooter() {
        HBox footer = new HBox(15);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(8, 20, 8, 20));
        footer.getStyleClass().add("app-footer");

        Label copyright = new Label("© " + java.time.Year.now().getValue() + " Student Marketplace");
        copyright.getStyleClass().add("footer-copyright");
        Label creator = new Label("Created by Ratul Hasan"); creator.getStyleClass().add("footer-creator");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Hyperlink about = footerLink("About");
        about.setOnAction(e -> showFooterInfo("About Student Marketplace",
                "A campus marketplace for students to discover, list, and buy pre-loved essentials."));
        Hyperlink help = footerLink("Help & Safety");
        help.setOnAction(e -> showFooterInfo("Help & Safety",
                "Check item details before arranging an exchange. Never share your password. Use Report seller or Block seller from a product details page if something feels unsafe."));
        Hyperlink privacy = footerLink("Privacy");
        privacy.setOnAction(e -> showFooterInfo("Privacy",
                "Other students see seller names, not email addresses. You can manage blocked sellers or delete your account from Privacy & Safety in the sidebar."));
        Hyperlink terms = footerLink("Terms");
        terms.setOnAction(e -> showFooterInfo("Marketplace guidelines",
                "Post accurate descriptions and photos, list only items you may sell, and treat other students respectfully. Arrange exchanges carefully and follow your campus rules."));
        Hyperlink contact = footerLink("Contact Us");
        contact.setOnAction(e -> showFooterInfo("Contact Us",
                "For a safety concern, report the seller from the product details page. For account or technical help, contact your campus marketplace administrator."));

        Hyperlink developer = footerLink("Contact Developer");
        developer.setOnAction(e -> showDeveloperContact());
        footer.getChildren().addAll(copyright, creator, spacer, about, help, privacy, terms, contact, developer);
        return footer;
    }

    private void showDeveloperContact() {
        Properties contacts = new Properties();
        try (InputStream input = getClass().getResourceAsStream("/developer-contacts.properties")) { if (input != null) contacts.load(input); }
        catch (IOException ex) { ex.printStackTrace(); }
        Stage dialog = new Stage(); dialog.initOwner(contentArea.getScene().getWindow()); dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL); dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT); dialog.setTitle("Contact Developer");
        Label eyebrow = new Label("DEVELOPER"); eyebrow.getStyleClass().add("premium-modal-eyebrow");
        Label title = new Label("Created by Ratul Hasan"); title.getStyleClass().add("premium-modal-title");
        Label subtitle = new Label("Find the developer on these profiles."); subtitle.getStyleClass().add("premium-modal-subtitle");
        Button close = new Button("×"); close.getStyleClass().add("premium-modal-close"); close.setOnAction(e -> dialog.close()); Region spacer = new Region(); HBox.setHgrow(spacer,Priority.ALWAYS); HBox top = new HBox(eyebrow,spacer,close); top.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(8,top,title,subtitle); header.getStyleClass().add("premium-modal-header");
        VBox links = new VBox(10);
        String[][] profiles = {{"Facebook","facebook","https://www.facebook.com/"},{"Instagram","instagram","https://www.instagram.com/"},{"GitHub","github","https://github.com/"},{"LinkedIn","linkedin","https://www.linkedin.com/in/"},{"X","x","https://x.com/"}};
        for (String[] profile : profiles) { String value=contacts.getProperty(profile[1],"").trim(); if(value.isEmpty()) continue; String url=value.startsWith("http://")||value.startsWith("https://")?value:profile[2]+value.replace("@",""); Hyperlink link=new Hyperlink(profile[0]+"  ·  "+value); link.getStyleClass().add("footer-link"); link.setOnAction(e->{try{if(java.awt.Desktop.isDesktopSupported())java.awt.Desktop.getDesktop().browse(URI.create(url));}catch(Exception ex){showAlert("Could not open link","Copy this profile address: "+url,AlertType.INFORMATION);}}); links.getChildren().add(link); }
        if(links.getChildren().isEmpty()){Label note=new Label("Social profiles are not set yet. Add a username or profile URL in src/main/resources/developer-contacts.properties.");note.setWrapText(true);note.getStyleClass().add("premium-modal-note");links.getChildren().add(note);}
        VBox body=new VBox(14,links); body.getStyleClass().add("premium-modal-body"); VBox root=new VBox(header,body); root.getStyleClass().add("premium-modal-card"); Scene scene=new Scene(root,460,Math.max(190,130+links.getChildren().size()*38));scene.setFill(Color.TRANSPARENT);attachStyle(scene);dialog.setScene(scene);dialog.showAndWait();
    }

    private Hyperlink footerLink(String text) {
        Hyperlink link = new Hyperlink(text);
        link.getStyleClass().add("footer-link");
        return link;
    }

    private void showFooterInfo(String title, String message) {
        showAlert(title, message, AlertType.INFORMATION);
    }

    private VBox createSidebar(Stage stage, String userEmail) {
        VBox sidebar = new VBox(10);
        sidebar.setPrefWidth(238);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(20, 15, 20, 15));

        Label brand = new Label("Student Marketplace");
        brand.setGraphic(marketplaceLogo(30));
        brand.setGraphicTextGap(9);
        brand.getStyleClass().add("sidebar-brand");

        Label userLbl = new Label(userEmail);
        userLbl.setGraphic(icon("user", 13, "#F1C6D8"));
        userLbl.setGraphicTextGap(7);
        userLbl.getStyleClass().add("sidebar-user");

        Button btnView = createNavButton("View Products", "bag");
        Button btnSaved = createNavButton("Saved for Later", "bookmark");
        Button btnMyProds = createNavButton("My Products", "box");
        Button btnAdd = createNavButton("Add Product", "plus");
        Button btnPurchases = createNavButton("My Purchases", "cart");
        messagesButton = createNavButton("Messages", "message");
        updateMessagesButton(userEmail);
        Button btnSupport = createNavButton("Contact Admin", "message");
        Button btnAppearance = createNavButton("Appearance", "palette");
        Button btnProfile = createNavButton("Profile Settings", "user");
        notificationsButton = createNavButton("Notifications", "bell");
        updateNotificationButton(userEmail);
        signedInPresenceEmail=userEmail;DatabaseHandler.touchChatPresence(userEmail);
        if(presenceRefreshTimeline!=null)presenceRefreshTimeline.stop();
        presenceRefreshTimeline=new Timeline(new KeyFrame(Duration.seconds(15),event->DatabaseHandler.touchChatPresence(userEmail)));
        presenceRefreshTimeline.setCycleCount(Animation.INDEFINITE);presenceRefreshTimeline.play();
        if(badgeRefreshTimeline!=null)badgeRefreshTimeline.stop();
        badgeRefreshTimeline=new Timeline(new KeyFrame(Duration.seconds(5),event->{updateNotificationButton(userEmail);updateMessagesButton(userEmail);}));
        badgeRefreshTimeline.setCycleCount(Animation.INDEFINITE);badgeRefreshTimeline.play();
        Button btnSold = createNavButton("Sold History", "history");
        Button btnPrivacy = createNavButton("Privacy & Safety", "user");
        Button btnLogout = createNavButton("Logout", "logout");
        btnLogout.getStyleClass().add("nav-btn-logout");
        btnLogout.setGraphic(icon("logout", 17, "#ffffff"));

        btnView.setOnAction(e -> showViewProducts(userEmail));
        btnSaved.setOnAction(e -> showSavedProducts(userEmail));
        btnMyProds.setOnAction(e -> showMyProducts(userEmail));
        btnAdd.setOnAction(e -> showAddProduct(userEmail));
        btnPurchases.setOnAction(e -> showMyPurchases(userEmail));
        messagesButton.setOnAction(e -> showMessages(userEmail));
        btnSupport.setOnAction(e -> showContactAdmin(userEmail));
        btnAppearance.setOnAction(e -> showAppearance(userEmail));
        btnProfile.setOnAction(e -> showProfileSettings(userEmail));
        notificationsButton.setOnAction(e -> showNotifications(userEmail));
        btnSold.setOnAction(e -> showSoldHistory(userEmail));
        btnPrivacy.setOnAction(e -> showPrivacySafety(stage, userEmail));
        btnLogout.setOnAction(e -> openLoginWindow(stage));

        VBox navigationItems = new VBox(10);
        navigationItems.getChildren().addAll(btnView, btnAdd, btnMyProds, btnSaved,
                btnPurchases, messagesButton, btnSupport, notificationsButton, btnSold, btnAppearance, btnProfile, btnPrivacy);
        if (DatabaseHandler.isAdmin(userEmail)) {
            Button btnAdmin = createNavButton("Admin Panel", "monitor");
            btnAdmin.setOnAction(e -> showAdminPanel(userEmail));
            navigationItems.getChildren().add(btnAdmin);
        }

        ScrollPane navigationScroll = new ScrollPane(navigationItems);
        navigationScroll.getStyleClass().add("sidebar-nav-scroll");
        navigationScroll.setFitToWidth(true);
        navigationScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        navigationScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        navigationScroll.setMinHeight(0);
        VBox.setVgrow(navigationScroll, Priority.ALWAYS);

        sidebar.getChildren().addAll(brand, userLbl, new Separator(), navigationScroll, btnLogout);
        return sidebar;
    }

    private void updateNotificationButton(String userEmail) {
        if (notificationsButton != null) {
            int unread = DatabaseHandler.countUnreadNotifications(userEmail);
            notificationsButton.setText(unread == 0 ? "Notifications" : "Notifications (" + unread + ")");
        }
    }

    private void updateMessagesButton(String userEmail) {
        if(messagesButton==null)return;
        int unread=DatabaseHandler.countUnreadChatMessages(userEmail);
        messagesButton.setText(unread==0?"Messages":"Messages ("+unread+")");
    }

    private void showContactAdmin(String userEmail) {
        VBox page = new VBox(14);
        page.getStyleClass().add("dash-card");
        page.setPadding(new Insets(22));
        Label title = new Label("Private support"); title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Send a private message to the marketplace admin for account, listing, or safety questions.");
        subtitle.getStyleClass().add("dash-subtitle"); subtitle.setWrapText(true);
        ListView<DatabaseHandler.SupportMessage> thread = new ListView<>();
        thread.getStyleClass().add("support-thread");
        thread.setCellFactory(list -> new ListCell<DatabaseHandler.SupportMessage>() {
            private final VBox card = new VBox(5);
            private final HBox heading = new HBox(8);
            private final Label sender = new Label();
            private final Region spacer = new Region();
            private final Label timestamp = new Label();
            private final Label body = new Label();
            {
                sender.getStyleClass().add("support-sender"); timestamp.getStyleClass().add("support-time");
                body.getStyleClass().add("support-message-body"); body.setWrapText(true);
                HBox.setHgrow(spacer, Priority.ALWAYS); heading.getChildren().addAll(sender,spacer,timestamp);
                card.getChildren().addAll(heading,body); card.getStyleClass().add("support-message-card");
            }
            @Override protected void updateItem(DatabaseHandler.SupportMessage item, boolean empty) {
                super.updateItem(item,empty);
                if (empty || item==null) { setGraphic(null); setText(null); return; }
                sender.setText(item.mine ? "You" : "Marketplace Admin");
                timestamp.setText(formatChatTime(item.createdAt)); body.setText(item.message);
                card.getStyleClass().removeAll("support-outgoing","support-incoming");
                card.getStyleClass().add(item.mine ? "support-outgoing" : "support-incoming");
                setGraphic(card); setText(null);
            }
        });
        VBox.setVgrow(thread, Priority.ALWAYS);
        thread.setPlaceholder(chatPlaceholder("How can we help?", "Your support conversation is private and visible only to you and the admin."));
        TextArea message = new TextArea(); message.setPromptText("Write your question or request…");
        message.setWrapText(true); message.setPrefRowCount(2);
        message.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().length() <= 2000 ? change : null));
        Button send = new Button("Send privately"); send.getStyleClass().add("dash-btn-primary");
        send.setGraphic(icon("send",15,"#ffffff"));
        Runnable refresh = () -> { thread.getItems().setAll(DatabaseHandler.getSupportMessages(userEmail)); if (!thread.getItems().isEmpty()) thread.scrollTo(thread.getItems().size()-1); };
        send.setOnAction(event -> {
            if (message.getText().trim().isEmpty()) return;
            if (DatabaseHandler.sendSupportMessage(userEmail,"admin01@email.com",message.getText())) { message.clear(); refresh.run(); }
            else showAlert("Message not sent","The support message could not be saved. Try again.",AlertType.ERROR);
        });
        HBox compose = new HBox(10,message,send); compose.setAlignment(Pos.BOTTOM_RIGHT); HBox.setHgrow(message,Priority.ALWAYS);
        page.getChildren().addAll(title,subtitle,thread,compose);
        refresh.run(); showPage(page);
    }

    private void showProfileSettings(String userEmail) {
        DatabaseHandler.StudentProfile profile = DatabaseHandler.getStudentProfile(userEmail);
        if (profile == null) { showAlert("Profile unavailable", "Could not load your profile details.", AlertType.ERROR); return; }
        VBox page = new VBox(16); page.getStyleClass().add("dash-card"); page.setPadding(new Insets(26));
        Label title = new Label("Profile settings"); title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Keep your student profile current. Your email and contact details stay private."); subtitle.getStyleClass().add("dash-subtitle");
        ImageView avatar = new ImageView(); avatar.setFitWidth(92); avatar.setFitHeight(92); avatar.setPreserveRatio(true);
        StackPane avatarFallback=icon("user",34,"#C13584");
        StackPane avatarFrame = new StackPane(avatarFallback,avatar); avatarFrame.setMinSize(104,104); avatarFrame.setMaxSize(104,104); avatarFrame.setStyle("-fx-background-color:#F5EAF2;-fx-background-radius:52px;");
        String[] imagePath = {profile.imagePath};
        Runnable showPhoto = () -> { if (imagePath[0] != null && !imagePath[0].trim().isEmpty() && Files.exists(Paths.get(imagePath[0]))) { avatar.setImage(new Image(Paths.get(imagePath[0]).toUri().toString(),92,92,true,true)); avatar.setVisible(true); avatarFallback.setVisible(false); } else { avatar.setImage(null); avatar.setVisible(false); avatarFallback.setVisible(true); } };
        showPhoto.run();
        Button photoButton = new Button("Choose profile photo"); photoButton.getStyleClass().add("dash-btn-secondary");
        Button removePhoto = new Button("Remove"); removePhoto.getStyleClass().add("dash-btn-secondary");
        photoButton.setOnAction(e -> { FileChooser chooser=new FileChooser(); chooser.setTitle("Choose profile photo"); chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images","*.png","*.jpg","*.jpeg","*.gif","*.webp")); File chosen=chooser.showOpenDialog(contentArea.getScene().getWindow()); if(chosen!=null){String copied=copyProductPhoto(chosen);if(copied!=null){imagePath[0]=copied;showPhoto.run();}} });
        removePhoto.setOnAction(e -> { imagePath[0]=null; showPhoto.run(); });
        HBox photoRow=new HBox(16,avatarFrame,new VBox(10,new Label("Profile photo"),new HBox(8,photoButton,removePhoto))); photoRow.setAlignment(Pos.CENTER_LEFT);
        TextField name=new TextField(profile.name); name.setPromptText("Full name");
        TextField studentId=new TextField(profile.studentId); studentId.setPromptText("Student ID");
        TextField email=new TextField(profile.email); email.setEditable(false); email.setFocusTraversable(false);
        TextField phone=new TextField(profile.phone); phone.setPromptText("Phone (private)");
        TextField campus=new TextField(profile.campus); campus.setPromptText("University / campus");
        TextField department=new TextField(profile.department); department.setPromptText("Department / major");
        TextField year=new TextField(profile.studyYear); year.setPromptText("Study year");
        TextField location=new TextField(profile.location); location.setPromptText("Preferred campus meetup area");
        TextArea bio=new TextArea(profile.bio); bio.setPromptText("A short introduction (optional)"); bio.setPrefRowCount(3); bio.setWrapText(true);
        GridPane grid=new GridPane(); grid.setHgap(14); grid.setVgap(12); grid.add(labelled("Full name",name),0,0);grid.add(labelled("Student ID",studentId),1,0);grid.add(labelled("Account email (private)",email),0,1);grid.add(labelled("Phone (private)",phone),1,1);grid.add(labelled("University / campus",campus),0,2);grid.add(labelled("Department / major",department),1,2);grid.add(labelled("Study year",year),0,3);grid.add(labelled("Meetup area",location),1,3);grid.add(labelled("About you",bio),0,4,2,1);ColumnConstraints col1=new ColumnConstraints();col1.setPercentWidth(50);col1.setHgrow(Priority.ALWAYS);ColumnConstraints col2=new ColumnConstraints();col2.setPercentWidth(50);col2.setHgrow(Priority.ALWAYS);grid.getColumnConstraints().addAll(col1,col2);
        Label privacy=new Label("Only your display name is shown in marketplace listings. Email, phone, student ID, and other profile details are not shown to other students.");privacy.setWrapText(true);privacy.getStyleClass().add("dash-subtitle");
        Button save=new Button("Save profile");save.getStyleClass().add("dash-btn-primary");save.setGraphic(icon("check",15,"#ffffff"));save.setOnAction(e->{if(DatabaseHandler.updateStudentProfile(userEmail,name.getText(),studentId.getText(),phone.getText(),campus.getText(),department.getText(),year.getText(),location.getText(),bio.getText(),imagePath[0])){showAlert("Profile saved","Your profile details have been updated.",AlertType.INFORMATION);showProfileSettings(userEmail);}else showAlert("Could not save profile","Check that your name and student ID are valid and not already used. Try again.",AlertType.WARNING);});
        page.getChildren().addAll(title,subtitle,photoRow,grid,privacy,save);showPage(page);
    }
    private void showAppearance(String userEmail) {
        VBox page = new VBox(18);
        page.getStyleClass().add("dash-card");
        page.setPadding(new Insets(24));

        Label title = new Label("Appearance");
        title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Make your marketplace feel like yours. Your choice is saved on this computer.");
        subtitle.getStyleClass().add("dash-subtitle");

        Label modeHeading = new Label("Display mode");
        modeHeading.getStyleClass().add("appearance-section-title");
        ToggleGroup modeGroup = new ToggleGroup();
        ToggleButton lightMode = new ToggleButton("☀  Light");
        ToggleButton darkMode = new ToggleButton("☾  Dark");
        lightMode.getStyleClass().add("appearance-mode-choice");
        darkMode.getStyleClass().add("appearance-mode-choice");
        lightMode.setToggleGroup(modeGroup);
        darkMode.setToggleGroup(modeGroup);
        String activeMode = APPEARANCE.get("mode", "light");
        ("dark".equals(activeMode) ? darkMode : lightMode).setSelected(true);
        HBox modeChoices = new HBox(12, lightMode, darkMode);
        modeChoices.setAlignment(Pos.CENTER_LEFT);

        Label accentHeading = new Label("Accent color");
        accentHeading.getStyleClass().add("appearance-section-title");
        Label accentHint = new Label("Choose the highlight color used for key actions and chat bubbles.");
        accentHint.getStyleClass().add("dash-subtitle");
        HBox accentChoices = new HBox(10);
        accentChoices.setAlignment(Pos.CENTER_LEFT);
        ToggleGroup accentGroup = new ToggleGroup();
        String[] accentIds = {"instagram", "violet", "rose", "sunset"};
        String[] accentNames = {"Instagram", "Violet", "Rose", "Sunset"};
        String selectedAccent = APPEARANCE.get("accent", "instagram");
        if ("forest".equals(selectedAccent) || "emerald".equals(selectedAccent)) selectedAccent = "instagram";
        if ("lime".equals(selectedAccent)) selectedAccent = "sunset";
        if ("ocean".equals(selectedAccent)) selectedAccent = "violet";
        if ("coral".equals(selectedAccent)) selectedAccent = "rose";
        for (int i = 0; i < accentIds.length; i++) {
            ToggleButton choice = new ToggleButton(accentNames[i]);
            choice.getStyleClass().addAll("appearance-accent-choice", "swatch-" + accentIds[i]);
            choice.setToggleGroup(accentGroup);
            choice.setUserData(accentIds[i]);
            if (accentIds[i].equals(selectedAccent)) choice.setSelected(true);
            choice.setOnAction(event -> {
                if (!choice.isSelected()) return;
                APPEARANCE.put("accent", (String) choice.getUserData());
                if (mainLayout != null && mainLayout.getScene() != null) applyAppearance(mainLayout.getScene());
            });
            accentChoices.getChildren().add(choice);
        }

        VBox preview = new VBox(12);
        preview.getStyleClass().add("appearance-preview");
        Label previewTitle = new Label("A little preview");
        previewTitle.getStyleClass().add("appearance-section-title");
        HBox previewRow = new HBox(12);
        previewRow.setAlignment(Pos.CENTER_LEFT);
        Label previewCard = new Label("Your messages look clear and easy to follow.");
        previewCard.setWrapText(true);
        previewCard.getStyleClass().add("appearance-preview-card");
        Label previewBubble = new Label("See you at the campus gate!");
        previewBubble.getStyleClass().addAll("chat-preview-bubble", "chat-bubble-outgoing");
        previewRow.getChildren().addAll(previewCard, previewBubble);
        preview.getChildren().addAll(previewTitle, previewRow);

        lightMode.setOnAction(event -> {
            if (!lightMode.isSelected()) return;
            APPEARANCE.put("mode", "light");
            if (mainLayout != null && mainLayout.getScene() != null) applyAppearance(mainLayout.getScene());
        });
        darkMode.setOnAction(event -> {
            if (!darkMode.isSelected()) return;
            APPEARANCE.put("mode", "dark");
            if (mainLayout != null && mainLayout.getScene() != null) applyAppearance(mainLayout.getScene());
        });

        page.getChildren().addAll(title, subtitle, new Separator(), modeHeading, modeChoices,
                new Separator(), accentHeading, accentHint, accentChoices, preview);
        showPage(page);
    }

    private void applyAppearance(Scene scene) {
        if (scene == null || scene.getRoot() == null) return;
        Parent root = scene.getRoot();
        boolean dark = "dark".equals(APPEARANCE.get("mode", "light"));
        String accent = APPEARANCE.get("accent", "instagram");
        if ("forest".equals(accent) || "emerald".equals(accent)) accent = "instagram";
        if ("lime".equals(accent)) accent = "sunset";
        if ("ocean".equals(accent)) accent = "violet";
        if ("coral".equals(accent)) accent = "rose";
        if (!java.util.Arrays.asList("instagram", "violet", "rose", "sunset").contains(accent)) accent = "instagram";
        root.getStyleClass().removeAll("theme-light", "theme-dark", "accent-violet", "accent-ocean", "accent-rose", "accent-emerald", "accent-forest", "accent-lime", "accent-coral", "accent-instagram", "accent-sunset");
        root.getStyleClass().add(dark ? "theme-dark" : "theme-light");
        root.getStyleClass().add("accent-" + accent);
        scene.setFill(Color.web(dark ? "#151218" : "#FCFAF8"));
        applyAppearanceToNode(root);
    }

    private void applyAppearanceToNode(Node node) {
        if (node == null) return;
        boolean dark = "dark".equals(APPEARANCE.get("mode", "light"));
        Map<Object, Object> properties = node.getProperties();
        if (!properties.containsKey(ORIGINAL_INLINE_STYLE_KEY)) properties.put(ORIGINAL_INLINE_STYLE_KEY, node.getStyle());
        String original = (String) properties.get(ORIGINAL_INLINE_STYLE_KEY);
        node.setStyle(dark ? toDarkInlineStyle(original) : original);
        if (node instanceof Parent) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) applyAppearanceToNode(child);
        }
    }

    private String toDarkInlineStyle(String style) {
        if (style == null || style.isEmpty()) return style;
        Map<String, String> backgrounds = new HashMap<>();
        backgrounds.put("white", "#211C24"); backgrounds.put("#ffffff", "#211C24"); backgrounds.put("#fff", "#211C24");
        backgrounds.put("#fcfaf8", "#151218"); backgrounds.put("#f5f1f5", "#2A232D");
        backgrounds.put("#f6edf8", "#392939"); backgrounds.put("#f1e3f0", "#422D42");
        backgrounds.put("#fceaf0", "#39232B"); backgrounds.put("#f7dce7", "#49303B");
        Map<String, String> borders = new HashMap<>();
        borders.put("#e7e0e8", "#3B303E"); borders.put("#e5dde6", "#3B303E");
        borders.put("#e8e2e9", "#3B303E"); borders.put("#ebd5e5", "#56364D");
        Map<String, String> textColors = new HashMap<>();
        textColors.put("#1d3028", "#F3EDF2"); textColors.put("#29242e", "#F3EDF2");
        textColors.put("#2b242d", "#F3EDF2"); textColors.put("#39333c", "#E8DDE8");
        textColors.put("#514650", "#E8DDE8"); textColors.put("#665d68", "#BDB1BE");
        textColors.put("#716873", "#BDB1BE"); textColors.put("#918895", "#AA9EAC");
        textColors.put("#c13584", "#F1C6D8"); textColors.put("#e1306c", "#F8B4C8");
        return replaceStyleProperty(replaceStyleProperty(replaceStyleProperty(style, "-fx-background-color", backgrounds),
                "-fx-border-color", borders), "-fx-text-fill", textColors);
    }
    private String replaceStyleProperty(String style, String property, Map<String, String> values) {
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("(?i)(" + java.util.regex.Pattern.quote(property) + "\\s*:\\s*)([^;]+)");
        java.util.regex.Matcher matcher = pattern.matcher(style);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String value = matcher.group(2).trim();
            String replacement = values.get(value.toLowerCase(java.util.Locale.ROOT));
            matcher.appendReplacement(result, java.util.regex.Matcher.quoteReplacement(matcher.group(1) + (replacement == null ? value : replacement)));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private Button createNavButton(String text, String iconName) {
        Button btn = new Button(text);
        btn.setGraphic(icon(iconName, 17, "#E5DDE6"));
        btn.setGraphicTextGap(12);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.getStyleClass().add("nav-btn");
        return btn;
    }

    private List<String> interleaveProductsBySeller(List<String> products) {
        java.util.Map<String, List<String>> bySeller = new java.util.LinkedHashMap<>();
        for (String product : products) {
            String seller = field(product, "Seller").trim().toLowerCase(java.util.Locale.ROOT);
            if (seller.isEmpty()) seller = "unknown-" + idOf(product);
            bySeller.computeIfAbsent(seller, key -> new ArrayList<>()).add(product);
        }
        List<String> sellers = new ArrayList<>(bySeller.keySet());
        java.util.Collections.shuffle(sellers);
        for (List<String> sellerProducts : bySeller.values()) java.util.Collections.shuffle(sellerProducts);
        List<String> mixed = new ArrayList<>(products.size());
        String previousSeller = null;
        while (!sellers.isEmpty()) {
            java.util.Collections.shuffle(sellers);
            if (sellers.size() > 1 && sellers.get(0).equals(previousSeller)) java.util.Collections.rotate(sellers, -1);
            List<String> exhausted = new ArrayList<>();
            for (String seller : sellers) {
                List<String> sellerProducts = bySeller.get(seller);
                mixed.add(sellerProducts.remove(sellerProducts.size() - 1));
                previousSeller = seller;
                if (sellerProducts.isEmpty()) exhausted.add(seller);
            }
            sellers.removeAll(exhausted);
        }
        return mixed;
    }
    private void showViewProducts(String userEmail) {
        VBox box = new VBox(16);
        box.getStyleClass().add("dash-card");
        box.setPadding(new Insets(22));

        HBox headingRow=new HBox(12);headingRow.setAlignment(Pos.CENTER_LEFT);
        VBox headingText=new VBox(4);
        Label title = new Label("Discover your next great find");title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Pre-loved essentials, shared by students on your campus.");subtitle.getStyleClass().add("dash-subtitle");
        headingText.getChildren().addAll(title,subtitle);Region headingSpacer=new Region();HBox.setHgrow(headingSpacer,Priority.ALWAYS);
        Label resultCount=new Label();resultCount.getStyleClass().add("product-count-pill");headingRow.getChildren().addAll(headingText,headingSpacer,resultCount);

        TextField searchField = new TextField();
        searchField.setPromptText("Search products, categories, or sellers...");
        searchField.getStyleClass().add("product-search-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        Button clearFilters = new Button("Clear filters");
        clearFilters.getStyleClass().add("product-filter-reset");
        HBox searchRow = new HBox(10, searchField, clearFilters);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        searchRow.getStyleClass().add("product-search-row");

        String[] categories = {"All categories", "Books", "Electronics", "Fashion", "Accessories", "Furniture", "Stationery", "Clothing", "Others", "General"};
        String[] selectedCategory = {"All categories"};
        FlowPane categoryChips = new FlowPane(8, 8);
        categoryChips.getStyleClass().add("product-category-row");
        List<ToggleButton> categoryButtons = new ArrayList<>();
        ToggleGroup categoryGroup = new ToggleGroup();
        for (String categoryName : categories) {
            ToggleButton chip = new ToggleButton(categoryName);
            chip.setToggleGroup(categoryGroup);
            chip.getStyleClass().add("product-category-chip");
            if (!"All categories".equals(categoryName)) chip.setGraphic(icon(categoryIcon(categoryName), 13, "#833AB4"));
            chip.setSelected("All categories".equals(categoryName));
            categoryButtons.add(chip);
            categoryChips.getChildren().add(chip);
        }

        ComboBox<String> filterStatus = new ComboBox<>();
        filterStatus.getItems().addAll("Any status", "Available", "Reserved");
        filterStatus.setValue("Any status");
        filterStatus.getStyleClass().add("product-filter-control");
        TextField minPrice = new TextField(); minPrice.setPromptText("Min BDT"); minPrice.setPrefWidth(112); minPrice.getStyleClass().add("product-filter-control");
        TextField maxPrice = new TextField(); maxPrice.setPromptText("Max BDT"); maxPrice.setPrefWidth(112); maxPrice.getStyleClass().add("product-filter-control");
        ComboBox<String> sortBy = new ComboBox<>();
        sortBy.getItems().addAll("Mixed sellers", "Newest first", "Price: low to high", "Price: high to low", "Name: A to Z");
        sortBy.setValue("Mixed sellers");
        sortBy.getStyleClass().add("product-filter-control");
        FlowPane advancedFilters = new FlowPane(9, 8, filterStatus, minPrice, maxPrice, sortBy);
        advancedFilters.getStyleClass().add("product-advanced-filters");
        advancedFilters.setAlignment(Pos.CENTER_LEFT);
        VBox filterPanel = new VBox();
        filterPanel.getStyleClass().add("product-filter-panel");
        VBox filterStack = new VBox(11, searchRow, categoryChips, advancedFilters);
        filterStack.getStyleClass().add("product-filter-stack");
        filterStack.setMaxWidth(Double.MAX_VALUE);
        filterPanel.getChildren().add(filterStack);

        GridPane productGrid=new GridPane();productGrid.getStyleClass().add("product-market-grid");productGrid.setHgap(16);productGrid.setVgap(17);productGrid.setAlignment(Pos.TOP_LEFT);productGrid.setMinWidth(0);productGrid.setMaxWidth(Double.MAX_VALUE);
        int[] activeColumnCount = {4};
        for (int columnIndex = 0; columnIndex < activeColumnCount[0]; columnIndex++) {
            ColumnConstraints column = new ColumnConstraints(); column.setPercentWidth(100.0 / activeColumnCount[0]);
            column.setHgrow(Priority.ALWAYS); column.setFillWidth(true); column.setMinWidth(0);
            productGrid.getColumnConstraints().add(column);
        }
        Label emptyTitle=new Label("No listings match these filters");emptyTitle.getStyleClass().add("product-grid-empty-title");Label emptySubtitle=new Label("Try another search or clear one of the filters.");emptySubtitle.getStyleClass().add("product-grid-empty-subtitle");VBox emptyState=new VBox(7,icon("bag",24,"#833AB4"),emptyTitle,emptySubtitle);emptyState.getStyleClass().add("product-grid-empty");emptyState.setAlignment(Pos.CENTER);emptyState.setMinHeight(300);
        StackPane gridHost=new StackPane(productGrid,emptyState);gridHost.getStyleClass().add("product-grid-host");VBox.setVgrow(gridHost,Priority.ALWAYS);
        List<String> allProducts=interleaveProductsBySeller(DatabaseHandler.getAllProducts(userEmail));
        final Runnable[] applyFilters=new Runnable[1];
        applyFilters[0]=()->{
            String searchText=searchField.getText()==null?"":searchField.getText().trim().toLowerCase(java.util.Locale.ROOT);String selectedStatus=filterStatus.getValue();Double min=parseOptionalPrice(minPrice.getText()),max=parseOptionalPrice(maxPrice.getText());List<String> filtered=new ArrayList<>();
            for(String product:allProducts){boolean matchesSearch=product.toLowerCase(java.util.Locale.ROOT).contains(searchText);boolean matchesCategory="All categories".equals(selectedCategory[0])||field(product,"Category").equalsIgnoreCase(selectedCategory[0]);boolean matchesStatus="Any status".equals(selectedStatus)||field(product,"Status").equalsIgnoreCase(selectedStatus);Double price=parseOptionalPrice(field(product,"Price"));boolean matchesPrice=price!=null&&(min==null||price>=min)&&(max==null||price<=max);if(matchesSearch&&matchesCategory&&matchesStatus&&matchesPrice)filtered.add(product);}
            String sort=sortBy.getValue();if("Price: low to high".equals(sort))filtered.sort(java.util.Comparator.comparingDouble(p->parseOptionalPrice(field(p,"Price"))==null?0:parseOptionalPrice(field(p,"Price"))));else if("Price: high to low".equals(sort))filtered.sort((a,b)->Double.compare(parseOptionalPrice(field(b,"Price"))==null?0:parseOptionalPrice(field(b,"Price")),parseOptionalPrice(field(a,"Price"))==null?0:parseOptionalPrice(field(a,"Price"))));else if("Name: A to Z".equals(sort))filtered.sort(java.util.Comparator.comparing(p->field(p,"Title").toLowerCase(java.util.Locale.ROOT)));
            productGrid.getChildren().clear();for(int productIndex=0;productIndex<filtered.size();productIndex++){String product=filtered.get(productIndex);VBox card=createMarketplaceProductCard(product,userEmail,()->{showPaymentCheckout(product,userEmail,()->{allProducts.remove(product);applyFilters[0].run();updateNotificationButton(userEmail);});});int column=productIndex%activeColumnCount[0];int row=productIndex/activeColumnCount[0];GridPane.setHgrow(card,Priority.ALWAYS);GridPane.setFillWidth(card,true);productGrid.add(card,column,row);}
            resultCount.setText(filtered.size()+ (filtered.size()==1?" listing":" listings"));emptyState.setVisible(filtered.isEmpty());emptyState.setManaged(filtered.isEmpty());productGrid.setVisible(!filtered.isEmpty());productGrid.setManaged(!filtered.isEmpty());
        };
        for (ToggleButton chip : categoryButtons) chip.setOnAction(e -> { selectedCategory[0] = chip.getText(); refreshCategoryChipIcons(categoryButtons); applyFilters[0].run(); });
        clearFilters.setOnAction(e -> {
            searchField.clear(); filterStatus.setValue("Any status"); minPrice.clear(); maxPrice.clear(); sortBy.setValue("Mixed sellers");
            categoryButtons.get(0).setSelected(true); selectedCategory[0] = "All categories"; refreshCategoryChipIcons(categoryButtons); applyFilters[0].run();
        });
        searchField.textProperty().addListener((o,a,b)->applyFilters[0].run());filterStatus.setOnAction(e->applyFilters[0].run());minPrice.textProperty().addListener((o,a,b)->applyFilters[0].run());maxPrice.textProperty().addListener((o,a,b)->applyFilters[0].run());sortBy.setOnAction(e->applyFilters[0].run());
        productGrid.widthProperty().addListener((obs, oldWidth, newWidth) -> {
            double width = newWidth.doubleValue();
            int columns = width >= 1220 ? 4 : width >= 900 ? 3 : width >= 570 ? 2 : 1;
            if (columns == activeColumnCount[0]) return;
            activeColumnCount[0] = columns;
            productGrid.getColumnConstraints().clear();
            for (int i = 0; i < columns; i++) {
                ColumnConstraints constraint = new ColumnConstraints(); constraint.setPercentWidth(100.0 / columns);
                constraint.setHgrow(Priority.ALWAYS); constraint.setFillWidth(true); constraint.setMinWidth(0);
                productGrid.getColumnConstraints().add(constraint);
            }
            applyFilters[0].run();
        });
        applyFilters[0].run();
        box.getChildren().addAll(headingRow,filterPanel,gridHost);showPage(box);
    }

    private void refreshCategoryChipIcons(List<ToggleButton> buttons) {
        for (ToggleButton button : buttons) {
            String category = button.getText();
            if (!"All categories".equals(category)) {
                button.setGraphic(icon(categoryIcon(category), 13, button.isSelected() ? "#FFFFFF" : "#833AB4"));
            }
        }
    }

    private VBox createMarketplaceProductCard(String product,String userEmail,Runnable onBuy) {
        VBox card=new VBox(9);card.getStyleClass().add("product-market-card");card.setMinWidth(0);card.setPrefWidth(0);card.setMaxWidth(Double.MAX_VALUE);card.setPrefHeight(405);card.setMinHeight(390);card.setMaxHeight(Double.MAX_VALUE);
        StackPane imageFrame=new StackPane();imageFrame.getStyleClass().add("product-market-photo");imageFrame.setMinHeight(158);imageFrame.setPrefHeight(158);imageFrame.setMaxHeight(158);imageFrame.setMaxWidth(Double.MAX_VALUE);javafx.scene.shape.Rectangle imageClip=new javafx.scene.shape.Rectangle();imageClip.widthProperty().bind(imageFrame.widthProperty());imageClip.heightProperty().bind(imageFrame.heightProperty());imageClip.setArcWidth(24);imageClip.setArcHeight(24);imageFrame.setClip(imageClip);
        ImageView photo=new ImageView();photo.setPreserveRatio(false);photo.setSmooth(true);photo.setFitHeight(158);photo.setFitWidth(250);
        Runnable[] cropPhoto = {() -> { Image image = photo.getImage(); double w = imageFrame.getWidth(), h = imageFrame.getHeight(); if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0 || w <= 0 || h <= 0) return; double sourceRatio = image.getWidth() / image.getHeight(), targetRatio = w / h; if (sourceRatio > targetRatio) { double cropWidth = image.getHeight() * targetRatio; photo.setViewport(new javafx.geometry.Rectangle2D((image.getWidth() - cropWidth) / 2, 0, cropWidth, image.getHeight())); } else { double cropHeight = image.getWidth() / targetRatio; photo.setViewport(new javafx.geometry.Rectangle2D(0, (image.getHeight() - cropHeight) / 2, image.getWidth(), cropHeight)); } photo.setFitWidth(w); photo.setFitHeight(h); }};
        imageFrame.widthProperty().addListener((o,oldWidth,newWidth)->cropPhoto[0].run());
        StackPane placeholder=icon("camera",28,"#A99EAA");String imagePath=field(product,"Image");if(!imagePath.isEmpty()){try{Image image=new Image(Paths.get(imagePath).toAbsolutePath().toUri().toString(),0,0,true,true,true);photo.setImage(image);placeholder.setVisible(image.isError());image.progressProperty().addListener((o,oldProgress,newProgress)->{if(newProgress.doubleValue()>=1){placeholder.setVisible(image.isError());cropPhoto[0].run();}});}catch(Exception ignored){placeholder.setVisible(true);}}else placeholder.setVisible(true);
        Label category=new Label(field(product,"Category").isEmpty()?"General":field(product,"Category"));category.getStyleClass().add("product-market-category");
        Button save=new Button();boolean isSaved=DatabaseHandler.isProductSaved(userEmail,idOf(product));save.setGraphic(icon("bookmark",15,isSaved?"#C13584":"#716873"));save.getStyleClass().add("product-market-save");save.setTooltip(new Tooltip(isSaved?"Remove from saved":"Save for later"));
        StackPane.setAlignment(category,Pos.TOP_LEFT);StackPane.setMargin(category,new Insets(10));StackPane.setAlignment(save,Pos.TOP_RIGHT);StackPane.setMargin(save,new Insets(8));imageFrame.getChildren().addAll(placeholder,photo,category,save);
        Label name=new Label(field(product,"Title"));name.getStyleClass().add("product-market-title");name.setWrapText(true);name.setMaxHeight(42);name.setTooltip(new Tooltip(name.getText()));
        Label price=new Label("৳ "+field(product,"Price"));price.getStyleClass().add("product-market-price");
        HBox priceRow=new HBox(7,price);priceRow.setAlignment(Pos.CENTER_LEFT);
        if("Yes".equalsIgnoreCase(field(product,"Negotiable"))){Label negotiable=new Label("Negotiable");negotiable.getStyleClass().add("product-market-negotiable");priceRow.getChildren().add(negotiable);}
        VBox titlePrice=new VBox(4,name,priceRow);titlePrice.setMaxWidth(Double.MAX_VALUE);
        Label description=new Label(field(product,"Desc"));description.getStyleClass().add("product-market-description");description.setWrapText(true);description.setMaxHeight(32);
        Label seller=new Label("Seller · "+field(product,"Seller"));seller.setGraphic(icon("user",12,"#756C76"));seller.getStyleClass().add("product-market-seller");seller.setMaxWidth(Double.MAX_VALUE);seller.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        Label condition=new Label(field(product,"Condition").isEmpty()?"Good":field(product,"Condition"));condition.getStyleClass().add("product-market-chip");
        Label availability=new Label(field(product,"Status").isEmpty()?"Available":field(product,"Status"));availability.getStyleClass().add("product-market-availability");if("Reserved".equalsIgnoreCase(availability.getText()))availability.getStyleClass().add("is-reserved");
        HBox meta=new HBox(7,condition,availability);meta.setAlignment(Pos.CENTER_LEFT);
        Button details=new Button("View details");details.getStyleClass().addAll("dash-btn-secondary","product-market-action");details.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(details,Priority.ALWAYS);details.setOnAction(e->showProductDetails(product,userEmail));
        Button buy=new Button("Buy");buy.getStyleClass().addAll("dash-btn-primary","product-market-action");buy.setGraphic(icon("cart",14,"#ffffff"));buy.setDisable("Reserved".equalsIgnoreCase(field(product,"Status"))||DatabaseHandler.isSeller(idOf(product),userEmail));if(DatabaseHandler.isSeller(idOf(product),userEmail))buy.setText("Your listing");else if("Reserved".equalsIgnoreCase(field(product,"Status")))buy.setText("Reserved");buy.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(buy,Priority.ALWAYS);buy.setOnAction(e->{if(!DatabaseHandler.isSeller(idOf(product),userEmail))onBuy.run();});
        save.setOnAction(e->{boolean nowSaved=DatabaseHandler.isProductSaved(userEmail,idOf(product));if(DatabaseHandler.setProductSaved(userEmail,idOf(product),!nowSaved)){save.setGraphic(icon("bookmark",15,nowSaved?"#716873":"#C13584"));save.setTooltip(new Tooltip(nowSaved?"Save for later":"Remove from saved"));}else showAlert("Could not save listing","This listing may no longer be available.",AlertType.WARNING);});
        HBox actions=new HBox(8,details,buy);actions.setAlignment(Pos.CENTER);card.getChildren().addAll(imageFrame,titlePrice,description,meta,seller,actions);return card;
    }

    private void showPaymentCheckout(String product, String buyerEmail, Runnable onReserved) {
        int productId = idOf(product);
        if (!DatabaseHandler.isProductAvailableTo(productId, buyerEmail) || DatabaseHandler.isSeller(productId, buyerEmail)) {
            showAlert("Listing unavailable", "This item is no longer available to buy.", AlertType.WARNING);
            return;
        }
        Stage checkout = new Stage();
        checkout.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        checkout.initOwner(contentArea.getScene().getWindow());
        checkout.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        checkout.setTitle("Checkout · Student Marketplace");

        Label eyebrow = new Label("SECURE CHECKOUT");
        eyebrow.setStyle("-fx-text-fill:#F1C6D8;-fx-font-size:10px;-fx-font-weight:bold;");
        Label title = new Label("Review your order");
        title.setStyle("-fx-text-fill:white;-fx-font-size:21px;-fx-font-weight:bold;");
        Label subtitle = new Label("Choose how you plan to pay the seller at handover.");
        subtitle.setStyle("-fx-text-fill:#E5DDE6;-fx-font-size:12px;");
        Button close = new Button("×");
        close.setStyle("-fx-background-color:rgba(255,255,255,0.14);-fx-text-fill:white;-fx-font-size:20px;-fx-background-radius:20;-fx-min-width:34;-fx-min-height:34;-fx-cursor:hand;");
        close.setOnAction(e -> checkout.close());
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(eyebrow, spacer, close); top.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(7, top, title, subtitle);
        header.setPadding(new Insets(21, 24, 21, 24));
        header.setStyle("-fx-background-color:linear-gradient(to right,#833AB4,#E1306C,#F77737);-fx-background-radius:16 16 0 0;");

        VBox orderCard = new VBox(6);
        Label itemName = new Label(field(product, "Title"));
        itemName.setStyle("-fx-text-fill:#29242E;-fx-font-size:15px;-fx-font-weight:bold;");
        Label seller = new Label("Seller: " + field(product, "Seller"));
        seller.setStyle("-fx-text-fill:#716873;-fx-font-size:11px;");
        Label category = new Label(field(product, "Category")); category.setStyle("-fx-text-fill:#716873;-fx-font-size:11px;");
        Region totalSpacer = new Region(); HBox.setHgrow(totalSpacer, Priority.ALWAYS);
        Label totalTitle = new Label("Total due to seller"); totalTitle.setStyle("-fx-text-fill:#665D68;-fx-font-size:12px;");
        Label total = new Label("BDT " + field(product, "Price")); total.setStyle("-fx-text-fill:#29242E;-fx-font-size:19px;-fx-font-weight:bold;");
        HBox totalRow = new HBox(totalTitle, totalSpacer, total); totalRow.setAlignment(Pos.CENTER_LEFT);
        orderCard.getChildren().addAll(itemName, seller, category, new Separator(), totalRow);
        orderCard.setPadding(new Insets(14));
        orderCard.setStyle("-fx-background-color:#FCFAF8;-fx-background-radius:12;-fx-border-color:#E5DDE6;-fx-border-radius:12;");

        Label methodTitle = new Label("Payment method");
        methodTitle.setStyle("-fx-text-fill:#29242E;-fx-font-size:13px;-fx-font-weight:bold;");
        ToggleGroup methods = new ToggleGroup();
        String[][] options = {
                {"Cash at meetup", "Inspect the item, then pay in cash at your campus handover.", "bag"},
                {"bKash at meetup", "Arrange a direct transfer with the seller after confirming the item.", "cart"},
                {"Nagad at meetup", "Arrange a direct transfer with the seller after confirming the item.", "sparkle"}
        };
        VBox methodChoices = new VBox(8);
        for (int i = 0; i < options.length; i++) {
            String[] option = options[i];
            ToggleButton choice = new ToggleButton();
            choice.setToggleGroup(methods);
            choice.setUserData(option[0]);
            choice.setMaxWidth(Double.MAX_VALUE);
            choice.setPrefHeight(55);
            Label method = new Label(option[0]); method.setStyle("-fx-font-size:12px;-fx-font-weight:bold;-fx-text-fill:#29242E;");
            Label desc = new Label(option[1]); desc.setWrapText(true); desc.setStyle("-fx-font-size:10px;-fx-text-fill:#716873;");
            HBox row = new HBox(12, icon(option[2], 18, "#C13584"), new VBox(4, method, desc));
            row.setAlignment(Pos.CENTER_LEFT);
            choice.setGraphic(row);
            choice.setStyle("-fx-background-color:white;-fx-border-color:#E5DDE6;-fx-border-radius:10;-fx-background-radius:10;-fx-padding:9 12;-fx-cursor:hand;-fx-alignment:center-left;");
            choice.selectedProperty().addListener((obs, old, selected) -> choice.setStyle(selected
                    ? "-fx-background-color:#F6EDF8;-fx-border-color:#833AB4;-fx-border-radius:10;-fx-background-radius:10;-fx-padding:9 12;-fx-cursor:hand;-fx-alignment:center-left;"
                    : "-fx-background-color:white;-fx-border-color:#E5DDE6;-fx-border-radius:10;-fx-background-radius:10;-fx-padding:9 12;-fx-cursor:hand;-fx-alignment:center-left;"));
            methodChoices.getChildren().add(choice);
            if (i == 0) choice.setSelected(true);
        }
        Label safety = new Label("This version does not process online payments. You will arrange payment directly with the seller. Never share your wallet PIN or OTP.");
        safety.setWrapText(true);
        safety.setStyle("-fx-background-color:#F5F1E2;-fx-background-radius:10;-fx-padding:10 12;-fx-text-fill:#92400e;-fx-font-size:11px;");

        Button cancel = new Button("Cancel");
        cancel.setStyle("-fx-background-color:#F5F1F5;-fx-text-fill:#665D68;-fx-font-weight:bold;-fx-background-radius:10;-fx-padding:10 16;-fx-cursor:hand;");
        cancel.setOnAction(e -> checkout.close());
        Button confirm = new Button("Confirm order");
        confirm.setGraphic(icon("check", 14, "#ffffff"));
        confirm.setStyle("-fx-background-color:linear-gradient(to right,#833AB4,#E1306C,#F77737);-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:10;-fx-padding:10 16;-fx-cursor:hand;");
        confirm.setOnAction(e -> {
            Toggle selected = methods.getSelectedToggle();
            String selectedMethod = selected == null ? null : (String) selected.getUserData();
            if (!DatabaseHandler.buyProduct(productId, buyerEmail, selectedMethod)) {
                showAlert("Order unavailable", "This product may have just been purchased or is no longer available.", AlertType.WARNING);
                checkout.close();
                return;
            }
            checkout.close();
            onReserved.run();
            showAlert("Order reserved", "The seller has been notified of your order and payment preference. Use Messages to arrange payment and handover.", AlertType.INFORMATION);
        });
        HBox actions = new HBox(10, cancel, confirm); actions.setAlignment(Pos.CENTER_RIGHT);
        VBox body = new VBox(12, orderCard, methodTitle, methodChoices, safety, actions);
        body.setPadding(new Insets(18, 24, 22, 24));
        VBox root = new VBox(header, body);
        root.setStyle("-fx-background-color:white;-fx-background-radius:16;-fx-border-color:#E5DDE6;-fx-border-radius:16;-fx-effect:dropshadow(gaussian,rgba(15,23,42,0.20),28,0.18,0,12);");
        Scene scene = new Scene(root, 620, 610); scene.setFill(Color.TRANSPARENT); attachStyle(scene);
        checkout.setScene(scene); checkout.sizeToScene(); checkout.showAndWait();
    }

    private void showProductDetails(String product, String userEmail) {
        int productId = idOf(product);
        if (!DatabaseHandler.isProductAvailableTo(productId, userEmail)) {
            showAlert("Listing unavailable", "This product is no longer available to view.", AlertType.INFORMATION);
            showViewProducts(userEmail);
            return;
        }

        String productName = field(product, "Title");
        String category = field(product, "Category");
        String status = field(product, "Status").isEmpty() ? "Available" : field(product, "Status");
        String sellerName = field(product, "Seller").isEmpty() ? "Student seller" : field(product, "Seller");
        boolean ownListing = DatabaseHandler.isSeller(productId, userEmail);
        boolean reserved = "Reserved".equalsIgnoreCase(status);

        VBox page = new VBox(18);
        page.getStyleClass().addAll("dash-card", "product-detail-page");
        page.setPadding(new Insets(22));

        Button backButton = new Button("Back to products");
        backButton.setGraphic(icon("bag", 15, "#833AB4"));
        backButton.getStyleClass().add("dash-btn-secondary");
        backButton.setOnAction(event -> showViewProducts(userEmail));
        Label eyebrow = new Label("CAMPUS MARKETPLACE  /  LISTING DETAILS");
        eyebrow.getStyleClass().add("product-detail-eyebrow");
        Region headerSpacer = new Region(); HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox pageHeader = new HBox(12, backButton, headerSpacer, eyebrow);
        pageHeader.setAlignment(Pos.CENTER_LEFT);

        List<String> galleryPaths = new ArrayList<>();
        String imageList = field(product, "Images");
        if (!imageList.isEmpty()) for (String path : imageList.split(";;")) if (!path.trim().isEmpty()) galleryPaths.add(path.trim());
        if (galleryPaths.isEmpty() && !field(product, "Image").isEmpty()) galleryPaths.add(field(product, "Image"));

        ImageView mainPhoto = new ImageView();
        mainPhoto.setFitWidth(430); mainPhoto.setFitHeight(350); mainPhoto.setPreserveRatio(true); mainPhoto.setSmooth(true);
        StackPane photoFrame = new StackPane(mainPhoto);
        photoFrame.getStyleClass().add("product-detail-main-photo");
        photoFrame.setMinSize(430, 350); photoFrame.setPrefSize(430, 350); photoFrame.setMaxSize(430, 350);
        HBox thumbnails = new HBox(9); thumbnails.getStyleClass().add("product-detail-thumbnails");
        if (galleryPaths.isEmpty()) {
            photoFrame.getChildren().setAll(icon("camera", 42, "#9B8FA0"));
        } else {
            String firstPhoto = galleryPaths.get(0);
            try {
                Image image = new Image(Paths.get(firstPhoto).toAbsolutePath().toUri().toString(), 430, 350, true, true, true);
                mainPhoto.setImage(image);
                if (image.isError()) photoFrame.getChildren().setAll(icon("camera", 42, "#9B8FA0"));
            } catch (Exception ignored) { photoFrame.getChildren().setAll(icon("camera", 42, "#9B8FA0")); }
            for (int index = 0; index < galleryPaths.size(); index++) {
                String photoPath = galleryPaths.get(index);
                ImageView thumbnail = new ImageView(); thumbnail.setFitWidth(64); thumbnail.setFitHeight(58); thumbnail.setPreserveRatio(true); thumbnail.setSmooth(true);
                try { thumbnail.setImage(new Image(Paths.get(photoPath).toAbsolutePath().toUri().toString(), 64, 58, true, true, true)); } catch (Exception ignored) { }
                Button thumb = new Button(); thumb.setGraphic(thumbnail); thumb.getStyleClass().add("product-detail-thumb");
                if (index == 0) thumb.getStyleClass().add("selected");
                thumb.setOnAction(event -> {
                    try {
                        Image image = new Image(Paths.get(photoPath).toAbsolutePath().toUri().toString(), 430, 350, true, true, true);
                        mainPhoto.setImage(image);
                        photoFrame.getChildren().setAll(mainPhoto);
                    } catch (Exception ignored) { }
                    thumbnails.getChildren().forEach(node -> node.getStyleClass().remove("selected"));
                    thumb.getStyleClass().add("selected");
                });
                thumbnails.getChildren().add(thumb);
            }
        }
        VBox gallery = new VBox(12, photoFrame, thumbnails);
        gallery.getStyleClass().add("product-detail-gallery");
        gallery.setPrefWidth(450); gallery.setMinWidth(300);

        VBox details = new VBox(15);
        details.getStyleClass().add("product-detail-info");
        FlowPane badges = new FlowPane(8, 8); badges.getStyleClass().add("product-detail-badges");
        Label categoryBadge = new Label(category.isEmpty() ? "General" : category);
        categoryBadge.setGraphic(icon(categoryIcon(category), 13, "#833AB4")); categoryBadge.getStyleClass().addAll("product-detail-badge", "product-detail-category");
        Label conditionBadge = new Label(field(product, "Condition").isEmpty() ? "Good condition" : field(product, "Condition"));
        conditionBadge.setGraphic(icon("check", 12, "#16803C")); conditionBadge.getStyleClass().addAll("product-detail-badge", "product-detail-condition");
        Label statusBadge = new Label(status);
        statusBadge.getStyleClass().addAll("product-detail-badge", reserved ? "product-detail-reserved" : "product-detail-available");
        badges.getChildren().addAll(categoryBadge, conditionBadge, statusBadge);

        Label nameLabel = new Label(productName); nameLabel.setWrapText(true); nameLabel.getStyleClass().add("product-detail-name");
        Label priceLabel = new Label("৳ " + field(product, "Price")); priceLabel.getStyleClass().add("product-detail-price");
        Label priceCaption = new Label("Listed price · BDT"); priceCaption.getStyleClass().add("product-detail-price-caption");
        VBox priceText = new VBox(2, priceCaption, priceLabel);
        Label negotiable = new Label("Yes".equalsIgnoreCase(field(product, "Negotiable")) ? "Price negotiable" : "Fixed price");
        negotiable.getStyleClass().add("product-detail-price-tag");
        Region priceSpacer = new Region(); HBox.setHgrow(priceSpacer, Priority.ALWAYS);
        HBox priceCard = new HBox(12, priceText, priceSpacer, negotiable); priceCard.setAlignment(Pos.CENTER_LEFT); priceCard.getStyleClass().add("product-detail-price-card");

        Label descriptionHeading = new Label("About this item"); descriptionHeading.getStyleClass().add("product-detail-section-title");
        Label description = new Label(field(product, "Desc")); description.setWrapText(true); description.getStyleClass().add("product-detail-description");
        VBox descriptionCard = new VBox(8, descriptionHeading, description); descriptionCard.getStyleClass().add("product-detail-section");

        VBox sellerCard = new VBox(9); sellerCard.getStyleClass().add("product-detail-seller-card");
        Label sellerHeading = new Label("Seller"); sellerHeading.getStyleClass().add("product-detail-section-title");
        Label sellerAvatar = new Label(sellerName.trim().isEmpty() ? "S" : sellerName.trim().substring(0, 1).toUpperCase(java.util.Locale.ROOT)); sellerAvatar.getStyleClass().add("product-detail-avatar");
        Label sellerLabel = new Label(sellerName); sellerLabel.getStyleClass().add("product-detail-seller-name");
        Label rating = new Label("★  " + DatabaseHandler.getSellerRatingForProduct(productId)); rating.getStyleClass().add("product-detail-rating"); rating.setWrapText(true);
        VBox sellerText = new VBox(4, sellerLabel, rating); Region sellerSpacer = new Region(); HBox.setHgrow(sellerText, Priority.ALWAYS); HBox.setHgrow(sellerSpacer, Priority.ALWAYS);
        HBox sellerRow = new HBox(11, sellerAvatar, sellerText); sellerRow.setAlignment(Pos.CENTER_LEFT);
        sellerCard.getChildren().addAll(sellerHeading, sellerRow);
        String expires = field(product, "Expires");
        if (!expires.isEmpty()) {
            Label expiry = new Label("Listing active until  " + expires);
            expiry.getStyleClass().add("product-detail-expiry");
            sellerCard.getChildren().add(expiry);
        }

        String attributesText = field(product, "Attributes");
        if (!attributesText.isEmpty()) {
            Label specsHeading = new Label("Specifications"); specsHeading.getStyleClass().add("product-detail-section-title");
            Label specs = new Label(attributesText); specs.setWrapText(true); specs.getStyleClass().add("product-detail-description");
            VBox specsCard = new VBox(8, specsHeading, specs); specsCard.getStyleClass().add("product-detail-section");
            details.getChildren().addAll(badges, nameLabel, priceCard, descriptionCard, specsCard, sellerCard);
        } else details.getChildren().addAll(badges, nameLabel, priceCard, descriptionCard, sellerCard);

        String videoPath = field(product, "Video");
        if (!videoPath.isEmpty() && Files.exists(Paths.get(videoPath))) {
            Hyperlink videoLink = new Hyperlink("Open product video");
            videoLink.setGraphic(icon("camera", 14, "#833AB4"));
            videoLink.setOnAction(event -> { try { java.awt.Desktop.getDesktop().open(Paths.get(videoPath).toFile()); }
                catch (Exception ex) { showAlert("Could not open video", "Video file: " + videoPath, AlertType.INFORMATION); } });
            details.getChildren().add(videoLink);
        }

        Button buyButton = new Button(ownListing ? "Your listing" : reserved ? "Reserved by seller" : "Buy this product");
        buyButton.setGraphic(icon("cart", 15, "#ffffff")); buyButton.getStyleClass().add("dash-btn-primary");
        buyButton.setDisable(ownListing || reserved); buyButton.setMaxWidth(Double.MAX_VALUE); HBox.setHgrow(buyButton, Priority.ALWAYS);
        buyButton.setOnAction(event -> showPaymentCheckout(product, userEmail, () -> {
            updateNotificationButton(userEmail);
            showAlert("Order reserved", "Your order for “" + productName + "” is reserved. Coordinate the handover and payment with the seller.", AlertType.INFORMATION);
            showViewProducts(userEmail);
        }));

        Button offerButton = new Button("Make offer"); offerButton.setGraphic(icon("send", 14, "#833AB4")); offerButton.getStyleClass().add("dash-btn-secondary");
        Button messageSeller = new Button("Message seller"); messageSeller.setGraphic(icon("message", 14, "#833AB4")); messageSeller.getStyleClass().add("dash-btn-secondary");
        Button saveButton = new Button(); saveButton.getStyleClass().add("dash-btn-secondary");
        boolean[] saved = { !ownListing && DatabaseHandler.isProductSaved(userEmail, productId) };
        Runnable updateSaveButton = () -> { saveButton.setText(saved[0] ? "Saved" : "Save for later"); saveButton.setGraphic(icon("bookmark", 14, saved[0] ? "#C13584" : "#833AB4")); };
        updateSaveButton.run();
        saveButton.setOnAction(event -> {
            if (DatabaseHandler.setProductSaved(userEmail, productId, !saved[0])) { saved[0] = !saved[0]; updateSaveButton.run(); }
            else showAlert("Could not update saved items", "This listing may no longer be available.", AlertType.WARNING);
        });
        offerButton.setDisable(ownListing || reserved); messageSeller.setDisable(ownListing || reserved); saveButton.setDisable(ownListing);
        offerButton.setOnAction(event -> {
            String counterpart = DatabaseHandler.getChatCounterpart(userEmail, productId);
            if (counterpart == null) { showAlert("Offer unavailable", "This listing is no longer open for offers.", AlertType.INFORMATION); return; }
            DatabaseHandler.ChatConversation conversation = new DatabaseHandler.ChatConversation(productId, productName, sellerName, counterpart, "", "", 0);
            showModernOfferDialog(conversation, userEmail, () -> { updateMessagesButton(userEmail); updateNotificationButton(userEmail); });
        });
        messageSeller.setOnAction(event -> {
            String counterpart = DatabaseHandler.getChatCounterpart(userEmail, productId);
            if (counterpart == null) showAlert("Chat unavailable", "This listing is no longer open for messages.", AlertType.INFORMATION);
            else openChat(productId, userEmail, counterpart, sellerName, productName);
        });
        FlowPane actionRow = new FlowPane(9, 9, buyButton, offerButton, messageSeller, saveButton);
        actionRow.getStyleClass().add("product-detail-actions");
        details.getChildren().add(actionRow);

        Label safety = new Label("Keep payment and meetup plans in chat. Never share your password or recovery code.");
        safety.setGraphic(icon("shield", 14, "#833AB4")); safety.setWrapText(true); safety.getStyleClass().add("product-detail-safety");
        details.getChildren().add(safety);

        List<String> reviews = DatabaseHandler.getSellerReviewsForProduct(productId);
        VBox reviewsCard = new VBox(9); reviewsCard.getStyleClass().add("product-detail-reviews");
        Label reviewsTitle = new Label("Buyer reviews"); reviewsTitle.getStyleClass().add("product-detail-section-title");
        Label reviewSummary = new Label("★  " + DatabaseHandler.getSellerRatingForProduct(productId)); reviewSummary.getStyleClass().add("product-detail-rating");
        reviewsCard.getChildren().addAll(reviewsTitle, reviewSummary);
        if (reviews.isEmpty()) {
            Label noReviews = new Label("No reviews yet. Verified buyers can leave a rating after purchase."); noReviews.setWrapText(true); noReviews.getStyleClass().add("product-detail-description");
            reviewsCard.getChildren().add(noReviews);
        } else for (String review : reviews) {
            Label reviewCard = new Label(review); reviewCard.setWrapText(true); reviewCard.getStyleClass().add("product-detail-review-card"); reviewsCard.getChildren().add(reviewCard);
        }
        details.getChildren().add(reviewsCard);

        if (!ownListing) {
            Button reportButton = new Button("Report listing"); reportButton.setGraphic(icon("history", 13, "#8C6678")); reportButton.getStyleClass().add("product-detail-text-action");
            reportButton.setOnAction(event -> reportSeller(productId, userEmail));
            Button blockButton = new Button("Block seller"); blockButton.setGraphic(icon("user", 13, "#8C6678")); blockButton.getStyleClass().add("product-detail-text-action");
            blockButton.setOnAction(event -> {
                if (PremiumDialogs.confirm(getDialogOwner(), "Block seller", "Block " + sellerName + "? You will no longer see this seller's listings. You can unblock them in Privacy & Safety.", "Block seller", true)) {
                    if (DatabaseHandler.blockSeller(userEmail, productId)) { showAlert("Seller blocked", "Their listings are now hidden from your marketplace.", AlertType.INFORMATION); showViewProducts(userEmail); }
                    else showAlert("Could not block seller", "Please try again.", AlertType.ERROR);
                }
            });
            HBox safetyActions = new HBox(14, reportButton, blockButton); safetyActions.getStyleClass().add("product-detail-safety-actions"); details.getChildren().add(safetyActions);
        }

        FlowPane content = new FlowPane(20, 20, gallery, details);
        content.getStyleClass().add("product-detail-layout");
        content.setPrefWrapLength(930); content.setColumnHalignment(javafx.geometry.HPos.LEFT);
        details.setPrefWidth(440); details.setMinWidth(300); details.setMaxWidth(600);
        page.getChildren().addAll(pageHeader, content);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true); scroll.setPannable(true);
        scroll.getStyleClass().add("product-detail-scroll");
        showPage(scroll);
    }

    private void showSavedProducts(String userEmail) {
        VBox page = new VBox(14);
        page.getStyleClass().add("dash-card");
        page.setPadding(new Insets(22));
        Label title = new Label("Saved for Later");
        title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Keep interesting listings here and come back whenever you are ready.");
        subtitle.getStyleClass().add("dash-subtitle");

        ListView<String> list = new ListView<>();
        list.getStyleClass().add("product-list");
        list.setCellFactory(view -> new ProductCell());
        VBox.setVgrow(list, Priority.ALWAYS);
        List<String> saved = new ArrayList<>(DatabaseHandler.getSavedProducts(userEmail));
        list.getItems().setAll(saved);
        list.setPlaceholder(chatPlaceholder("No saved listings yet", "Browse products and use Save for Later to keep them here."));

        Button details = new Button("View Details");
        details.getStyleClass().add("dash-btn-secondary");
        details.setGraphic(icon("sparkle", 15, "#29242E"));
        details.setOnAction(event -> {
            String item = list.getSelectionModel().getSelectedItem();
            if (item == null) showAlert("Choose a listing", "Select a saved listing first.", AlertType.INFORMATION);
            else showProductDetails(item, userEmail);
        });
        Button remove = new Button("Remove from Saved");
        remove.getStyleClass().add("dash-btn-danger");
        remove.setGraphic(icon("trash", 15, "#C13584"));
        remove.setOnAction(event -> {
            String item = list.getSelectionModel().getSelectedItem();
            if (item == null) {
                showAlert("Choose a listing", "Select a saved listing to remove it.", AlertType.INFORMATION);
                return;
            }
            if (DatabaseHandler.setProductSaved(userEmail, idOf(item), false)) {
                saved.remove(item);
                list.getItems().remove(item);
            } else showAlert("Could not remove listing", "Please try again.", AlertType.WARNING);
        });
        Button buy = new Button("Continue to Checkout");
        buy.getStyleClass().add("dash-btn-primary");
        buy.setGraphic(icon("cart", 15, "#ffffff"));
        buy.setOnAction(event -> {
            String item = list.getSelectionModel().getSelectedItem();
            if (item == null) {
                showAlert("Choose a listing", "Select a saved listing to continue.", AlertType.INFORMATION);
                return;
            }
            if (DatabaseHandler.isSeller(idOf(item), userEmail)) {
                showAlert("Your listing", "You cannot buy your own product.", AlertType.WARNING);
                return;
            }
            showPaymentCheckout(item, userEmail, () -> {
                DatabaseHandler.setProductSaved(userEmail, idOf(item), false);
                saved.remove(item);
                list.getItems().remove(item);
                updateNotificationButton(userEmail);
            });
        });
        HBox actions = new HBox(10, details, remove, buy);
        page.getChildren().addAll(title, subtitle, list, actions);
        showPage(page);
    }

    private void showMyProducts(String userEmail) {
        VBox box = new VBox(12);
        box.getStyleClass().add("dash-card");
        box.setPadding(new Insets(20));

        Label title = new Label("My Listed Products");
        title.getStyleClass().add("dash-title");

        ListView<String> listView = new ListView<>();
        listView.getStyleClass().add("product-list");
        VBox.setVgrow(listView, Priority.ALWAYS);
        listView.setCellFactory(param -> new ProductCell());

        listView.getItems().addAll(DatabaseHandler.getMyProducts(userEmail));

        ComboBox<String> listingStatus = new ComboBox<>(); listingStatus.getItems().addAll("Available", "Reserved"); listingStatus.setValue("Available");
        Button statusButton = new Button("Update listing status"); statusButton.getStyleClass().add("dash-btn-secondary"); statusButton.setGraphic(icon("check",15,"#29242E")); statusButton.setDisable(true);
        listView.getSelectionModel().selectedItemProperty().addListener((obs,oldItem,selected)->{statusButton.setDisable(selected==null||!"PUBLISHED".equalsIgnoreCase(field(selected,"Listing")));if(selected!=null)listingStatus.setValue("Reserved".equalsIgnoreCase(field(selected,"Status"))?"Reserved":"Available");});
        statusButton.setOnAction(e->{String selected=listView.getSelectionModel().getSelectedItem();if(selected==null)return;String dbStatus="Reserved".equals(listingStatus.getValue())?"RESERVED":"AVAILABLE";if(DatabaseHandler.updateListingStatus(idOf(selected),userEmail,dbStatus)){showAlert("Listing updated","Status changed to "+listingStatus.getValue()+". Students who saved it will be notified.",AlertType.INFORMATION);showMyProducts(userEmail);updateNotificationButton(userEmail);}else showAlert("Could not update listing","Only the owner of an unsold listing can change its status.",AlertType.WARNING);});
        Button editBtn = new Button("Edit Selected Product");
        editBtn.setGraphic(icon("pencil", 16, "#29242E"));
        editBtn.getStyleClass().add("dash-btn-secondary");
        editBtn.setPrefHeight(36);
        editBtn.setOnAction(e -> {
            String selectedItem = listView.getSelectionModel().getSelectedItem();
            if (selectedItem == null) {
                showAlert("Select a listing", "Choose one of your products to edit.", AlertType.WARNING);
                return;
            }
            editProductDialog(selectedItem, userEmail, () -> showMyProducts(userEmail));
        });

        Button deleteBtn = new Button("Delete Selected Product");
        deleteBtn.setGraphic(icon("trash", 16, "#C13584"));
        deleteBtn.getStyleClass().add("dash-btn-danger");
        deleteBtn.setPrefHeight(36);

        deleteBtn.setOnAction(e -> {
            String selectedItem = listView.getSelectionModel().getSelectedItem();
            if (selectedItem != null) {
                if (DatabaseHandler.deleteProduct(idOf(selectedItem), userEmail)) {
                    listView.getItems().remove(selectedItem);
                    showAlert("Success", "Product permanently deleted!", AlertType.INFORMATION);
                } else {
                    showAlert("Error", "Could not delete product!", AlertType.ERROR);
                }
            } else {
                showAlert("Warning", "Please select a product to delete!", AlertType.WARNING);
            }
        });

        box.getChildren().addAll(title, new HBox(10,new Label("Listing status"),listingStatus,statusButton), listView, new HBox(10, editBtn, deleteBtn));
        showPage(box);
    }

    private void editProductDialog(String product,String userEmail,Runnable onSaved){openListingEditor(product,userEmail,onSaved);}
    private void showAddProduct(String userEmail){openListingEditor(null,userEmail,()->showViewProducts(userEmail));}

    private void openListingEditor(String product,String userEmail,Runnable onSaved){
        boolean editing=product!=null; Stage editor=new Stage();editor.initStyle(javafx.stage.StageStyle.TRANSPARENT);editor.initOwner(contentArea.getScene().getWindow());editor.initModality(javafx.stage.Modality.APPLICATION_MODAL);editor.setTitle(editing?"Edit listing":"Create listing");
        Label eyebrow=new Label(editing?"YOUR LISTING":"SELL ON CAMPUS");eyebrow.getStyleClass().add("premium-modal-eyebrow");Label heading=new Label(editing?"Edit product details":"Create a product listing");heading.getStyleClass().add("premium-modal-title");Label subtitle=new Label("Add clear details, photos, condition and expiry settings.");subtitle.getStyleClass().add("premium-modal-subtitle");subtitle.setWrapText(true);Button close=new Button("×");close.getStyleClass().add("premium-modal-close");close.setOnAction(e->editor.close());Region spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);HBox top=new HBox(eyebrow,spacer,close);VBox header=new VBox(8,top,heading,subtitle);header.getStyleClass().add("premium-modal-header");
        TextField name=new TextField(editing?field(product,"Title"):"");name.setPromptText("Product name");name.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().length()<=120?c:null));TextArea description=new TextArea(editing?field(product,"Desc"):"");description.setPromptText("Describe condition and useful details");description.setWrapText(true);description.setPrefRowCount(3);description.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().length()<=3000?c:null));TextField price=new TextField(editing?field(product,"Price"):"");price.setPromptText("Price in BDT");price.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().matches("\\d{0,7}(\\.\\d{0,2})?")?c:null));
        ComboBox<String> category=new ComboBox<>();category.getItems().addAll("Books","Electronics","Fashion","Accessories","Furniture","Stationery","Clothing","Others","General");String oldCategory=editing?field(product,"Category"):"Books";if(!category.getItems().contains(oldCategory))category.getItems().add(oldCategory);category.setValue(oldCategory);category.setMaxWidth(Double.MAX_VALUE);ComboBox<String> condition=new ComboBox<>();condition.getItems().addAll("New","Like New","Good","Used");String oldCondition=editing?field(product,"Condition"):"Good";condition.setValue(condition.getItems().contains(oldCondition)?oldCondition:"Good");condition.setMaxWidth(Double.MAX_VALUE);CheckBox negotiable=new CheckBox("Price is negotiable");negotiable.setSelected(editing&&"Yes".equalsIgnoreCase(field(product,"Negotiable")));TextArea attributes=new TextArea(editing?field(product,"Attributes"):"");attributes.setPromptText("Optional: book edition, gadget model, size, color…");attributes.setWrapText(true);attributes.setPrefRowCount(2);attributes.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().length()<=1200?c:null));ComboBox<String> expiry=new ComboBox<>();expiry.getItems().addAll("7 days","30 days","60 days","90 days","Never expire");expiry.setValue(editing&&"No expiry".equalsIgnoreCase(field(product,"Expires"))?"Never expire":"30 days");expiry.setMaxWidth(Double.MAX_VALUE);
        List<String> photos = new ArrayList<>();
        if (editing) {
            String existing = field(product, "Images");
            if (!existing.isEmpty()) for (String path : existing.split(";;")) if (!path.trim().isEmpty()) photos.add(path.trim());
            if (photos.isEmpty() && !field(product, "Image").isEmpty()) photos.add(field(product, "Image"));
        }
        Label photoStatus = new Label(); photoStatus.getStyleClass().add("listing-photo-status");
        TilePane photoGallery = new TilePane(); photoGallery.getStyleClass().add("listing-photo-gallery");
        photoGallery.setHgap(9); photoGallery.setVgap(9); photoGallery.setPrefColumns(6);
        photoGallery.setPrefTileWidth(96); photoGallery.setPrefTileHeight(106); photoGallery.setTileAlignment(Pos.TOP_CENTER);
        Runnable[] refreshPhotos = new Runnable[1];
        refreshPhotos[0] = () -> {
            photoGallery.getChildren().clear();
            photoStatus.setText(photos.isEmpty() ? "No photos selected yet · Add at least one clear photo so buyers can see the item."
                    : photos.size() + " of 6 photos selected · The first photo is the listing cover. Click a thumbnail to set it as cover.");
            if (photos.isEmpty()) {
                VBox empty = new VBox(5, icon("camera", 22, "#A99EAA"), new Label("Photo preview will appear here"));
                empty.getStyleClass().add("listing-photo-empty"); empty.setAlignment(Pos.CENTER);
                photoGallery.getChildren().add(empty); return;
            }
            for (int index = 0; index < photos.size(); index++) {
                final int photoIndex = index;
                String path = photos.get(index);
                ImageView preview = new ImageView(); preview.setFitWidth(82); preview.setFitHeight(62); preview.setPreserveRatio(true); preview.setSmooth(true);
                try {
                    Path imageFile = Paths.get(path);
                    if (Files.exists(imageFile)) preview.setImage(new Image(imageFile.toUri().toString(), 82, 62, true, true, true));
                } catch (Exception ignored) { }
                StackPane imageFrame = new StackPane(preview); imageFrame.getStyleClass().add("listing-photo-thumb-frame");
                Label cover = new Label(index == 0 ? "COVER" : "SET COVER");
                cover.getStyleClass().add(index == 0 ? "listing-photo-cover" : "listing-photo-set-cover");
                Button removeOne = new Button("×"); removeOne.getStyleClass().add("listing-photo-remove");
                StackPane.setAlignment(removeOne, Pos.TOP_RIGHT); StackPane.setMargin(removeOne, new Insets(3));
                StackPane imageWithTools = new StackPane(imageFrame, cover, removeOne);
                StackPane.setAlignment(cover, Pos.BOTTOM_CENTER);
                VBox thumbnail = new VBox(5, imageWithTools);
                thumbnail.getStyleClass().add("listing-photo-thumbnail"); thumbnail.setAlignment(Pos.TOP_CENTER);
                String filename;
                try { filename = Paths.get(path).getFileName().toString(); } catch (Exception ex) { filename = "Selected photo"; }
                Label filenameLabel = new Label(filename); filenameLabel.getStyleClass().add("listing-photo-name");
                filenameLabel.setMaxWidth(88); filenameLabel.setEllipsisString("…");
                thumbnail.getChildren().add(filenameLabel);
                thumbnail.setOnMouseClicked(event -> {
                    if (photoIndex > 0) { String selected = photos.remove(photoIndex); photos.add(0, selected); refreshPhotos[0].run(); }
                });
                Tooltip.install(thumbnail, new Tooltip(index == 0 ? "Current listing cover" : "Click to make this the listing cover"));
                removeOne.setOnAction(event -> { photos.remove(photoIndex); refreshPhotos[0].run(); });
                photoGallery.getChildren().add(thumbnail);
            }
        };
        refreshPhotos[0].run();
        Button choosePhotos = new Button("Choose or replace photos · up to 6"); choosePhotos.getStyleClass().add("dash-btn-secondary");
        choosePhotos.setGraphic(icon("camera", 15, "#833AB4"));
        choosePhotos.setOnAction(event -> {
            FileChooser chooser = new FileChooser(); chooser.setTitle("Choose product photos");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp"));
            List<File> chosen = chooser.showOpenMultipleDialog(editor);
            if (chosen == null || chosen.isEmpty()) return;
            if (chosen.size() > 6) { showAlert("Too many photos", "Choose up to 6 photos.", AlertType.WARNING); return; }
            for (File file : chosen) {
                Image check = new Image(file.toURI().toString(), 32, 32, true, true, true);
                if (check.isError()) { showAlert("Unsupported image", file.getName() + " is not a readable image.", AlertType.WARNING); return; }
            }
            List<String> saved = new ArrayList<>();
            for (File file : chosen) {
                String copy = copyProductPhoto(file);
                if (copy == null) { showAlert("Photo could not be saved", "Try choosing the photos again.", AlertType.ERROR); return; }
                saved.add(copy);
            }
            photos.clear(); photos.addAll(saved); refreshPhotos[0].run();
        });
        Button removePhotos = new Button("Remove all"); removePhotos.getStyleClass().add("dash-btn-secondary");
        removePhotos.setOnAction(event -> { photos.clear(); refreshPhotos[0].run(); });
        HBox photoActions = new HBox(8, choosePhotos, removePhotos); photoActions.setAlignment(Pos.CENTER_LEFT);
        Label photoHeading = new Label("Product photos"); photoHeading.getStyleClass().add("listing-photo-heading");
        VBox photoCard = new VBox(9, photoHeading, photoActions, photoGallery, photoStatus);
        photoCard.getStyleClass().add("listing-photo-card");
        String[] video={editing?field(product,"Video"):""};Label videoStatus=new Label(video[0].isEmpty()?"No video selected":Paths.get(video[0]).getFileName().toString());Button chooseVideo=new Button("Choose short video · max 50 MB");chooseVideo.getStyleClass().add("dash-btn-secondary");chooseVideo.setOnAction(e->{FileChooser chooser=new FileChooser();chooser.setTitle("Choose product video");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Videos","*.mp4","*.mov","*.m4v","*.webm"));File file=chooser.showOpenDialog(editor);if(file==null)return;if(file.length()>50L*1024*1024){showAlert("Video too large","Choose a video no larger than 50 MB.",AlertType.WARNING);return;}String copy=copyProductVideo(file);if(copy==null){showAlert("Video could not be saved","Try another video file.",AlertType.ERROR);return;}video[0]=copy;videoStatus.setText(file.getName());});Button removeVideo=new Button("Remove");removeVideo.getStyleClass().add("dash-btn-secondary");removeVideo.setOnAction(e->{video[0]="";videoStatus.setText("No video selected");});VBox videoCard=new VBox(8,new Label("Product video · optional"),new HBox(8,chooseVideo,removeVideo),videoStatus);videoCard.setPadding(new Insets(12));videoCard.setStyle("-fx-background-color:#FCFAF8;-fx-border-color:#E7E0E8;-fx-border-radius:12;-fx-background-radius:12;");
        GridPane grid=new GridPane();grid.setHgap(12);grid.setVgap(12);grid.add(labelled("Product name",name),0,0,2,1);grid.add(labelled("Description",description),0,1,2,1);grid.add(labelled("Price (BDT)",price),0,2);grid.add(labelled("Category",category),1,2);grid.add(labelled("Condition",condition),0,3);grid.add(labelled("Auto-expire",expiry),1,3);grid.add(negotiable,0,4,2,1);grid.add(labelled("Custom attributes",attributes),0,5,2,1);ColumnConstraints c1=new ColumnConstraints();c1.setPercentWidth(50);c1.setHgrow(Priority.ALWAYS);ColumnConstraints c2=new ColumnConstraints();c2.setPercentWidth(50);c2.setHgrow(Priority.ALWAYS);grid.getColumnConstraints().addAll(c1,c2);
        Button cancel=new Button("Cancel");cancel.getStyleClass().add("dash-btn-secondary");cancel.setOnAction(e->editor.close());Button draft=new Button("Save as Draft");draft.getStyleClass().add("dash-btn-secondary");draft.setGraphic(icon("bookmark",15,"#29242E"));Button publish=new Button(editing?"Save & Publish":"Publish Listing");publish.getStyleClass().add("dash-btn-primary");publish.setGraphic(icon("check",15,"#ffffff"));
        java.util.function.Consumer<String> save=state->{String n=name.getText().trim(),d=description.getText().trim();double amount;try{amount=Double.parseDouble(price.getText().trim());}catch(Exception ex){showAlert("Price required","Enter a valid BDT price.",AlertType.WARNING);return;}if(n.isEmpty()||d.isEmpty()||category.getValue()==null||condition.getValue()==null||amount<=0){showAlert("Check listing details","Name, description, price, category and condition are required.",AlertType.WARNING);return;}int days="Never expire".equals(expiry.getValue())?0:Integer.parseInt(expiry.getValue().split(" ")[0]);boolean ok=editing?DatabaseHandler.updateProductFull(idOf(product),n,d,amount,category.getValue(),userEmail,photos,video[0],condition.getValue(),negotiable.isSelected(),attributes.getText(),state,days):DatabaseHandler.addProductFull(n,d,amount,category.getValue(),userEmail,photos,video[0],condition.getValue(),negotiable.isSelected(),attributes.getText(),state,days);if(!ok){showAlert("Could not save listing","Check the details and try again.",AlertType.ERROR);return;}editor.close();showAlert(state.equals("DRAFT")?"Draft saved":"Listing published",state.equals("DRAFT")?"Only you can see this draft. Publish it from My Products when ready.":"Your listing is now visible and will expire according to the selected duration.",AlertType.INFORMATION);if(onSaved!=null)onSaved.run();};draft.setOnAction(e->save.accept("DRAFT"));publish.setOnAction(e->save.accept("PUBLISHED"));HBox actions=new HBox(10,cancel,draft,publish);actions.setAlignment(Pos.CENTER_RIGHT);VBox form=new VBox(12,grid,photoCard,videoCard,actions);form.setPadding(new Insets(18));form.getStyleClass().add("premium-modal-body");ScrollPane scroll=new ScrollPane(form);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(610);scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;-fx-border-color:transparent;");VBox root=new VBox(header,scroll);root.getStyleClass().add("premium-modal-card");Scene scene=new Scene(root,700,780);scene.setFill(Color.TRANSPARENT);attachStyle(scene);editor.setScene(scene);editor.setMinWidth(650);editor.setMinHeight(620);editor.showAndWait();
    }

    private String copyChatImage(File source){try{Path directory=DatabaseHandler.getProductImageDirectory().resolve("chat");Files.createDirectories(directory);String filename=java.util.UUID.randomUUID()+"-"+source.getName().replaceAll("[^A-Za-z0-9._-]","_");Path dest=directory.resolve(filename);Files.copy(source.toPath(),dest,StandardCopyOption.REPLACE_EXISTING);return dest.toAbsolutePath().toString();}catch(IOException ex){ex.printStackTrace();return null;}}

    private String copyProductVideo(File source){try{Path directory=DatabaseHandler.getProductImageDirectory();Files.createDirectories(directory);String filename=java.util.UUID.randomUUID()+"-"+source.getName().replaceAll("[^A-Za-z0-9._-]","_");Path dest=directory.resolve(filename);Files.copy(source.toPath(),dest,StandardCopyOption.REPLACE_EXISTING);return dest.toAbsolutePath().toString();}catch(IOException ex){ex.printStackTrace();return null;}}
    private VBox formField(String labelText, javafx.scene.Node control) {
        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill:#514650;-fx-font-size:12px;-fx-font-weight:bold;");
        return new VBox(7, label, control);
    }

    private VBox labelled(String title, javafx.scene.Node control) {
        Label label = new Label(title);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: #514650;");
        return new VBox(6, label, control);
    }

    private String copyProductPhoto(File source) {
        try {
            Path directory = DatabaseHandler.getProductImageDirectory();
            Files.createDirectories(directory);
            String fileName = java.util.UUID.randomUUID() + "-" + source.getName().replaceAll("[^A-Za-z0-9._-]", "_");
            Path destination = directory.resolve(fileName);
            Files.copy(source.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
            return destination.toAbsolutePath().toString();
        } catch (IOException ex) {
            ex.printStackTrace();
            return null;
        }
    }

    private void showMyPurchases(String userEmail) {
        VBox box = new VBox(16);
        box.getStyleClass().add("dash-card");
        box.setPadding(new Insets(24));

        Label title = new Label("Your purchases");
        title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Select a purchase below to message its seller or leave a rating and review.");
        subtitle.getStyleClass().add("dash-subtitle");

        List<String> purchases = DatabaseHandler.getMyPurchases(userEmail);
        Label count = new Label(purchases.size() + (purchases.size() == 1 ? " item" : " items"));
        count.getStyleClass().add("purchase-count");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, title, spacer, count);
        header.setAlignment(Pos.CENTER_LEFT);

        ListView<String> listView = new ListView<>();
        listView.getStyleClass().add("product-list");
        VBox.setVgrow(listView, Priority.ALWAYS);
        listView.setCellFactory(param -> new ProductCell());
        listView.setPlaceholder(new Label("You have not purchased anything yet. Products you buy will appear here."));
        listView.getItems().addAll(purchases);

        Button messageSeller = new Button("Message seller");
        messageSeller.setGraphic(icon("bell", 15, "#29242E"));
        messageSeller.getStyleClass().add("dash-btn-secondary");
        messageSeller.setDisable(true);
        Button rateSeller = new Button("Rate & review seller");
        rateSeller.setGraphic(icon("sparkle", 15, "#98712F"));
        rateSeller.getStyleClass().add("dash-btn-primary");
        rateSeller.setDisable(true);
        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            boolean valid = selected != null && DatabaseHandler.hasPurchasedProduct(userEmail, idOf(selected));
            messageSeller.setDisable(!valid);
            rateSeller.setDisable(!valid);
        });
        messageSeller.setOnAction(e -> {
            String selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                String counterpart = DatabaseHandler.getChatCounterpart(userEmail, idOf(selected));
                if (counterpart != null) openChat(idOf(selected), userEmail, counterpart, field(selected, "Seller"), field(selected, "Title"));
            }
        });
        rateSeller.setOnAction(e -> {
            String selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) openReviewDialog(idOf(selected), userEmail, field(selected, "Seller"));
        });
        HBox actions = new HBox(10, messageSeller, rateSeller);
        box.getChildren().addAll(header, subtitle, actions, listView);
        showPage(box);
    }

    private void openReviewDialog(int productId, String buyerEmail, String sellerName) {
        Stage editor = new Stage();
        editor.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        editor.initOwner(contentArea.getScene().getWindow());
        editor.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        editor.setTitle("Rate your experience");
        int[] selectedRating = {5};

        Label eyebrow = new Label("VERIFIED PURCHASE");
        eyebrow.setStyle("-fx-text-fill:#F1C6D8;-fx-font-size:10px;-fx-font-weight:bold;");
        Label heading = new Label("Rate your experience");
        heading.setStyle("-fx-text-fill:white;-fx-font-size:21px;-fx-font-weight:bold;");
        Label subtitle = new Label("Share an honest review of your purchase from " + sellerName + ".");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-text-fill:#E5DDE6;-fx-font-size:12px;");
        Button close = new Button("×");
        close.setStyle("-fx-background-color:rgba(255,255,255,0.14);-fx-text-fill:white;-fx-font-size:20px;-fx-background-radius:20;-fx-min-width:34;-fx-min-height:34;-fx-cursor:hand;");
        close.setOnAction(e -> editor.close());
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(eyebrow, spacer, close); top.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(7, top, heading, subtitle);
        header.setPadding(new Insets(22, 26, 22, 26));
        header.setStyle("-fx-background-color:linear-gradient(to right,#833AB4,#E1306C,#F77737);-fx-background-radius:16 16 0 0;");

        Label ratingLabel = new Label("5 out of 5 · Excellent");
        ratingLabel.setStyle("-fx-text-fill:#29242E;-fx-font-size:15px;-fx-font-weight:bold;");
        HBox starsRow = new HBox(5); starsRow.setAlignment(Pos.CENTER_LEFT);
        Button[] starButtons = new Button[5];
        String[] ratingNames = {"", "Poor", "Fair", "Good", "Very good", "Excellent"};
        Runnable paintStars = () -> {
            ratingLabel.setText(selectedRating[0] + " out of 5 · " + ratingNames[selectedRating[0]]);
            for (int i = 0; i < starButtons.length; i++) {
                starButtons[i].setText(i < selectedRating[0] ? "★" : "☆");
                starButtons[i].setStyle("-fx-background-color:transparent;-fx-text-fill:" + (i < selectedRating[0] ? "#A9863E" : "#E5DDE6")
                        + ";-fx-font-size:29px;-fx-padding:0 2;-fx-cursor:hand;");
            }
        };
        for (int i = 0; i < starButtons.length; i++) {
            final int score = i + 1;
            Button star = new Button(); starButtons[i] = star;
            star.setOnAction(e -> { selectedRating[0] = score; paintStars.run(); });
            starsRow.getChildren().add(star);
        }
        paintStars.run();
        VBox ratingCard = new VBox(7, new Label("Your rating"), starsRow, ratingLabel);
        ratingCard.setPadding(new Insets(15));
        ratingCard.setStyle("-fx-background-color:#F5F1E2;-fx-border-color:#DED6B6;-fx-border-radius:12;-fx-background-radius:12;");
        TextArea comment = new TextArea();
        comment.setPromptText("Tell other students about the communication, item condition, and handover… (optional)");
        comment.setWrapText(true);
        comment.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 600 ? change : null));
        comment.setPrefRowCount(4);
        Label reviewLabel = new Label("Review (optional)");
        reviewLabel.setStyle("-fx-text-fill:#514650;-fx-font-weight:bold;-fx-font-size:12px;");
        VBox reviewBox = new VBox(7, reviewLabel, comment);

        Button cancel = new Button("Cancel");
        cancel.setStyle("-fx-background-color:#F5F1F5;-fx-text-fill:#665D68;-fx-font-weight:bold;-fx-background-radius:10;-fx-padding:10 18;-fx-cursor:hand;");
        cancel.setOnAction(e -> editor.close());
        Button save = new Button("Submit review");
        save.setGraphic(icon("check", 15, "#ffffff"));
        save.setStyle("-fx-background-color:linear-gradient(to right,#833AB4,#E1306C,#F77737);-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:10;-fx-padding:10 18;-fx-cursor:hand;");
        save.setOnAction(e -> {
            if (DatabaseHandler.addSellerReview(buyerEmail, productId, selectedRating[0], comment.getText())) {
                editor.close();
                showAlert("Review saved", "Thanks for sharing your experience.", AlertType.INFORMATION);
                showMyPurchases(buyerEmail);
            } else showAlert("Could not save review", "Only verified buyers can review a purchase.", AlertType.WARNING);
        });
        HBox actions = new HBox(10, cancel, save); actions.setAlignment(Pos.CENTER_RIGHT);
        VBox body = new VBox(16, ratingCard, reviewBox, actions); body.setPadding(new Insets(22, 26, 24, 26));
        VBox root = new VBox(header, body);
        root.setStyle("-fx-background-color:white;-fx-background-radius:16;-fx-border-color:#E5DDE6;-fx-border-radius:16;-fx-effect:dropshadow(gaussian,rgba(15,23,42,0.20),28,0.18,0,12);");
        Scene scene = new Scene(root, 590, 480); scene.setFill(Color.TRANSPARENT); attachStyle(scene);
        editor.setScene(scene); editor.sizeToScene(); editor.showAndWait();
    }

    private void showMessages(String userEmail) {
        showMessages(userEmail, null);
    }

    private void showMessages(String userEmail, DatabaseHandler.ChatConversation targetConversation) {
        if (chatRefreshTimeline != null) {
            chatRefreshTimeline.stop();
            chatRefreshTimeline = null;
        }

        VBox page = new VBox(14);
        page.getStyleClass().add("chat-page");
        HBox pageHeading = new HBox(12);
        pageHeading.setAlignment(Pos.CENTER_LEFT);
        VBox headingText = new VBox(3);
        Label title = new Label("Your messages");
        title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Private conversations about listings you care about.");
        subtitle.getStyleClass().add("dash-subtitle");
        headingText.getChildren().addAll(title, subtitle);
        Region headingSpacer = new Region();
        HBox.setHgrow(headingSpacer, Priority.ALWAYS);
        Label privacyPill = new Label("PRIVATE CHAT");
        privacyPill.getStyleClass().add("chat-privacy-pill");
        privacyPill.setGraphic(icon("lock", 13, "#833AB4"));
        pageHeading.getChildren().addAll(headingText, headingSpacer, privacyPill);

        HBox workspace = new HBox();
        workspace.getStyleClass().add("chat-workspace");
        VBox inboxPane = new VBox(12);
        inboxPane.getStyleClass().add("chat-inbox");
        inboxPane.setPrefWidth(285);
        inboxPane.setMinWidth(245);
        inboxPane.setMaxWidth(330);

        HBox inboxHeading = new HBox(8);
        inboxHeading.setAlignment(Pos.CENTER_LEFT);
        Label inboxTitle = new Label("Inbox");
        inboxTitle.getStyleClass().add("chat-section-title");
        Region inboxSpacer = new Region();
        HBox.setHgrow(inboxSpacer, Priority.ALWAYS);
        Label inboxCount = new Label();
        inboxCount.getStyleClass().add("chat-count-pill");
        inboxHeading.getChildren().addAll(inboxTitle, inboxSpacer, inboxCount);

        TextField search = new TextField();
        search.setPromptText("Search conversations");
        search.getStyleClass().add("chat-search");
        ListView<DatabaseHandler.ChatConversation> conversations = new ListView<>();
        conversations.getStyleClass().add("chat-conversation-list");
        conversations.setCellFactory(list -> new ConversationCell());
        VBox.setVgrow(conversations, Priority.ALWAYS);

        List<DatabaseHandler.ChatConversation> allConversations = new ArrayList<>(DatabaseHandler.getChatConversations(userEmail));
        if (targetConversation != null && !containsConversation(allConversations, targetConversation)) {
            allConversations.add(0, targetConversation);
        }
        javafx.collections.ObservableList<DatabaseHandler.ChatConversation> visibleConversations =
                javafx.collections.FXCollections.observableArrayList(allConversations);
        conversations.setItems(visibleConversations);
        inboxCount.setText(String.valueOf(allConversations.size()));
        conversations.setPlaceholder(chatPlaceholder("No conversations yet", "Open a listing and message the seller to start a chat."));
        inboxPane.getChildren().addAll(inboxHeading, search, conversations);

        VBox conversationPane = new VBox();
        conversationPane.getStyleClass().add("chat-conversation-pane");
        HBox chatHeader = new HBox(12);
        chatHeader.setAlignment(Pos.CENTER_LEFT);
        chatHeader.getStyleClass().add("chat-header");
        StackPane personAvatar = chatAvatar("", "chat-avatar-large");
        VBox personDetails = new VBox(4);
        Label personName = new Label("Choose a conversation");
        personName.getStyleClass().add("chat-person-name");
        Label personSubtitle = new Label("Your private marketplace inbox");
        personSubtitle.getStyleClass().add("chat-person-subtitle");
        personDetails.getChildren().addAll(personName, personSubtitle);
        Region personSpacer = new Region();
        HBox.setHgrow(personSpacer, Priority.ALWAYS);
        Label privateBadge = new Label("Private");
        privateBadge.getStyleClass().add("chat-header-badge");
        privateBadge.setGraphic(icon("lock", 12, "#716873"));
        Button reportConversation=new Button("Report");reportConversation.getStyleClass().add("dash-btn-secondary");
        Button blockConversation=new Button("Block");blockConversation.getStyleClass().add("dash-btn-danger");
        reportConversation.setDisable(true);blockConversation.setDisable(true);
        chatHeader.getChildren().addAll(personAvatar, personDetails, personSpacer, privateBadge,reportConversation,blockConversation);

        HBox productContext = new HBox(10);
        productContext.setAlignment(Pos.CENTER_LEFT);
        productContext.getStyleClass().add("chat-product-context");
        StackPane productIcon = new StackPane(icon("bag", 18, "#833AB4"));
        productIcon.getStyleClass().add("chat-product-thumb");
        VBox productDetails = new VBox(2);
        Label productLabel = new Label("Marketplace listing");
        productLabel.getStyleClass().add("chat-product-title");
        Label productSubLabel = new Label("Select a chat to see its listing");
        productSubLabel.getStyleClass().add("chat-product-subtitle");
        productDetails.getChildren().addAll(productLabel, productSubLabel);
        Region productSpacer = new Region(); HBox.setHgrow(productDetails, Priority.ALWAYS); HBox.setHgrow(productSpacer, Priority.ALWAYS);
        Button viewListing = new Button("View listing"); viewListing.getStyleClass().add("chat-view-listing");
        viewListing.setGraphic(icon("sparkle", 12, "#833AB4")); viewListing.setDisable(true);
        productContext.getChildren().addAll(productIcon, productDetails, productSpacer, viewListing);

        ListView<DatabaseHandler.ChatMessage> messages = new ListView<>();
        messages.getStyleClass().add("chat-message-list");
        messages.setCellFactory(list -> new MessageCell());
        messages.setPlaceholder(chatPlaceholder("Start a conversation", "Keep questions and meetup plans in one place."));
        VBox.setVgrow(messages, Priority.ALWAYS);

        TextArea compose = new TextArea();
        compose.setPromptText("Message privately…  Enter to send · Shift+Enter for a new line");
        compose.setWrapText(true);
        compose.setPrefRowCount(1);
        compose.setMinHeight(42);
        compose.setMaxHeight(104);
        compose.getStyleClass().add("chat-composer-input");
        compose.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change ->
                change.getControlNewText().length() <= 1500 ? change : null));
        Label charCount = new Label("0 / 1500");
        charCount.getStyleClass().add("chat-char-count");
        compose.textProperty().addListener((obs, oldText, newText) -> charCount.setText(newText.length() + " / 1500"));
        Button send = new Button("Send");
        send.getStyleClass().addAll("dash-btn-primary", "chat-send");
        send.setGraphic(icon("send", 15, "#ffffff"));
        send.setGraphicTextGap(8);
        send.setDisable(true);
        MenuButton quickReplies=new MenuButton("Quick replies");quickReplies.getStyleClass().add("dash-btn-secondary");
        for(String replyText:List.of("Is this still available?","What is your final price?","Where can we meet?","Can you share more details?")){MenuItem reply=new MenuItem(replyText);reply.setOnAction(e->{compose.setText(replyText);compose.positionCaret(compose.getText().length());});quickReplies.getItems().add(reply);}
        Button emoji=new Button("☺");emoji.getStyleClass().addAll("dash-btn-secondary","chat-tool-button");emoji.setTooltip(new Tooltip("Insert a smile"));
        emoji.setOnAction(event -> { int caret=compose.getCaretPosition(); compose.insertText(caret,"🙂"); compose.positionCaret(caret+2); compose.requestFocus(); });
        Button sharePhoto=new Button("Photo");sharePhoto.getStyleClass().addAll("dash-btn-secondary","chat-tool-button");sharePhoto.setGraphic(icon("camera",14,"#833AB4"));
        Button makeOffer=new Button("Make offer");makeOffer.getStyleClass().addAll("dash-btn-secondary","chat-tool-button");makeOffer.setGraphic(icon("send",13,"#833AB4"));
        HBox composerActions = new HBox(8, emoji, quickReplies, sharePhoto, makeOffer, charCount, send);
        composerActions.setAlignment(Pos.CENTER_RIGHT);
        VBox composerCard = new VBox(7, compose, composerActions);
        composerCard.getStyleClass().add("chat-composer");

        VBox threadContent = new VBox(0, chatHeader, productContext, messages, composerCard);
        threadContent.getStyleClass().add("chat-thread-content");
        VBox.setVgrow(messages, Priority.ALWAYS);
        StackPane emptyState = chatPlaceholder("Your conversations, together", "Pick a chat on the left or contact a seller from any listing.");
        emptyState.getStyleClass().add("chat-empty-state");
        StackPane threadHost = new StackPane(emptyState, threadContent);
        threadContent.setVisible(false);
        threadContent.setManaged(false);
        HBox.setHgrow(threadHost, Priority.ALWAYS);
        conversationPane.getChildren().add(threadHost);
        VBox.setVgrow(threadHost, Priority.ALWAYS);
        workspace.getChildren().addAll(inboxPane, conversationPane);
        page.getChildren().addAll(pageHeading, workspace);
        VBox.setVgrow(workspace, Priority.ALWAYS);

        final DatabaseHandler.ChatConversation[] active = new DatabaseHandler.ChatConversation[1];
        final boolean[] ownTyping = new boolean[]{false};
        Runnable refreshThread = () -> {
            DatabaseHandler.ChatConversation selected = active[0];
            if (selected == null) return;
            messages.getItems().setAll(DatabaseHandler.getChatMessages(userEmail, selected.productId, selected.otherEmail));
            if (!messages.getItems().isEmpty()) messages.scrollTo(messages.getItems().size() - 1);
            personSubtitle.setText(DatabaseHandler.isChatUserTyping(selected.otherEmail)?"Typing…":DatabaseHandler.isChatUserOnline(selected.otherEmail)?"Online now · private chat":"Offline · messages stay private");
            conversations.refresh();updateMessagesButton(userEmail);
        };
        Runnable refreshInbox=()->{List<DatabaseHandler.ChatConversation> fresh=DatabaseHandler.getChatConversations(userEmail);DatabaseHandler.ChatConversation selected=active[0];if(selected!=null&&!containsConversation(fresh,selected))fresh.add(0,selected);allConversations.clear();allConversations.addAll(fresh);String query=search.getText()==null?"":search.getText().trim().toLowerCase(java.util.Locale.ROOT);List<DatabaseHandler.ChatConversation> filtered=new ArrayList<>();for(DatabaseHandler.ChatConversation item:allConversations)if(query.isEmpty()||item.otherName.toLowerCase(java.util.Locale.ROOT).contains(query)||item.productName.toLowerCase(java.util.Locale.ROOT).contains(query)||item.lastMessage.toLowerCase(java.util.Locale.ROOT).contains(query))filtered.add(item);visibleConversations.setAll(filtered);inboxCount.setText(String.valueOf(allConversations.size()));if(selected!=null)for(int i=0;i<filtered.size();i++)if(sameConversation(filtered.get(i),selected)){conversations.getSelectionModel().select(i);break;}conversations.refresh();updateMessagesButton(userEmail);updateNotificationButton(userEmail);};
        java.util.function.Consumer<DatabaseHandler.ChatConversation> selectConversation = selected -> {
            active[0] = selected;
            if (selected == null) {
                threadContent.setVisible(false);
                threadContent.setManaged(false);
                emptyState.setVisible(true);
                emptyState.setManaged(true);
                send.setDisable(true);
                compose.setDisable(true);sharePhoto.setDisable(true);makeOffer.setDisable(true);reportConversation.setDisable(true);blockConversation.setDisable(true);
                return;
            }
            emptyState.setVisible(false);
            emptyState.setManaged(false);
            threadContent.setVisible(true);
            threadContent.setManaged(true);
            send.setDisable(false);
            compose.setDisable(false);sharePhoto.setDisable(false);makeOffer.setDisable(false);reportConversation.setDisable(false);blockConversation.setDisable(false);
            personName.setText(selected.otherName);
            personSubtitle.setText("Checking activity…");
            productIcon.getChildren().setAll(icon("bag",18,"#833AB4"));
            viewListing.setDisable(true);
            personAvatar.getChildren().setAll(chatAvatarContent(selected.otherName));
            productLabel.setText(selected.productName);
            productSubLabel.setText("Listing #" + selected.productId + " · Keep meetup plans here");
            List<String> currentListings = DatabaseHandler.getAllProducts(userEmail);
            String matchingListing = currentListings.stream().filter(item -> idOf(item) == selected.productId).findFirst().orElse(null);
            viewListing.setDisable(matchingListing == null);
            if (matchingListing != null && !field(matchingListing,"Image").isEmpty()) {
                try { Image image=new Image(Paths.get(field(matchingListing,"Image")).toAbsolutePath().toUri().toString(),48,48,true,true,true); ImageView thumb=new ImageView(image);thumb.setFitWidth(48);thumb.setFitHeight(48);thumb.setPreserveRatio(true);productIcon.getChildren().setAll(thumb); } catch(Exception ignored) { }
            } else productIcon.getChildren().setAll(icon("bag",18,"#833AB4"));
            viewListing.setOnAction(action -> { if (matchingListing != null) showProductDetails(matchingListing,userEmail); });
            refreshThread.run();
            compose.requestFocus();
        };
        conversations.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> selectConversation.accept(selected));
        reportConversation.setDisable(true);blockConversation.setDisable(true);
        search.textProperty().addListener((obs, oldValue, value) -> {
            DatabaseHandler.ChatConversation selected = active[0];
            String query = value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
            List<DatabaseHandler.ChatConversation> filtered = new ArrayList<>();
            for (DatabaseHandler.ChatConversation item : allConversations) {
                if (query.isEmpty() || item.otherName.toLowerCase(java.util.Locale.ROOT).contains(query)
                        || item.productName.toLowerCase(java.util.Locale.ROOT).contains(query)
                        || item.lastMessage.toLowerCase(java.util.Locale.ROOT).contains(query)) filtered.add(item);
            }
            visibleConversations.setAll(filtered);
            if (selected != null) {
                for (int i = 0; i < filtered.size(); i++) {
                    if (sameConversation(filtered.get(i), selected)) { conversations.getSelectionModel().select(i); return; }
                }
            }
            if (!filtered.isEmpty()) conversations.getSelectionModel().select(0);
            else selectConversation.accept(null);
        });
        sharePhoto.setOnAction(event->{DatabaseHandler.ChatConversation selected=active[0];if(selected==null)return;FileChooser chooser=new FileChooser();chooser.setTitle("Share a photo in chat");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images","*.png","*.jpg","*.jpeg","*.gif","*.bmp","*.webp"));File file=chooser.showOpenDialog(contentArea.getScene().getWindow());if(file==null)return;if(file.length()>15L*1024*1024){showAlert("Photo too large","Choose a chat photo up to 15 MB.",AlertType.WARNING);return;}try{Image preview=new Image(file.toURI().toString(),32,32,true,true,true);if(preview.isError())throw new IOException("Unreadable image");String stored=copyChatImage(file);if(stored==null||!DatabaseHandler.sendChatImage(userEmail,selected.productId,selected.otherEmail,compose.getText(),stored)){showAlert("Photo not sent","This chat may be unavailable or blocked.",AlertType.WARNING);return;}compose.clear();refreshThread.run();refreshInbox.run();updateMessagesButton(userEmail);}catch(Exception ex){showAlert("Unsupported photo","Choose a readable image file.",AlertType.WARNING);}});
        makeOffer.setOnAction(event->{DatabaseHandler.ChatConversation selected=active[0];if(selected!=null)showModernOfferDialog(selected,userEmail,()->{refreshThread.run();refreshInbox.run();updateMessagesButton(userEmail);updateNotificationButton(userEmail);});});
        reportConversation.setOnAction(event->{DatabaseHandler.ChatConversation selected=active[0];if(selected!=null)showModernReportDialog("Report conversation",selected.otherName,new String[]{"Scam or suspicious request","Harassment or unsafe behavior","Threatening messages","Other concern"},(reason,details)->{String report=reason+"\n\n"+details;if(DatabaseHandler.reportConversation(userEmail,selected.productId,selected.otherEmail,report))showAlert("Report sent","The marketplace admin can review this private conversation report.",AlertType.INFORMATION);else showAlert("Report not sent","Add details and try again.",AlertType.WARNING);});});
        blockConversation.setOnAction(event->{DatabaseHandler.ChatConversation selected=active[0];if(selected==null)return;if(PremiumDialogs.confirm(getDialogOwner(),"Block this user","Block conversation with "+selected.otherName+"? You will no longer receive messages from this account.","Block user",true)){if(DatabaseHandler.blockChatUser(userEmail,selected.otherEmail)){showAlert("User blocked","This conversation has been hidden and future messages are blocked.",AlertType.INFORMATION);showMessages(userEmail);}else showAlert("Could not block user","Try again later.",AlertType.WARNING);}});
        compose.textProperty().addListener((obs,oldValue,newValue)->{boolean typing=newValue!=null&&!newValue.trim().isEmpty();if(typing!=ownTyping[0]){ownTyping[0]=typing;DatabaseHandler.updateChatPresence(userEmail,true,typing);}});
        send.setOnAction(event -> {
            DatabaseHandler.ChatConversation selected = active[0];
            String message = compose.getText();
            if (selected == null || message == null || message.trim().isEmpty()) return;
            if (DatabaseHandler.sendChatMessage(userEmail, selected.productId, selected.otherEmail, message)) {
                compose.clear();
                refreshThread.run();
                refreshInbox.run();updateNotificationButton(userEmail);
            } else {
                showAlert("Message not sent", "This conversation may be unavailable or blocked.", AlertType.WARNING);
            }
        });
        compose.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                send.fire();
                event.consume();
            }
        });
        conversations.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && conversations.getSelectionModel().getSelectedItem() != null) {
                selectConversation.accept(conversations.getSelectionModel().getSelectedItem());
            }
        });

        DatabaseHandler.ChatConversation startWith = targetConversation;
        if (startWith == null && !visibleConversations.isEmpty()) startWith = visibleConversations.get(0);
        if (startWith != null) {
            for (int i = 0; i < visibleConversations.size(); i++) {
                if (sameConversation(visibleConversations.get(i), startWith)) {
                    conversations.getSelectionModel().select(i);
                    break;
                }
            }
        }

        showPage(page);
        activeChatPresenceEmail=userEmail;DatabaseHandler.updateChatPresence(userEmail,true,false);
        chatRefreshTimeline = new Timeline(new KeyFrame(Duration.seconds(3), event -> {ownTyping[0]=!compose.getText().trim().isEmpty();DatabaseHandler.updateChatPresence(userEmail,true,ownTyping[0]);refreshThread.run();refreshInbox.run();}));
        chatRefreshTimeline.setCycleCount(Animation.INDEFINITE);
        chatRefreshTimeline.play();
    }

    private static String formatChatTime(String utcTimestamp) {
        if (utcTimestamp == null || utcTimestamp.trim().isEmpty()) return "";
        try {
            LocalDateTime utc = LocalDateTime.parse(utcTimestamp.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            java.time.ZonedDateTime local = utc.toInstant(ZoneOffset.UTC).atZone(ZoneId.systemDefault());
            java.time.ZonedDateTime now = java.time.ZonedDateTime.now(ZoneId.systemDefault());
            if (local.toLocalDate().equals(now.toLocalDate())) return local.format(DateTimeFormatter.ofPattern("h:mm a"));
            if (local.getYear() == now.getYear()) return local.format(DateTimeFormatter.ofPattern("MMM d, h:mm a"));
            return local.format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
        } catch (java.time.format.DateTimeParseException ignored) {
            return utcTimestamp.length() >= 16 ? utcTimestamp.substring(11, 16) : utcTimestamp;
        }
    }

    private static boolean containsConversation(List<DatabaseHandler.ChatConversation> items,
                                                DatabaseHandler.ChatConversation target) {
        for (DatabaseHandler.ChatConversation item : items) if (sameConversation(item, target)) return true;
        return false;
    }

    private static boolean sameConversation(DatabaseHandler.ChatConversation first,
                                            DatabaseHandler.ChatConversation second) {
        return first != null && second != null && first.productId == second.productId
                && first.otherEmail.equalsIgnoreCase(second.otherEmail);
    }

    private static String chatInitials(String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) return "SM";
        String[] parts = value.split("\\s+");
        return parts[0].substring(0, 1).toUpperCase(java.util.Locale.ROOT)
                + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1).toUpperCase(java.util.Locale.ROOT) : "");
    }

    private StackPane chatAvatar(String name, String styleClass) {
        StackPane avatar = new StackPane(chatAvatarContent(name));
        avatar.getStyleClass().add("chat-avatar");
        if (styleClass != null && !styleClass.isEmpty()) avatar.getStyleClass().add(styleClass);
        return avatar;
    }

    private Label chatAvatarContent(String name) {
        Label label = new Label(chatInitials(name));
        label.getStyleClass().add("chat-avatar-label");
        return label;
    }

    private StackPane chatPlaceholder(String title, String subtitle) {
        VBox content = new VBox(8);
        content.setAlignment(Pos.CENTER);
        StackPane mark = icon("message", 20, "#833AB4");
        mark.getStyleClass().add("chat-empty-mark");
        Label heading = new Label(title);
        heading.getStyleClass().add("chat-empty-title");
        Label detail = new Label(subtitle);
        detail.getStyleClass().add("chat-empty-subtitle");
        detail.setWrapText(true);
        detail.setMaxWidth(280);
        detail.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        content.getChildren().addAll(mark, heading, detail);
        StackPane wrapper = new StackPane(content);
        wrapper.getStyleClass().add("chat-placeholder");
        return wrapper;
    }

    private static class ConversationCell extends ListCell<DatabaseHandler.ChatConversation> {
        private final HBox row = new HBox(11);
        private final StackPane avatar = new StackPane();
        private final VBox details = new VBox(4);
        private final HBox titleRow = new HBox(6);
        private final Label name = new Label();
        private final Label time = new Label();
        private final Label preview = new Label();
        private final Label unread = new Label();
        private final Region titleSpacer = new Region();

        ConversationCell() {
            avatar.getStyleClass().addAll("chat-avatar", "chat-avatar-small");
            name.getStyleClass().add("chat-conversation-name");
            time.getStyleClass().add("chat-conversation-time");
            preview.getStyleClass().add("chat-conversation-preview");
            preview.setMaxWidth(175);
            unread.getStyleClass().add("chat-unread-pill");
            HBox.setHgrow(titleSpacer, Priority.ALWAYS);
            titleRow.getChildren().addAll(name, titleSpacer, time);
            details.getChildren().addAll(titleRow, preview, unread);
            HBox.setHgrow(details, Priority.ALWAYS);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getChildren().addAll(avatar, details);
        }

        @Override protected void updateItem(DatabaseHandler.ChatConversation item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) { setGraphic(null); setText(null); return; }
            Label initialLabel = new Label(chatInitials(item.otherName));
            initialLabel.getStyleClass().add("chat-avatar-label");
            avatar.getChildren().setAll(initialLabel);
            name.setText(item.otherName);
            time.setText(formatChatTime(item.createdAt));
            preview.setText(item.productName + (item.lastMessage == null || item.lastMessage.isEmpty() ? "" : " · " + item.lastMessage));
            preview.setTooltip(new Tooltip(preview.getText()));
            name.setStyle(item.unread > 0 ? "-fx-font-weight:900;" : "-fx-font-weight:600;");
            unread.setText(item.unread > 0 ? String.valueOf(item.unread) : "");
            unread.setVisible(item.unread > 0);
            unread.setManaged(item.unread > 0);
            setGraphic(row);
            setText(null);
        }
    }

    private static class MessageCell extends ListCell<DatabaseHandler.ChatMessage> {
        private final HBox row = new HBox();
        private final VBox bubble = new VBox(4);
        private final Label text = new Label();
        private final Label offerEyebrow = new Label("PRICE OFFER");
        private final Label offerPrice = new Label();
        private final Label offerNote = new Label();
        private final Label time = new Label();

        MessageCell() {
            row.setMaxWidth(Double.MAX_VALUE);
            text.setWrapText(true);
            text.setMaxWidth(390);
            text.getStyleClass().add("chat-bubble-text");
            offerEyebrow.getStyleClass().add("chat-offer-eyebrow");
            offerPrice.getStyleClass().add("chat-offer-price");
            offerNote.getStyleClass().add("chat-offer-note"); offerNote.setWrapText(true);
            time.getStyleClass().add("chat-bubble-time");
            bubble.getChildren().addAll(text, time);
        }

        @Override protected void updateItem(DatabaseHandler.ChatMessage item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) { setGraphic(null); setText(null); return; }
            String messageType=item.messageType==null?"TEXT":item.messageType;
            if("OFFER".equals(messageType)){
                offerPrice.setText("৳ " + String.format(java.util.Locale.US,"%.2f",item.offerAmount));
                offerNote.setText(item.message==null?"":item.message);
                offerNote.setVisible(item.message!=null&&!item.message.trim().isEmpty()); offerNote.setManaged(offerNote.isVisible());
                bubble.getChildren().setAll(offerEyebrow,offerPrice,offerNote,time);
            } else if("IMAGE".equals(messageType)){
                text.setText(item.message==null||item.message.isEmpty()?"Photo":"Photo · "+item.message);
                bubble.getChildren().setAll(text);
            } else { text.setText(item.message); bubble.getChildren().setAll(text); }
            if("IMAGE".equals(messageType)&&item.attachmentPath!=null){try{Image image=new Image(Paths.get(item.attachmentPath).toAbsolutePath().toUri().toString(),260,180,true,true,true);if(!image.isError()){ImageView photo=new ImageView(image);photo.setFitWidth(260);photo.setFitHeight(180);photo.setPreserveRatio(true);photo.setOnMouseClicked(event->{if(event.getClickCount()==2)try{java.awt.Desktop.getDesktop().open(new File(item.attachmentPath));}catch(Exception ignored){}});bubble.getChildren().add(photo);}}catch(Exception ignored){}}
            time.setText(formatChatTime(item.createdAt));
            bubble.getStyleClass().removeAll("chat-bubble-outgoing", "chat-bubble-incoming", "chat-offer-bubble");
            bubble.getStyleClass().add(item.mine ? "chat-bubble-outgoing" : "chat-bubble-incoming");
            if ("OFFER".equals(messageType)) bubble.getStyleClass().add("chat-offer-bubble");
            if ("IMAGE".equals(messageType)) bubble.getChildren().add(time);
            row.setAlignment(item.mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            row.getChildren().setAll(bubble);
            setGraphic(row);
            setText(null);
        }
    }

    private void openChat(int productId, String userEmail, String otherEmail, String otherName, String productName) {
        DatabaseHandler.ChatConversation conversation = new DatabaseHandler.ChatConversation(
                productId, productName, otherName, otherEmail, "", "", 0);
        showMessages(userEmail, conversation);
    }

    private void showNotifications(String userEmail) {
        VBox box = new VBox(16);
        box.getStyleClass().add("dash-card");
        box.setPadding(new Insets(24));

        Label title = new Label("Notifications");
        title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Updates about purchases and sales from your marketplace activity.");
        subtitle.getStyleClass().add("dash-subtitle");
        List<DatabaseHandler.Notification> notifications = DatabaseHandler.getNotifications(userEmail);
        int unread = DatabaseHandler.countUnreadNotifications(userEmail);
        Label unreadBadge = new Label(unread + " unread");
        unreadBadge.getStyleClass().add("purchase-count");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox heading = new HBox(12, title, spacer, unreadBadge);
        heading.setAlignment(Pos.CENTER_LEFT);

        ListView<DatabaseHandler.Notification> list = new ListView<>();
        list.getStyleClass().add("product-list");
        VBox.setVgrow(list, Priority.ALWAYS);
        list.setItems(javafx.collections.FXCollections.observableArrayList(notifications));
        list.setCellFactory(param -> new NotificationCell());
        list.setPlaceholder(new Label("No notifications yet. Purchase updates will appear here."));

        Button markSelected = new Button("Mark selected as read");
        markSelected.getStyleClass().add("dash-btn-secondary");
        markSelected.setGraphic(icon("check", 15, "#29242E"));
        Button markAll = new Button("Mark all as read");
        markAll.getStyleClass().add("dash-btn-primary");
        markAll.setGraphic(icon("check", 15, "#ffffff"));
        markAll.setDisable(unread == 0);
        markSelected.setDisable(true);
        list.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) ->
                markSelected.setDisable(selected == null || selected.isRead()));
        markSelected.setOnAction(e -> {
            DatabaseHandler.Notification selected = list.getSelectionModel().getSelectedItem();
            if (selected != null && !selected.isRead()) {
                DatabaseHandler.markNotificationRead(selected.getId(), userEmail);
                updateNotificationButton(userEmail);
                showNotifications(userEmail);
            }
        });
        markAll.setOnAction(e -> {
            DatabaseHandler.markAllNotificationsRead(userEmail);
            updateNotificationButton(userEmail);
            showNotifications(userEmail);
        });

        HBox actions = new HBox(10, markSelected, markAll);
        box.getChildren().addAll(heading, subtitle, list, actions);
        showPage(box);
    }

    private void showSoldHistory(String userEmail) {
        VBox page = new VBox(16);
        page.getStyleClass().add("dash-card");
        page.setPadding(new Insets(24));
        Label title = new Label("Sold History"); title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Completed sales, earnings, and buyer names for your listings."); subtitle.getStyleClass().add("dash-subtitle");
        List<String> sales = DatabaseHandler.getSoldNotifications(userEmail);
        Label count = new Label(sales.size() + (sales.size() == 1 ? " completed sale" : " completed sales"));
        count.getStyleClass().add("purchase-count");
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox heading = new HBox(12, title, spacer, count); heading.setAlignment(Pos.CENTER_LEFT);
        ListView<String> listView = new ListView<>();
        listView.getStyleClass().add("product-list");
        listView.getItems().setAll(sales);
        listView.setPlaceholder(new Label("No completed sales yet. Your sold items will appear here."));
        listView.setCellFactory(view -> new ListCell<String>() {
            private final ImageView photo = new ImageView();
            private final StackPane photoFrame = new StackPane(photo);
            private final Label status = new Label("SOLD");
            private final Label product = new Label();
            private final Label price = new Label();
            private final Label buyer = new Label();
            private final Region rowSpacer = new Region();
            private final HBox cardHeading = new HBox(10);
            private final VBox text = new VBox(8);
            private final HBox card = new HBox(15);
            {
                photo.setFitWidth(78); photo.setFitHeight(72); photo.setPreserveRatio(true); photo.setSmooth(true);
                photoFrame.setMinSize(92, 88); photoFrame.setMaxSize(92, 88);
                photoFrame.setStyle("-fx-background-color:#F5F1F5;-fx-background-radius:12;-fx-border-color:#E5DDE6;-fx-border-radius:12;");
                status.setStyle("-fx-background-color:#F6EDF8;-fx-text-fill:#833AB4;-fx-font-size:10px;-fx-font-weight:bold;-fx-background-radius:30;-fx-padding:5 9;");
                product.setStyle("-fx-text-fill:#29242E;-fx-font-size:15px;-fx-font-weight:bold;");
                price.setStyle("-fx-text-fill:#29242E;-fx-font-size:13px;-fx-font-weight:bold;");
                buyer.setStyle("-fx-text-fill:#716873;-fx-font-size:12px;");
                HBox.setHgrow(rowSpacer, Priority.ALWAYS);
                cardHeading.getChildren().addAll(product, rowSpacer, status);
                text.getChildren().addAll(cardHeading, price, buyer);
                card.getChildren().addAll(photoFrame, text); card.setAlignment(Pos.CENTER_LEFT);
                card.setPadding(new Insets(13)); card.setMaxWidth(Double.MAX_VALUE);
                card.setStyle("-fx-background-color:white;-fx-background-radius:14;-fx-border-color:#E7E0E8;-fx-border-radius:14;-fx-effect:dropshadow(three-pass-box,rgba(15,23,42,0.07),12,0,0,3);");
            }
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                product.setText(field(item, "Title"));
                price.setText(field(item, "Price"));
                buyer.setText("Buyer  ·  " + field(item, "Buyer"));
                photo.setImage(null);
                String path = field(item, "Photo");
                if (path != null && !path.isEmpty()) {
                    try { Image candidate = new Image(Paths.get(path).toUri().toString(), 78, 72, true, true); if (!candidate.isError()) photo.setImage(candidate); }
                    catch (Exception ignored) { }
                }
                setGraphic(card); setText(null);
            }
        });
        VBox.setVgrow(listView, Priority.ALWAYS);
        page.getChildren().addAll(heading, subtitle, listView);
        showPage(page);
    }

    private void reportSeller(int productId, String userEmail) {
        showModernReportDialog("Report seller", "Marketplace safety", new String[]{"Scam or misleading listing", "Harassment or unsafe behavior", "Prohibited item", "Other concern"}, (reason,details) -> {
            if (DatabaseHandler.reportSeller(userEmail, productId, reason, details)) showAlert("Report submitted", "Thank you. The report has been saved privately for review.", AlertType.INFORMATION);
            else showAlert("Could not submit report", "This listing may no longer be available.", AlertType.ERROR);
        });
    }

    private VBox premiumModalField(String labelText,javafx.scene.Node control) {
        Label label=new Label(labelText);label.getStyleClass().add("premium-modal-field-label");
        return new VBox(6,label,control);
    }

    private void showModernReportDialog(String titleText,String subject,String[] reasons,java.util.function.BiConsumer<String,String> submitAction) {
        Stage dialog=new Stage();dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);dialog.initOwner(contentArea.getScene().getWindow());dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);dialog.setTitle(titleText);
        Label eyebrow=new Label("PRIVATE · SAFETY CENTER");eyebrow.getStyleClass().add("premium-modal-eyebrow");
        Label title=new Label(titleText);title.getStyleClass().add("premium-modal-title");
        Label subtitle=new Label("Help us understand the issue with "+subject+". Your report is private.");subtitle.getStyleClass().add("premium-modal-subtitle");subtitle.setWrapText(true);
        Button close=new Button("×");close.getStyleClass().add("premium-modal-close");close.setOnAction(e->dialog.close());Region spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);
        HBox top=new HBox(eyebrow,spacer,close);VBox header=new VBox(8,top,title,subtitle);header.getStyleClass().add("premium-modal-header");
        ComboBox<String> reason=new ComboBox<>();reason.getItems().addAll(reasons);reason.setValue(reasons[0]);reason.setMaxWidth(Double.MAX_VALUE);
        TextArea details=new TextArea();details.setPromptText("Add a few details so the admin can review this fairly…");details.setWrapText(true);details.setPrefRowCount(5);details.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().length()<=900?c:null));
        Label counter=new Label("0 / 900");counter.getStyleClass().add("premium-modal-note");details.textProperty().addListener((o,a,b)->counter.setText(b.length()+" / 900"));
        HBox privacy=new HBox(8,icon("lock",14,"#833AB4"),new Label("Only marketplace admins can review the report."));privacy.getStyleClass().add("premium-modal-privacy");
        Label error=new Label();error.getStyleClass().add("premium-modal-error");
        Button cancel=new Button("Cancel");cancel.getStyleClass().add("dash-btn-secondary");cancel.setOnAction(e->dialog.close());Button send=new Button("Submit report");send.getStyleClass().add("dash-btn-primary");send.setGraphic(icon("send",14,"#ffffff"));send.setOnAction(e->{if(details.getText().trim().isEmpty()){error.setText("Please add a short description before submitting.");details.requestFocus();return;}submitAction.accept(reason.getValue(),details.getText().trim());dialog.close();});HBox actions=new HBox(10,cancel,send);actions.setAlignment(Pos.CENTER_RIGHT);
        VBox form=new VBox(12,premiumModalField("What happened?",reason),premiumModalField("Details",details),counter,privacy,error,actions);form.getStyleClass().add("premium-modal-body");VBox root=new VBox(header,form);root.getStyleClass().add("premium-modal-card");Scene scene=new Scene(root,560,570);scene.setFill(Color.TRANSPARENT);attachStyle(scene);dialog.setScene(scene);dialog.setMinWidth(530);dialog.setMinHeight(530);dialog.showAndWait();
    }

    private void showModernOfferDialog(DatabaseHandler.ChatConversation conversation,String userEmail,Runnable afterSent) {
        Stage dialog=new Stage();dialog.initStyle(javafx.stage.StageStyle.TRANSPARENT);dialog.initOwner(contentArea.getScene().getWindow());dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);dialog.setTitle("Make an offer");
        Label eyebrow=new Label("PRICE OFFER · PRIVATE CHAT");eyebrow.getStyleClass().add("premium-modal-eyebrow");Label title=new Label("Make an offer");title.getStyleClass().add("premium-modal-title");Label subtitle=new Label("Send a price proposal for "+conversation.productName+" to "+conversation.otherName+".");subtitle.getStyleClass().add("premium-modal-subtitle");subtitle.setWrapText(true);Button close=new Button("×");close.getStyleClass().add("premium-modal-close");close.setOnAction(e->dialog.close());Region spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);VBox header=new VBox(8,new HBox(eyebrow,spacer,close),title,subtitle);header.getStyleClass().add("premium-modal-header");
        TextField amount=new TextField();amount.setPromptText("0.00");amount.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().matches("\\d{0,7}(\\.\\d{0,2})?")?c:null));
        HBox currency=new HBox(8,new Label("BDT"),amount);currency.getStyleClass().add("premium-modal-currency");HBox.setHgrow(amount,Priority.ALWAYS);
        TextArea note=new TextArea();note.setPromptText("Add a short note (optional)");note.setWrapText(true);note.setPrefRowCount(3);note.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().length()<=500?c:null));
        Label hint=new Label("This is a proposal only. You and the seller can confirm meetup and payment details in chat.");hint.getStyleClass().add("premium-modal-note");hint.setWrapText(true);Label error=new Label();error.getStyleClass().add("premium-modal-error");
        Button cancel=new Button("Cancel");cancel.getStyleClass().add("dash-btn-secondary");cancel.setOnAction(e->dialog.close());Button send=new Button("Send offer");send.getStyleClass().add("dash-btn-primary");send.setGraphic(icon("send",14,"#ffffff"));send.setOnAction(e->{double value;try{value=Double.parseDouble(amount.getText().trim());}catch(Exception ex){error.setText("Enter a valid offer amount in BDT.");amount.requestFocus();return;}if(!Double.isFinite(value)||value<=0){error.setText("Offer must be greater than BDT 0.");amount.requestFocus();return;}String offerNote=note.getText().trim().isEmpty()?"Price offer":note.getText().trim();if(!DatabaseHandler.sendChatOffer(userEmail,conversation.productId,conversation.otherEmail,value,offerNote)){error.setText("Could not send the offer. This conversation may be unavailable.");return;}dialog.close();afterSent.run();});HBox actions=new HBox(10,cancel,send);actions.setAlignment(Pos.CENTER_RIGHT);
        VBox form=new VBox(14,premiumModalField("Your offer",currency),premiumModalField("Message",note),hint,error,actions);form.getStyleClass().add("premium-modal-body");VBox root=new VBox(header,form);root.getStyleClass().add("premium-modal-card");Scene scene=new Scene(root,560,540);scene.setFill(Color.TRANSPARENT);attachStyle(scene);dialog.setScene(scene);dialog.setMinWidth(530);dialog.setMinHeight(500);dialog.showAndWait();
    }

    private void showPrivacySafety(Stage stage, String userEmail) {
        VBox page = new VBox(16);
        page.getStyleClass().addAll("dash-card", "security-center-page");
        page.setPadding(new Insets(22));

        Label eyebrow = new Label("ACCOUNT CONTROL CENTER"); eyebrow.getStyleClass().add("security-eyebrow");
        Label title = new Label("Privacy & Safety"); title.getStyleClass().add("dash-title");
        Label subtitle = new Label("Manage your security, visibility, blocked accounts and safety history in one place.");
        subtitle.getStyleClass().add("dash-subtitle"); subtitle.setWrapText(true);
        StackPane shield = new StackPane(icon("shield",22,"#ffffff")); shield.getStyleClass().add("security-hero-icon");
        VBox titleStack = new VBox(5,eyebrow,title,subtitle);
        Region titleSpacer=new Region();HBox.setHgrow(titleStack,Priority.ALWAYS);HBox.setHgrow(titleSpacer,Priority.ALWAYS);
        HBox hero=new HBox(15,shield,titleStack);hero.setAlignment(Pos.CENTER_LEFT);hero.getStyleClass().add("security-hero");

        boolean recoveryReady=DatabaseHandler.hasRecoveryCode(userEmail);
        boolean emailReady=EmailService.isConfigured();
        HBox statusTiles=new HBox(10,
                securityStatusTile("Recovery code",recoveryReady?"Ready":"Not set",recoveryReady,"lock"),
                securityStatusTile("Email recovery",emailReady?"Configured":"Needs setup",emailReady,"message"),
                securityStatusTile("Profile email","Private",true,"user"));
        for(javafx.scene.Node node:statusTiles.getChildren())HBox.setHgrow(node,Priority.ALWAYS);
        Label statusHint=new Label("Your password is stored securely. Admins cannot view it, and your email is never shown on public listings.");
        statusHint.setWrapText(true);statusHint.getStyleClass().add("security-note");
        VBox overview=securityCard("Security overview","A quick check of your account protection.",statusTiles,statusHint);

        CheckBox showOnline=new CheckBox("Show my online and typing status in chats");
        showOnline.setSelected(DatabaseHandler.isOnlineStatusVisible(userEmail));showOnline.getStyleClass().add("security-checkbox");
        Label visibilityNote=new Label("When switched off, other students see you as offline and will not see your typing indicator.");visibilityNote.setWrapText(true);visibilityNote.getStyleClass().add("security-note");
        Label privacySummary=new Label("Public profile: display name only  ·  Email, phone, student ID and recovery details stay private");
        privacySummary.setWrapText(true);privacySummary.getStyleClass().add("security-privacy-summary");
        showOnline.setOnAction(event->{
            if(DatabaseHandler.setOnlineStatusVisible(userEmail,showOnline.isSelected())){
                DatabaseHandler.updateChatPresence(userEmail,showOnline.isSelected(),false);
                showAlert("Privacy setting saved",showOnline.isSelected()?"Your online status can be seen in chats.":"Your online and typing status are now hidden.",AlertType.INFORMATION);
            }else{showOnline.setSelected(!showOnline.isSelected());showAlert("Could not save setting","Please try again.",AlertType.WARNING);}
        });
        VBox privacyContent=new VBox(10,showOnline,visibilityNote,privacySummary);
        VBox privacyCard=securityCard("Privacy controls","Choose how other students see your presence.",privacyContent);

        List<DatabaseHandler.BlockedUser> blockedPeople=DatabaseHandler.getBlockedUsers(userEmail);
        Label blockedCount=new Label(blockedPeople.size()+ (blockedPeople.size()==1?" account":" accounts"));blockedCount.getStyleClass().add("security-count-pill");
        Region blockedSpacer=new Region();HBox.setHgrow(blockedSpacer,Priority.ALWAYS);
        HBox blockedHeader=new HBox(blockedCount,blockedSpacer);blockedHeader.setAlignment(Pos.CENTER_LEFT);
        ListView<DatabaseHandler.BlockedUser> blocked=new ListView<>();blocked.getStyleClass().add("security-list");blocked.setPrefHeight(170);blocked.setMaxHeight(220);
        blocked.setPlaceholder(chatPlaceholder("No blocked accounts","People you block will be listed here."));
        blocked.getItems().setAll(blockedPeople);
        blocked.setCellFactory(list->new ListCell<DatabaseHandler.BlockedUser>(){
            private final Label avatar=new Label();private final Label name=new Label();private final Label privacy=new Label("EMAIL PRIVATE");
            private final Region spacer=new Region();private final HBox row=new HBox(10,avatar,name,spacer,privacy);
            {avatar.getStyleClass().add("security-avatar");name.getStyleClass().add("security-row-title");privacy.getStyleClass().add("security-row-meta");HBox.setHgrow(spacer,Priority.ALWAYS);row.setAlignment(Pos.CENTER_LEFT);row.getStyleClass().add("security-list-row");}
            @Override protected void updateItem(DatabaseHandler.BlockedUser item,boolean empty){super.updateItem(item,empty);if(empty||item==null){setGraphic(null);setText(null);return;}String n=item.getName()==null?"Student":item.getName();avatar.setText(n.substring(0,1).toUpperCase(java.util.Locale.ROOT));name.setText(n);setGraphic(row);setText(null);}
        });
        Button unblock=new Button("Unblock selected");unblock.getStyleClass().add("dash-btn-secondary");unblock.setGraphic(icon("check",14,"#833AB4"));unblock.setDisable(true);
        blocked.getSelectionModel().selectedItemProperty().addListener((obs,old,item)->unblock.setDisable(item==null));
        unblock.setOnAction(event->{DatabaseHandler.BlockedUser selected=blocked.getSelectionModel().getSelectedItem();if(selected!=null&&DatabaseHandler.unblockSeller(userEmail,selected.getEmail())){showViewProducts(userEmail);showPrivacySafety(stage,userEmail);}});
        VBox blockedCard=securityCard("Blocked accounts","Unblocking allows their marketplace listings to appear again.",blockedHeader,blocked,unblock);

        PasswordField recoveryPassword=new PasswordField();recoveryPassword.setPromptText("Confirm current password");
        Button generateRecovery=new Button(recoveryReady?"Replace recovery code":"Create recovery code");generateRecovery.getStyleClass().add("dash-btn-secondary");generateRecovery.setGraphic(icon("lock",14,"#833AB4"));
        generateRecovery.setOnAction(event->{String code=DatabaseHandler.regenerateRecoveryCode(userEmail,recoveryPassword.getText());if(code==null)showAlert("Could not create recovery code","Check your current password and try again.",AlertType.ERROR);else{recoveryPassword.clear();showPrivacySafety(stage,userEmail);showAlert("Save your new recovery code","This six-digit code is shown once. Replacing it invalidates the previous code:\n\n"+code,AlertType.INFORMATION);}});
        Label recoveryNote=new Label("Keep this one-time code somewhere private. It cannot be viewed again or sent by email.");recoveryNote.setWrapText(true);recoveryNote.getStyleClass().add("security-note");
        VBox recoveryBody=new VBox(9,labelled("Current password",recoveryPassword),recoveryNote,generateRecovery);
        VBox recoveryCard=securityCard("Password recovery","Create a private backup in case you forget your password.",recoveryBody);

        PasswordField currentPassword=new PasswordField();currentPassword.setPromptText("Current password");
        PasswordField newPassword=new PasswordField();newPassword.setPromptText("New password · 6+ characters");
        PasswordField confirmPassword=new PasswordField();confirmPassword.setPromptText("Confirm new password");
        Button changePassword=new Button("Update password");changePassword.getStyleClass().add("dash-btn-primary");changePassword.setGraphic(icon("check",14,"#ffffff"));
        changePassword.setOnAction(event->{if(!DatabaseHandler.isStrongPassword(newPassword.getText()))showAlert("Password needs attention","Use at least 6 characters with uppercase, lowercase, a number and a symbol; no spaces.",AlertType.WARNING);else if(!newPassword.getText().equals(confirmPassword.getText()))showAlert("Passwords do not match","Enter the same new password twice.",AlertType.WARNING);else if(!DatabaseHandler.changePassword(userEmail,currentPassword.getText(),newPassword.getText()))showAlert("Could not update password","Check your current password and try again.",AlertType.ERROR);else{currentPassword.clear();newPassword.clear();confirmPassword.clear();showPrivacySafety(stage,userEmail);showAlert("Password updated","Your password was changed successfully.",AlertType.INFORMATION);}});
        VBox passwordBody=new VBox(9,labelled("Current password",currentPassword),labelled("New password",newPassword),labelled("Confirm new password",confirmPassword),changePassword);
        VBox passwordCard=securityCard("Change password","Use a unique password you do not use on other sites.",passwordBody);
        HBox credentialCards=new HBox(12,recoveryCard,passwordCard);HBox.setHgrow(recoveryCard,Priority.ALWAYS);HBox.setHgrow(passwordCard,Priority.ALWAYS);recoveryCard.setMaxWidth(Double.MAX_VALUE);passwordCard.setMaxWidth(Double.MAX_VALUE);

        List<String> activityItems=DatabaseHandler.getAccountActivity(userEmail);
        ListView<String> activity=new ListView<>();activity.getStyleClass().add("security-list");activity.setPrefHeight(Math.min(190,Math.max(90,activityItems.size()*43)));activity.setMaxHeight(200);
        activity.getItems().setAll(activityItems);activity.setPlaceholder(new Label("No account activity recorded yet."));
        activity.setCellFactory(list->new ListCell<String>(){private final Label text=new Label();private final HBox row=new HBox(9,icon("history",14,"#833AB4"),text);{text.getStyleClass().add("security-row-title");row.getStyleClass().add("security-activity-row");row.setAlignment(Pos.CENTER_LEFT);}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);if(empty||item==null){setGraphic(null);setText(null);return;}text.setText(item);setGraphic(row);setText(null);}});
        Label activityNote=new Label("This local app records sign-ins and security changes only. It does not store IP address or device location.");activityNote.setWrapText(true);activityNote.getStyleClass().add("security-note");
        VBox activityCard=securityCard("Recent account activity","Review recent sign-ins and changes made to your account.",activity,activityNote);

        List<String> reportItems=DatabaseHandler.getMySafetyReports(userEmail);
        ListView<String> reports=new ListView<>();reports.getStyleClass().add("security-list");reports.setPrefHeight(Math.min(175,Math.max(90,reportItems.size()*43)));reports.setMaxHeight(190);reports.getItems().setAll(reportItems);reports.setPlaceholder(new Label("No reports submitted yet."));
        reports.setCellFactory(list->new ListCell<String>(){private final Label text=new Label();private final HBox row=new HBox(9,icon("shield",14,"#833AB4"),text);{text.setWrapText(true);text.getStyleClass().add("security-row-title");row.getStyleClass().add("security-activity-row");row.setAlignment(Pos.CENTER_LEFT);}@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);if(empty||item==null){setGraphic(null);setText(null);return;}text.setText(item);setGraphic(row);setText(null);}});
        VBox reportsCard=securityCard("Your safety reports","Check the status of concerns you have submitted to the marketplace.",reports);
        HBox historyCards=new HBox(12,activityCard,reportsCard);HBox.setHgrow(activityCard,Priority.ALWAYS);HBox.setHgrow(reportsCard,Priority.ALWAYS);activityCard.setMaxWidth(Double.MAX_VALUE);reportsCard.setMaxWidth(Double.MAX_VALUE);

        Label dangerEyebrow=new Label("DANGER ZONE");dangerEyebrow.getStyleClass().add("security-danger-eyebrow");
        Label deleteTitle=new Label("Delete account and personal data");deleteTitle.getStyleClass().add("security-card-title");
        Label deleteInfo=new Label("Permanently removes your account, listings, purchase records, messages, saved items and reports from this local marketplace database.");deleteInfo.setWrapText(true);deleteInfo.getStyleClass().add("security-note");
        PasswordField deletePassword=new PasswordField();deletePassword.setPromptText("Confirm current password");
        TextField confirmation=new TextField();confirmation.setPromptText("Type DELETE to confirm");
        Button deleteAccount=new Button("Permanently delete account");deleteAccount.getStyleClass().add("dash-btn-danger");deleteAccount.setGraphic(icon("trash",14,"#ffffff"));
        deleteAccount.setOnAction(event->{if(!"DELETE".equals(confirmation.getText().trim())){showAlert("Confirmation required","Type DELETE to confirm account removal.",AlertType.WARNING);return;}if(deletePassword.getText().isEmpty()){showAlert("Password required","Enter your current password to verify account ownership.",AlertType.WARNING);return;}if(PremiumDialogs.confirm(getDialogOwner(),"Delete account permanently?","This cannot be undone. Your marketplace account and its related data will be removed.","Delete account",true)){if(DatabaseHandler.deleteAccount(userEmail,deletePassword.getText())){showAlert("Account deleted","Your account and associated marketplace data have been removed.",AlertType.INFORMATION);openLoginWindow(stage);}else showAlert("Could not delete account","The password was incorrect or the account could not be removed.",AlertType.ERROR);}});
        VBox dangerContent=new VBox(9,dangerEyebrow,deleteTitle,deleteInfo,labelled("Password",deletePassword),labelled("Confirmation",confirmation),deleteAccount);dangerContent.getStyleClass().add("security-danger-card");

        page.getChildren().addAll(hero,overview,privacyCard,blockedCard,credentialCards,historyCards,dangerContent);
        ScrollPane scroll=new ScrollPane(page);scroll.setFitToWidth(true);scroll.setPannable(true);scroll.getStyleClass().add("security-center-scroll");
        showPage(scroll);
    }

    private VBox securityCard(String titleText,String description,javafx.scene.Node... content) {
        Label heading=new Label(titleText);heading.getStyleClass().add("security-card-title");
        Label note=new Label(description);note.setWrapText(true);note.getStyleClass().add("security-note");
        VBox card=new VBox(10);card.getStyleClass().add("security-card");card.getChildren().addAll(heading,note);card.getChildren().addAll(content);
        return card;
    }

    private VBox securityStatusTile(String titleText,String value,boolean good,String iconName) {
        javafx.scene.Node mark=icon(iconName,15,good?"#16803C":"#A66A12");
        Label heading=new Label(titleText);heading.getStyleClass().add("security-status-label");
        Label status=new Label(value);status.getStyleClass().addAll("security-status-value",good?"security-status-good":"security-status-warning");
        VBox tile=new VBox(7,new HBox(7,mark,heading),status);tile.getStyleClass().add("security-status-tile");
        return tile;
    }

    private void showAdminPanel(String adminEmail) {
        if (!DatabaseHandler.isAdmin(adminEmail)) {
            showAlert("Access denied", "This account is not authorized to use the admin panel.", AlertType.ERROR);
            showViewProducts(adminEmail);
            return;
        }
        VBox box = new VBox(13);
        box.getStyleClass().add("dash-card");
        box.setPadding(new Insets(20));

        HBox heading = new HBox(12);
        heading.setAlignment(Pos.CENTER_LEFT);
        StackPane adminMark = new StackPane(icon("monitor", 20, "#ffffff"));
        adminMark.getStyleClass().add("admin-mark");
        Label title = new Label("Admin workspace");
        title.getStyleClass().add("dash-title");
        Label subtitle = new Label("A clear view of marketplace health, safety, and activity.");
        subtitle.getStyleClass().add("dash-subtitle");
        VBox headingText = new VBox(3, title, subtitle);
        Region headingSpacer = new Region(); HBox.setHgrow(headingSpacer, Priority.ALWAYS);
        Label role = new Label("ADMIN · " + adminEmail);
        role.getStyleClass().add("admin-role-pill");
        heading.getChildren().addAll(adminMark, headingText, headingSpacer, role);

        int[] counts = DatabaseHandler.getAdminCounts(adminEmail);
        int totalUsers = DatabaseHandler.getAdminUsers(adminEmail).size();
        int orderCount = DatabaseHandler.getAdminOrders(adminEmail).size();
        HBox metrics = new HBox(10, adminMetric("TOTAL ACCOUNTS", totalUsers),
                adminMetric("ACTIVE LISTINGS", counts[1]), adminMetric("OPEN REPORTS", counts[2]),
                adminMetric("COMPLETED ORDERS", orderCount), adminMetric("NEW SIGNUPS", DatabaseHandler.countUnreadAdminSignupNotifications(adminEmail)));
        metrics.getStyleClass().add("admin-metrics");
        for (javafx.scene.Node node : metrics.getChildren()) HBox.setHgrow(node, Priority.ALWAYS);

        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("admin-tabs");
        Tab overview = adminTab("Overview", adminOverviewContent(adminEmail, metrics, counts));
        Tab signups = adminSignupsTab(adminEmail);
        Tab users = adminUsersTab(adminEmail);
        Tab listings = adminListingsTab(adminEmail);
        Tab reports = adminReportsTab(adminEmail);
        Tab orders = adminOrdersTab(adminEmail);
        Tab support = adminSupportTab(adminEmail);
        Tab audit = adminAuditTab(adminEmail);
        tabs.getTabs().addAll(overview, signups, users, listings, reports, orders, support, audit);
        for (Tab tab : tabs.getTabs()) tab.setClosable(false);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        box.getChildren().addAll(heading, tabs);
        showPage(box);
    }

    private VBox adminOverviewContent(String adminEmail, HBox metrics, int[] counts) {
        VBox content = new VBox(16);
        content.setPadding(new Insets(16));
        Label overviewTitle = new Label("Marketplace at a glance");
        overviewTitle.getStyleClass().add("admin-overview-title");
        Label overviewHint = new Label("Live totals from the current marketplace database.");
        overviewHint.getStyleClass().add("admin-overview-hint");
        VBox metricSection = new VBox(5, overviewTitle, overviewHint, metrics);
        Label attentionTitle = new Label("Quick actions");
        attentionTitle.getStyleClass().add("admin-overview-title");
        Label attentionHint = new Label(counts[2] == 0
                ? "You are all caught up on open safety reports."
                : counts[2] + (counts[2] == 1 ? " safety report needs" : " safety reports need") + " your review.");
        attentionHint.getStyleClass().add("admin-overview-hint");
        Button reviewReports = new Button("Review reports");
        reviewReports.setGraphic(icon("shield", 15, "#ffffff"));
        reviewReports.getStyleClass().add("dash-btn-primary");
        Button moderateListings = new Button("Manage listings");
        moderateListings.setGraphic(icon("box", 15, "#833AB4"));
        moderateListings.getStyleClass().add("dash-btn-secondary");
        Button reviewSignups = new Button("New signups (" + DatabaseHandler.countUnreadAdminSignupNotifications(adminEmail) + ")");
        reviewSignups.setGraphic(icon("user", 15, "#833AB4"));
        reviewSignups.getStyleClass().add("dash-btn-secondary");
        Button manageUsers = new Button("Manage users");
        manageUsers.setGraphic(icon("user", 15, "#833AB4"));
        manageUsers.getStyleClass().add("dash-btn-secondary");
        HBox actions = new HBox(9, reviewReports, moderateListings, reviewSignups, manageUsers);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox actionSection = new VBox(9, attentionTitle, attentionHint, actions);
        actionSection.getStyleClass().add("admin-overview-panel");
        Label workflowTitle = new Label("Admin workflow");
        workflowTitle.getStyleClass().add("admin-overview-title");
        Label workflow = new Label("1  Review open reports   ·   2  Moderate suspicious listings   ·   3  Follow up on account or order issues   ·   4  Check Audit Log for recorded actions");
        workflow.setWrapText(true);
        workflow.getStyleClass().add("admin-overview-hint");
        VBox workflowPanel = new VBox(8, workflowTitle, workflow);
        workflowPanel.getStyleClass().add("admin-overview-panel");

        reviewReports.setOnAction(event -> selectAdminTab("Reports"));
        moderateListings.setOnAction(event -> selectAdminTab("Listings"));
        manageUsers.setOnAction(event -> selectAdminTab("Users"));
        reviewSignups.setOnAction(event -> selectAdminTab("New signups"));
        content.getChildren().addAll(metricSection, actionSection, workflowPanel);
        return content;
    }

    private void selectAdminTab(String title) {
        if (mainLayout == null) return;
        findTabPane(mainLayout).ifPresent(pane -> pane.getTabs().stream()
                .filter(tab -> title.equals(tab.getText())).findFirst().ifPresent(pane.getSelectionModel()::select));
    }

    private java.util.Optional<TabPane> findTabPane(javafx.scene.Node node) {
        if (node instanceof TabPane) return java.util.Optional.of((TabPane) node);
        if (node instanceof javafx.scene.Parent) {
            for (javafx.scene.Node child : ((javafx.scene.Parent) node).getChildrenUnmodifiable()) {
                java.util.Optional<TabPane> found = findTabPane(child);
                if (found.isPresent()) return found;
            }
        }
        return java.util.Optional.empty();
    }
    private VBox adminMetric(String caption, int count) {
        Label number = new Label(Integer.toString(count)); number.getStyleClass().add("admin-metric-number");
        Label label = new Label(caption); label.getStyleClass().add("admin-metric-label");
        VBox metric = new VBox(6, number, label); metric.getStyleClass().add("admin-metric-card");
        return metric;
    }

    private Tab adminTab(String title, javafx.scene.Node content) { return new Tab(title, content); }

    private Tab adminSignupsTab(String adminEmail) {
        VBox content = new VBox(10); content.setPadding(new Insets(15));
        Label heading = new Label("New student accounts"); heading.getStyleClass().add("admin-users-heading");
        Label hint = new Label("Private admin-only signup alerts. Review the display name, email and student ID; passwords are never included.");
        hint.getStyleClass().add("admin-users-hint"); hint.setWrapText(true);
        List<DatabaseHandler.Notification> allSignups = DatabaseHandler.getAdminSignupNotifications(adminEmail);
        Label count = new Label(); count.getStyleClass().add("admin-users-count");
        TextField search = new TextField(); search.setPromptText("Search name, email, or student ID"); search.getStyleClass().add("admin-search"); HBox.setHgrow(search, Priority.ALWAYS);
        Button refresh = new Button("Refresh"); refresh.getStyleClass().add("dash-btn-secondary"); refresh.setOnAction(event -> showAdminPanel(adminEmail));
        HBox tools = new HBox(9, search, count, refresh); tools.setAlignment(Pos.CENTER_LEFT);
        ListView<DatabaseHandler.Notification> list = new ListView<>(); list.getStyleClass().add("admin-users-list"); list.setFixedCellSize(70);
        list.setCellFactory(view -> new ListCell<DatabaseHandler.Notification>() {
            private final Label avatar = new Label(); private final Label name = new Label(); private final Label details = new Label();
            private final Label time = new Label(); private final Label badge = new Label(); private final Region spacer = new Region();
            private final VBox text = new VBox(3, name, details, time); private final HBox row = new HBox(10, avatar, text, spacer, badge);
            {
                avatar.getStyleClass().add("admin-user-avatar"); name.getStyleClass().add("admin-user-name");
                details.getStyleClass().add("admin-user-email"); time.getStyleClass().add("admin-user-meta");
                badge.getStyleClass().add("admin-user-state"); HBox.setHgrow(text, Priority.ALWAYS); HBox.setHgrow(spacer, Priority.ALWAYS);
                row.getStyleClass().add("admin-user-row"); row.setAlignment(Pos.CENTER_LEFT);
            }
            @Override protected void updateItem(DatabaseHandler.Notification item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                String displayName = item.getProductName() == null || item.getProductName().trim().isEmpty() ? "Student" : item.getProductName().trim();
                avatar.setText(displayName.substring(0, 1).toUpperCase(java.util.Locale.ROOT)); name.setText(displayName);
                details.setText(item.getMessage()); time.setText("Joined · " + formatChatTime(item.getCreatedAt()));
                badge.setText(item.isRead() ? "REVIEWED" : "NEW");
                badge.getStyleClass().removeAll("admin-user-state-active", "admin-user-state-admin", "admin-user-state-suspended");
                badge.getStyleClass().add(item.isRead() ? "admin-user-state-admin" : "admin-user-state-active");
                setGraphic(row); setText(null);
            }
        });
        list.setPlaceholder(new Label("No new account notifications yet.")); VBox.setVgrow(list, Priority.ALWAYS);
        Runnable filter = () -> {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            List<DatabaseHandler.Notification> filtered = allSignups.stream()
                    .filter(item -> ((item.getProductName() == null ? "" : item.getProductName()) + " " + item.getMessage()).toLowerCase(java.util.Locale.ROOT).contains(query))
                    .collect(java.util.stream.Collectors.toList());
            list.getItems().setAll(filtered);
            int unread = (int) filtered.stream().filter(item -> !item.isRead()).count();
            count.setText(unread + " new · " + filtered.size() + " total");
        };
        search.textProperty().addListener((obs, old, value) -> filter.run()); filter.run();
        Button markSelected = new Button("Mark reviewed"); markSelected.getStyleClass().add("dash-btn-secondary"); markSelected.setDisable(true);
        Button markAll = new Button("Mark all reviewed"); markAll.getStyleClass().add("dash-btn-primary");
        list.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> markSelected.setDisable(selected == null || selected.isRead()));
        markSelected.setOnAction(event -> {
            DatabaseHandler.Notification selected = list.getSelectionModel().getSelectedItem();
            if (selected != null && !selected.isRead()) { DatabaseHandler.markNotificationRead(selected.getId(), adminEmail); updateNotificationButton(adminEmail); showAdminPanel(adminEmail); }
        });
        markAll.setDisable(DatabaseHandler.countUnreadAdminSignupNotifications(adminEmail) == 0);
        markAll.setOnAction(event -> { DatabaseHandler.markAllAdminSignupNotificationsRead(adminEmail); updateNotificationButton(adminEmail); showAdminPanel(adminEmail); });
        HBox actions = new HBox(9, markSelected, markAll); actions.setAlignment(Pos.CENTER_RIGHT);
        content.getChildren().addAll(heading, hint, tools, list, actions);
        return adminTab("New signups", content);
    }
    private Tab adminUsersTab(String adminEmail) {
        VBox content = new VBox(10);
        content.setPadding(new Insets(14));
        Label heading = new Label("Student accounts");
        heading.getStyleClass().add("admin-users-heading");
        Label hint = new Label("Search accounts, review profile details, then choose an action. Passwords are never visible to admins.");
        hint.getStyleClass().add("admin-users-hint");
        hint.setWrapText(true);

        TextField search = adminSearch("Search name, email, or student ID");
        HBox.setHgrow(search, Priority.ALWAYS);
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All accounts", "Active", "Suspended", "Admins");
        statusFilter.setValue("All accounts");
        statusFilter.setPrefWidth(142);
        Label count = new Label();
        count.getStyleClass().add("admin-users-count");
        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("dash-btn-secondary");
        refresh.setOnAction(e -> showAdminPanel(adminEmail));
        HBox toolbar = new HBox(9, search, statusFilter, count, refresh);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        List<DatabaseHandler.AdminUser> allUsers = DatabaseHandler.getAdminUsers(adminEmail);
        ListView<DatabaseHandler.AdminUser> users = new ListView<>();
        users.getItems().setAll(allUsers);
        users.getStyleClass().add("admin-users-list");
        users.setFixedCellSize(66);
        users.setCellFactory(list -> new ListCell<DatabaseHandler.AdminUser>() {
            private final Label avatar = new Label();
            private final Label name = new Label();
            private final Label email = new Label();
            private final Label details = new Label();
            private final Label state = new Label();
            private final Region spacer = new Region();
            private final VBox text = new VBox(2, name, email, details);
            private final HBox row = new HBox(11, avatar, text, spacer, state);
            {
                avatar.getStyleClass().add("admin-user-avatar");
                name.getStyleClass().add("admin-user-name");
                email.getStyleClass().add("admin-user-email");
                details.getStyleClass().add("admin-user-meta");
                state.getStyleClass().add("admin-user-state");
                HBox.setHgrow(text, Priority.ALWAYS);
                HBox.setHgrow(spacer, Priority.ALWAYS);
                row.getStyleClass().add("admin-user-row");
                row.setAlignment(Pos.CENTER_LEFT);
            }
            @Override protected void updateItem(DatabaseHandler.AdminUser user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) { setGraphic(null); setText(null); return; }
                String displayName = user.name == null || user.name.trim().isEmpty() ? "Student" : user.name.trim();
                name.setText(displayName);
                email.setText(user.email == null ? "" : user.email);
                String studentId = user.studentId == null || user.studentId.trim().isEmpty() ? "No student ID" : "ID " + user.studentId.trim();
                details.setText(studentId + "  ·  " + (user.role == null || user.role.isBlank() ? "Student" : user.role));
                avatar.setText(displayName.substring(0, 1).toUpperCase(java.util.Locale.ROOT));
                boolean isAdmin = DatabaseHandler.isAdmin(user.email);
                state.setText(isAdmin ? "ADMIN" : user.disabled ? "SUSPENDED" : "ACTIVE");
                state.getStyleClass().removeAll("admin-user-state-admin", "admin-user-state-suspended", "admin-user-state-active");
                state.getStyleClass().add(isAdmin ? "admin-user-state-admin" : user.disabled ? "admin-user-state-suspended" : "admin-user-state-active");
                setGraphic(row);
                setText(null);
            }
        });
        users.setPlaceholder(new Label("No accounts match. Try changing your search or filter."));
        VBox.setVgrow(users, Priority.ALWAYS);

        Runnable applyFilter = () -> {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            String status = statusFilter.getValue();
            List<DatabaseHandler.AdminUser> filtered = allUsers.stream().filter(user -> {
                String searchable = ((user.name == null ? "" : user.name) + " " + (user.email == null ? "" : user.email) + " " + (user.studentId == null ? "" : user.studentId)).toLowerCase(java.util.Locale.ROOT);
                boolean matchesQuery = searchable.contains(query);
                boolean matchesStatus = "All accounts".equals(status)
                        || ("Active".equals(status) && !user.disabled && !DatabaseHandler.isAdmin(user.email))
                        || ("Suspended".equals(status) && user.disabled)
                        || ("Admins".equals(status) && DatabaseHandler.isAdmin(user.email));
                return matchesQuery && matchesStatus;
            }).collect(java.util.stream.Collectors.toList());
            users.getItems().setAll(filtered);
            count.setText(filtered.size() + (filtered.size() == 1 ? " account" : " accounts"));
        };
        search.textProperty().addListener((o, old, value) -> applyFilter.run());
        statusFilter.setOnAction(e -> applyFilter.run());
        applyFilter.run();

        Label selection = new Label("Select an account to enable admin actions.");
        selection.getStyleClass().add("admin-users-selection");
        Button resetPassword = new Button("Reset password");
        resetPassword.getStyleClass().add("dash-btn-secondary");
        resetPassword.setDisable(true);
        Button toggle = new Button("Suspend account");
        toggle.getStyleClass().add("dash-btn-danger");
        toggle.setDisable(true);
        users.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            boolean protectedAdmin = selected == null || DatabaseHandler.isAdmin(selected.email);
            resetPassword.setDisable(protectedAdmin);
            toggle.setDisable(protectedAdmin);
            if (selected == null) selection.setText("Select an account to enable admin actions.");
            else selection.setText((selected.name == null || selected.name.isBlank() ? "Student" : selected.name)
                    + "  ·  " + selected.email + "  ·  Student ID: "
                    + (selected.studentId == null || selected.studentId.isBlank() ? "—" : selected.studentId));
            toggle.setText(selected != null && selected.disabled ? "Restore account" : "Suspend account");
        });
        resetPassword.setOnAction(e -> {
            DatabaseHandler.AdminUser selected = users.getSelectionModel().getSelectedItem();
            if (selected != null && !DatabaseHandler.isAdmin(selected.email)) showTemporaryPasswordDialog(adminEmail, selected);
        });
        toggle.setOnAction(e -> {
            DatabaseHandler.AdminUser selected = users.getSelectionModel().getSelectedItem();
            if (selected == null || DatabaseHandler.isAdmin(selected.email)) return;
            boolean suspend = !selected.disabled;
            if (PremiumDialogs.confirm(getDialogOwner(), (suspend ? "Suspend " : "Restore ") + selected.name + "?",
                    suspend ? "This user will not be able to sign in until restored." : "This user will be able to sign in again.",
                    suspend ? "Suspend user" : "Restore user", suspend)) {
                if (DatabaseHandler.setUserDisabled(adminEmail, selected.email, suspend)) showAdminPanel(adminEmail);
                else showAlert("Could not update user", "Please try again.", AlertType.ERROR);
            }
        });
        HBox actions = new HBox(9, selection, new Region(), resetPassword, toggle);
        actions.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(selection, Priority.ALWAYS);
        HBox.setHgrow(actions.getChildren().get(1), Priority.ALWAYS);
        actions.getStyleClass().add("admin-users-actions");
        content.getChildren().addAll(heading, hint, toolbar, users, actions);
        return adminTab("Users", content);
    }
    private void showTemporaryPasswordDialog(String adminEmail, DatabaseHandler.AdminUser selected) {
        Stage reset=new Stage(); reset.initOwner(mainLayout.getScene().getWindow());
        reset.initModality(javafx.stage.Modality.APPLICATION_MODAL); reset.initStyle(javafx.stage.StageStyle.TRANSPARENT);
        reset.setTitle("Set temporary password · Student Marketplace");
        Label eyebrow=new Label("ADMIN ACCOUNT SUPPORT"); eyebrow.getStyleClass().add("premium-modal-eyebrow");
        Label title=new Label("Set a temporary password"); title.getStyleClass().add("premium-modal-title");
        Label subtitle=new Label("For " + selected.name + " · share it privately with the verified account owner.");
        subtitle.getStyleClass().add("premium-modal-subtitle"); subtitle.setWrapText(true);
        Button close=new Button("×"); close.getStyleClass().add("premium-modal-close"); close.setOnAction(e -> reset.close());
        Region spacer=new Region(); HBox.setHgrow(spacer,Priority.ALWAYS);
        HBox top=new HBox(eyebrow,spacer,close); top.setAlignment(Pos.CENTER_LEFT);
        VBox header=new VBox(8,top,title,subtitle); header.getStyleClass().add("premium-modal-header");
        PasswordField password=new PasswordField(); password.setPromptText("Temporary password (6+ characters)");
        PasswordField confirm=new PasswordField(); confirm.setPromptText("Confirm temporary password");
        Label note=new Label("Use at least 6 characters with uppercase, lowercase, a number, and a symbol. The password is stored as a hash; the admin panel cannot reveal it later.");
        note.getStyleClass().add("premium-modal-note"); note.setWrapText(true);
        VBox form=new VBox(14,labelled("Temporary password",password),labelled("Confirm password",confirm),note);
        form.getStyleClass().add("premium-modal-body");
        Button cancel=new Button("Cancel"); cancel.getStyleClass().add("dash-btn-secondary"); cancel.setOnAction(e -> reset.close());
        Button save=new Button("Save temporary password"); save.getStyleClass().add("dash-btn-primary");
        HBox actions=new HBox(10,cancel,save); actions.setAlignment(Pos.CENTER_RIGHT);
        VBox card=new VBox(0,header,form,actions); card.getStyleClass().add("premium-modal-card"); VBox.setMargin(actions,new Insets(0,24,22,24));
        StackPane root=new StackPane(card); root.getStyleClass().add("premium-modal-root");
        Scene scene=new Scene(root,520,440,Color.TRANSPARENT); attachStyle(scene); reset.setScene(scene);
        save.setOnAction(e -> {
            if (!DatabaseHandler.isStrongPassword(password.getText())) { showAlert("Password is too weak","Use 6+ characters with uppercase, lowercase, a number, and a symbol; no spaces.",AlertType.WARNING); return; }
            if (!password.getText().equals(confirm.getText())) { showAlert("Passwords do not match","Enter the same temporary password twice.",AlertType.WARNING); return; }
            if (!DatabaseHandler.adminSetUserPassword(adminEmail,selected.email,password.getText())) { showAlert("Reset failed","The account could not be updated.",AlertType.ERROR); return; }
            reset.close(); showAlert("Password reset","Temporary password set. The user can change it under Privacy & Safety after signing in.",AlertType.INFORMATION); showAdminPanel(adminEmail);
        });
        reset.showAndWait();
    }

    private Tab adminAuditTab(String adminEmail) {
        VBox content = new VBox(11); content.setPadding(new Insets(15));
        Label hint = new Label("A read-only trail of admin actions. Passwords and private support message contents are excluded.");
        hint.setWrapText(true); hint.getStyleClass().add("admin-users-hint");
        TextField search = new TextField(); search.setPromptText("Search action, target, or admin"); search.getStyleClass().add("admin-search");
        ComboBox<String> typeFilter = new ComboBox<>(); typeFilter.getItems().addAll("All activity", "Accounts", "Listings", "Reports", "Support"); typeFilter.setValue("All activity"); typeFilter.setPrefWidth(130);
        Label eventCount = new Label(); eventCount.getStyleClass().add("admin-users-count");
        Button refresh = new Button("Refresh"); refresh.getStyleClass().add("dash-btn-secondary"); refresh.setOnAction(event -> showAdminPanel(adminEmail));
        HBox tools = new HBox(9, search, typeFilter, eventCount, refresh); tools.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(search, Priority.ALWAYS);
        ListView<DatabaseHandler.AdminAuditEvent> list = new ListView<>(); list.getStyleClass().add("product-list");
        List<DatabaseHandler.AdminAuditEvent> allEvents = DatabaseHandler.getAdminAuditLog(adminEmail);
        list.setCellFactory(view -> new ListCell<DatabaseHandler.AdminAuditEvent>() {
            private final VBox card = new VBox(5);
            private final HBox row = new HBox(8);
            private final Label action = new Label(); private final Region spacer = new Region(); private final Label timestamp = new Label();
            private final Label detail = new Label();
            {
                action.getStyleClass().add("admin-audit-action"); timestamp.getStyleClass().add("admin-audit-meta");
                detail.getStyleClass().add("admin-audit-meta"); HBox.setHgrow(spacer, Priority.ALWAYS);
                row.getChildren().addAll(action, spacer, timestamp); card.getChildren().addAll(row, detail); card.getStyleClass().add("admin-audit-row");
            }
            @Override protected void updateItem(DatabaseHandler.AdminAuditEvent event, boolean empty) {
                super.updateItem(event, empty);
                if (empty || event == null) { setGraphic(null); setText(null); return; }
                action.setText(event.action); timestamp.setText(formatChatTime(event.createdAt));
                String target = (event.targetType == null ? "" : event.targetType) + (event.targetRef == null || event.targetRef.isEmpty() ? "" : " · " + event.targetRef);
                detail.setText("By " + event.actorEmail + (target.isEmpty() ? "" : "   ·   " + target)); setGraphic(card); setText(null);
            }
        });
        list.setPlaceholder(chatPlaceholder("No activity matches", "Admin actions will appear here as accounts, listings, reports, and support cases are managed."));
        VBox.setVgrow(list, Priority.ALWAYS);
        Runnable filterEvents = () -> {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            String type = typeFilter.getValue();
            List<DatabaseHandler.AdminAuditEvent> filtered = allEvents.stream().filter(item -> {
                String action = item.action == null ? "" : item.action.toLowerCase(java.util.Locale.ROOT);
                String text = (action + " " + item.actorEmail + " " + item.targetType + " " + item.targetRef).toLowerCase(java.util.Locale.ROOT);
                boolean matchesType = "All activity".equals(type)
                        || ("Accounts".equals(type) && "USER".equalsIgnoreCase(item.targetType) && !action.contains("support"))
                        || ("Listings".equals(type) && "PRODUCT".equalsIgnoreCase(item.targetType))
                        || ("Reports".equals(type) && "REPORT".equalsIgnoreCase(item.targetType))
                        || ("Support".equals(type) && action.contains("support"));
                return text.contains(query) && matchesType;
            }).collect(java.util.stream.Collectors.toList());
            list.getItems().setAll(filtered); eventCount.setText(filtered.size() + (filtered.size() == 1 ? " event" : " events"));
        };
        search.textProperty().addListener((obs, old, value) -> filterEvents.run()); typeFilter.setOnAction(event -> filterEvents.run()); filterEvents.run();
        content.getChildren().addAll(hint, tools, list);
        return adminTab("Audit Log", content);
    }
    private Tab adminSupportTab(String adminEmail) {
        VBox content = new VBox(12); content.setPadding(new Insets(16));
        Label hint = new Label("Private questions sent by students. Only the admin account can view and reply.");
        hint.setWrapText(true); hint.setStyle("-fx-text-fill:#716873;");
        ListView<DatabaseHandler.SupportMessage> inbox = new ListView<>();
        inbox.getStyleClass().add("product-list");
        inbox.setCellFactory(list -> new ListCell<DatabaseHandler.SupportMessage>() {
            private final VBox card = new VBox(5);
            private final HBox heading = new HBox(8);
            private final Label sender = new Label(); private final Region spacer = new Region(); private final Label time = new Label();
            private final Label body = new Label();
            {
                sender.setStyle("-fx-font-size:12px;-fx-font-weight:bold;-fx-text-fill:#29242E;");
                time.setStyle("-fx-font-size:10px;-fx-text-fill:#918895;");
                body.setStyle("-fx-font-size:12px;-fx-text-fill:#665D68;"); body.setWrapText(true);
                HBox.setHgrow(spacer,Priority.ALWAYS); heading.getChildren().addAll(sender,spacer,time);
                card.getChildren().addAll(heading,body); card.setPadding(new Insets(12));
                card.setStyle("-fx-background-color:white;-fx-background-radius:12;-fx-border-color:#E7E0E8;-fx-border-radius:12;");
            }
            @Override protected void updateItem(DatabaseHandler.SupportMessage item, boolean empty) {
                super.updateItem(item,empty);
                if (empty || item==null) { setGraphic(null); setText(null); return; }
                String student = item.mine ? "Admin reply to " + item.recipientEmail : item.senderName + " · " + item.senderEmail;
                sender.setText(student); time.setText(formatChatTime(item.createdAt)); body.setText(item.message);
                setGraphic(card); setText(null);
            }
        });
        inbox.getItems().setAll(DatabaseHandler.getAdminSupportMessages(adminEmail));
        inbox.setPlaceholder(new Label("No private questions yet.")); VBox.setVgrow(inbox,Priority.ALWAYS);
        TextArea reply = new TextArea(); reply.setPromptText("Reply privately to the selected student…"); reply.setWrapText(true); reply.setPrefRowCount(2);
        reply.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().length() <= 2000 ? change : null));
        Button send = new Button("Send reply"); send.getStyleClass().add("dash-btn-primary"); send.setDisable(true);
        inbox.getSelectionModel().selectedItemProperty().addListener((obs,old,item) -> send.setDisable(item==null));
        send.setOnAction(event -> {
            DatabaseHandler.SupportMessage selected=inbox.getSelectionModel().getSelectedItem();
            if (selected==null || reply.getText().trim().isEmpty()) return;
            String target=selected.mine ? selected.recipientEmail : selected.senderEmail;
            if (DatabaseHandler.sendSupportMessage(adminEmail,target,reply.getText())) {
                reply.clear(); inbox.getItems().setAll(DatabaseHandler.getAdminSupportMessages(adminEmail));
            } else showAlert("Reply not sent","The student account could not be reached.",AlertType.ERROR);
        });
        content.getChildren().addAll(hint,inbox,reply,send);
        return adminTab("Support",content);
    }

    private Tab adminListingsTab(String adminEmail) {
        VBox content = new VBox(12);
        content.setPadding(new Insets(16));
        ListView<String> listings = new ListView<>();
        listings.setCellFactory(p -> new ProductCell());
        List<String> allListings = DatabaseHandler.getAdminProducts(adminEmail);
        listings.getItems().setAll(allListings);
        listings.getStyleClass().add("product-list");
        listings.setPlaceholder(new Label("No available listings."));
        VBox.setVgrow(listings, Priority.ALWAYS);
        TextField search = adminSearch("Search product name, seller, or category"); search.getStyleClass().add("admin-search");
        ComboBox<String> categoryFilter = new ComboBox<>(); categoryFilter.getItems().addAll("All categories", "Books", "Electronics", "Fashion", "Accessories", "Furniture", "Stationery", "Clothing", "Others", "General"); categoryFilter.setValue("All categories"); categoryFilter.setPrefWidth(145);
        Label listingCount = new Label(); listingCount.getStyleClass().add("admin-users-count");
        Button refresh = new Button("Refresh"); refresh.getStyleClass().add("dash-btn-secondary"); refresh.setOnAction(e -> showAdminPanel(adminEmail));
        Runnable filterListings = () -> {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            String category = categoryFilter.getValue();
            List<String> filtered = allListings.stream().filter(item -> item.toLowerCase(java.util.Locale.ROOT).contains(query)
                    && ("All categories".equals(category) || field(item, "Category").equalsIgnoreCase(category)))
                    .collect(java.util.stream.Collectors.toList());
            listings.getItems().setAll(filtered);
            listingCount.setText(filtered.size() + (filtered.size() == 1 ? " listing" : " listings"));
        };
        search.textProperty().addListener((o, old, value) -> filterListings.run()); categoryFilter.setOnAction(e -> filterListings.run()); filterListings.run();
        Label moderationHint = new Label("Select a listing to review or remove it from the marketplace."); moderationHint.getStyleClass().add("admin-users-hint");
        HBox tools = new HBox(9, search, categoryFilter, listingCount, refresh); tools.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(search, Priority.ALWAYS);        Button remove = new Button("Delete selected listing");
        remove.setGraphic(icon("trash", 15, "#C13584"));
        remove.getStyleClass().add("dash-btn-danger");
        remove.setDisable(true);
        listings.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> remove.setDisable(selected == null));
        remove.setOnAction(e -> {
            String selected = listings.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            if (PremiumDialogs.confirm(getDialogOwner(), "Delete listing?", "Delete “" + field(selected, "Title") + "” from the marketplace? This action cannot be undone.", "Delete listing", true)) {
                if (DatabaseHandler.deleteProductAsAdmin(adminEmail, idOf(selected))) showAdminPanel(adminEmail);
                else showAlert("Could not remove listing", "The listing may already have been removed.", AlertType.ERROR);
            }
        });
        content.getChildren().addAll(moderationHint, tools, listings, remove);
        return adminTab("Listings", content);
    }

    private Tab adminOrdersTab(String adminEmail) {
        VBox content = new VBox(13);
        content.setPadding(new Insets(18));
        content.setStyle("-fx-background-color:white;");
        Label heading = new Label("Orders & conversations");
        heading.setStyle("-fx-text-fill:#29242E;-fx-font-size:17px;-fx-font-weight:bold;");
        Label subtitle = new Label("Read-only audit of completed purchases and messages for each order.");
        subtitle.setStyle("-fx-text-fill:#716873;-fx-font-size:12px;");

        List<DatabaseHandler.AdminOrder> allOrders = DatabaseHandler.getAdminOrders(adminEmail);
        Label count = new Label(allOrders.size() + (allOrders.size() == 1 ? " order" : " orders"));
        count.getStyleClass().add("purchase-count");
        TextField search = adminSearch("Search product, buyer, seller, or payment method...");
        search.getStyleClass().add("admin-search");
        Button refresh = new Button("Refresh"); refresh.getStyleClass().add("dash-btn-secondary");
        refresh.setOnAction(e -> showAdminPanel(adminEmail));
        HBox searchRow = new HBox(10, search, count, refresh); searchRow.setAlignment(Pos.CENTER_LEFT);

        ListView<DatabaseHandler.AdminOrder> orders = new ListView<>();
        orders.getStyleClass().add("product-list");
        orders.getItems().setAll(allOrders);
        orders.setPrefHeight(220);
        orders.setMinHeight(140);
        orders.setPlaceholder(new Label("No completed purchases have been recorded yet."));
        orders.setCellFactory(view -> new ListCell<DatabaseHandler.AdminOrder>() {
            private final Label product = new Label();
            private final Label buyer = new Label();
            private final Label amount = new Label();
            private final Label method = new Label();
            private final Region spacer = new Region();
            private final VBox labels = new VBox(5);
            private final VBox card = new VBox(7);
            private final HBox top = new HBox(10);
            {
                product.setStyle("-fx-text-fill:#29242E;-fx-font-size:13px;-fx-font-weight:bold;");
                buyer.setStyle("-fx-text-fill:#716873;-fx-font-size:11px;");
                amount.setStyle("-fx-text-fill:#29242E;-fx-font-size:12px;-fx-font-weight:bold;");
                method.setStyle("-fx-text-fill:#833AB4;-fx-background-color:#F6EDF8;-fx-background-radius:30;-fx-padding:5 8;-fx-font-size:10px;-fx-font-weight:bold;");
                labels.getChildren().addAll(product,buyer);
                HBox.setHgrow(spacer,Priority.ALWAYS); top.setAlignment(Pos.CENTER_LEFT); top.getChildren().addAll(labels,spacer,amount);
                card.getChildren().addAll(top,method); card.setPadding(new Insets(11,13,11,13));
                card.setStyle("-fx-background-color:white;-fx-background-radius:12;-fx-border-color:#E7E0E8;-fx-border-radius:12;");
            }
            @Override protected void updateItem(DatabaseHandler.AdminOrder order, boolean empty) {
                super.updateItem(order,empty);
                if (empty || order==null) { setGraphic(null); setText(null); return; }
                product.setText(order.productName == null ? "Product" : order.productName);
                buyer.setText("Buyer: " + order.buyerName + "  ·  Seller: " + order.sellerName);
                amount.setText("BDT " + String.format(java.util.Locale.ROOT,"%.2f",order.price));
                method.setText(order.paymentMethod);
                setGraphic(card); setText(null);
            }
        });
        search.textProperty().addListener((obs,old,value) -> {
            String q=value.toLowerCase(java.util.Locale.ROOT).trim();
            orders.getItems().setAll(allOrders.stream().filter(o -> (o.productName+" "+o.buyerName+" "+o.buyerEmail+" "+o.sellerName+" "+o.sellerEmail+" "+o.paymentMethod)
                    .toLowerCase(java.util.Locale.ROOT).contains(q)).collect(java.util.stream.Collectors.toList()));
        });

        Label auditBadge = new Label("ADMIN AUDIT · READ ONLY");
        auditBadge.setStyle("-fx-text-fill:#29242E;-fx-font-size:10px;-fx-font-weight:bold;-fx-background-color:#F6EDF8;-fx-background-radius:30;-fx-padding:6 10;");
        Label detailsTitle = new Label("Select an order to inspect its details");
        detailsTitle.setStyle("-fx-text-fill:#29242E;-fx-font-size:14px;-fx-font-weight:bold;");
        Label details = new Label("Buyer, seller, payment preference, and order time will appear here.");
        details.setWrapText(true); details.setStyle("-fx-text-fill:#665D68;-fx-font-size:11px;-fx-line-spacing:3px;");
        VBox orderDetails = new VBox(9, new HBox(auditBadge), detailsTitle, details);
        orderDetails.setPadding(new Insets(14));
        orderDetails.setStyle("-fx-background-color:#FCFAF8;-fx-background-radius:12;-fx-border-color:#E7E0E8;-fx-border-radius:12;");

        Label messagesTitle = new Label("Order messages");
        messagesTitle.setStyle("-fx-text-fill:#29242E;-fx-font-size:13px;-fx-font-weight:bold;");
        ListView<DatabaseHandler.AdminOrderMessage> messages = new ListView<>();
        messages.getStyleClass().add("product-list");
        messages.setPrefHeight(200); messages.setMinHeight(120);
        messages.setPlaceholder(new Label("No buyer–seller messages are recorded for this order."));
        messages.setCellFactory(view -> new ListCell<DatabaseHandler.AdminOrderMessage>() {
            private final Label sender = new Label();
            private final Label time = new Label();
            private final Label text = new Label();
            private final Region spacer = new Region();
            private final HBox header = new HBox(8);
            private final VBox card = new VBox(7);
            {
                sender.setStyle("-fx-text-fill:#29242E;-fx-font-size:11px;-fx-font-weight:bold;");
                time.setStyle("-fx-text-fill:#918895;-fx-font-size:10px;");
                text.setStyle("-fx-text-fill:#514650;-fx-font-size:12px;"); text.setWrapText(true); text.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(spacer,Priority.ALWAYS); header.getChildren().addAll(sender,spacer,time);
                card.getChildren().addAll(header,text); card.setPadding(new Insets(11,13,11,13));
                card.setStyle("-fx-background-color:white;-fx-background-radius:11;-fx-border-color:#E7E0E8;-fx-border-radius:11;");
            }
            @Override protected void updateItem(DatabaseHandler.AdminOrderMessage message, boolean empty) {
                super.updateItem(message,empty);
                if (empty || message==null) { setGraphic(null); setText(null); return; }
                sender.setText(message.senderRole+" · "+message.senderName+" · "+message.senderEmail);
                time.setText(message.sentAt == null ? "" : message.sentAt);
                text.setText(message.message);
                setGraphic(card); setText(null);
            }
        });
        orders.getSelectionModel().selectedItemProperty().addListener((obs,old,selected) -> {
            if (selected == null) {
                detailsTitle.setText("Select an order to inspect its details");
                details.setText("Buyer, seller, payment preference, and order time will appear here.");
                messages.getItems().clear();
            } else {
                detailsTitle.setText("Order #"+selected.productId+" · "+selected.productName);
                details.setText("Category: "+selected.category+"\nAmount: BDT "+String.format(java.util.Locale.ROOT,"%.2f",selected.price)
                        +"\nPayment preference: "+selected.paymentMethod+"\nOrder time: "+selected.purchasedAt
                        +"\n\nBuyer: "+selected.buyerName+" · "+selected.buyerEmail+" · Student ID: "+(selected.buyerStudentId==null?"—":selected.buyerStudentId)
                        +"\nSeller: "+selected.sellerName+" · "+selected.sellerEmail+" · Student ID: "+(selected.sellerStudentId==null?"—":selected.sellerStudentId));
                messages.getItems().setAll(DatabaseHandler.getAdminOrderMessages(adminEmail,selected.productId));
            }
        });
        if (!orders.getItems().isEmpty()) orders.getSelectionModel().selectFirst();
        VBox detailColumn = new VBox(10, orderDetails, messagesTitle, messages);
        VBox.setVgrow(messages,Priority.ALWAYS);
        VBox contentColumn = new VBox(10, heading, subtitle, searchRow, orders, detailColumn);
        VBox.setVgrow(detailColumn,Priority.ALWAYS);
        contentColumn.setPadding(new Insets(18));
        contentColumn.setStyle("-fx-background-color:white;");
        ScrollPane scroll = new ScrollPane(contentColumn); scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;-fx-border-color:transparent;");
        return adminTab("Orders & Chats",scroll);
    }

    private Tab adminReportsTab(String adminEmail) {
        VBox content = new VBox(14);
        content.setPadding(new Insets(18));content.getStyleClass().add("admin-report-content");
        Label heading = new Label("Safety reports"); heading.getStyleClass().add("admin-report-heading");
        Label hint = new Label("Review student concerns and record a clear outcome."); hint.getStyleClass().add("admin-report-hint");
        ListView<DatabaseHandler.AdminReport> reports = new ListView<>();
        List<DatabaseHandler.AdminReport> allReports = DatabaseHandler.getAdminReports(adminEmail);
        reports.getItems().setAll(allReports);
        reports.getStyleClass().add("product-list");
        reports.setCellFactory(list -> new ListCell<DatabaseHandler.AdminReport>() {
            private final Label reason = new Label();
            private final Label summaryLine = new Label();
            private final Label state = new Label();
            private final Region spacer = new Region();
            private final HBox row = new HBox(10);
            private final VBox labels = new VBox(6);
            private final VBox card = new VBox(7);
            { reason.getStyleClass().add("admin-report-reason");summaryLine.getStyleClass().add("admin-report-summary");summaryLine.setMaxWidth(600); summaryLine.setEllipsisString("…");
              HBox.setHgrow(spacer, Priority.ALWAYS); row.setAlignment(Pos.CENTER_LEFT); row.getChildren().addAll(reason, spacer, state);
              state.getStyleClass().add("admin-report-state");labels.getChildren().addAll(row, summaryLine); card.getChildren().add(labels); card.setPadding(new Insets(12,14,12,14));card.getStyleClass().add("admin-report-card"); }
            @Override protected void updateItem(DatabaseHandler.AdminReport report, boolean empty) {
                super.updateItem(report, empty);
                if (empty || report == null) { setGraphic(null); setText(null); return; }
                reason.setText("#" + report.id + "  ·  " + report.reason);
                String firstLine = report.summary == null ? "" : report.summary.replace('\n', ' ');
                summaryLine.setText(firstLine);
                state.setText(report.status);
                boolean open = "OPEN".equals(report.status);
                state.getStyleClass().removeAll("report-open","report-closed");state.getStyleClass().add(open?"report-open":"report-closed");
                setGraphic(card); setText(null);
            }
        });
        reports.setPlaceholder(new Label("No safety reports yet."));
        reports.setMinHeight(170);
        reports.setPrefHeight(270);
        VBox.setVgrow(reports, Priority.ALWAYS);
        TextField search = adminSearch("Search reason, listing, reporter, or seller");
        search.getStyleClass().add("admin-search");
        ComboBox<String> reportFilter = new ComboBox<>(); reportFilter.getItems().addAll("All reports", "Open", "Resolved", "Dismissed"); reportFilter.setValue("All reports"); reportFilter.setPrefWidth(132);
        Label reportCount = new Label(); reportCount.getStyleClass().add("admin-users-count");
        Runnable filterReports = () -> {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
            String state = reportFilter.getValue();
            List<DatabaseHandler.AdminReport> filtered = allReports.stream().filter(report ->
                    (report.summary + " " + report.reason + " " + report.status).toLowerCase(java.util.Locale.ROOT).contains(query)
                    && ("All reports".equals(state) || report.status.equalsIgnoreCase(state))).collect(java.util.stream.Collectors.toList());
            reports.getItems().setAll(filtered);
            reportCount.setText(filtered.size() + (filtered.size() == 1 ? " report" : " reports"));
        };
        search.textProperty().addListener((o, old, value) -> filterReports.run());
        reportFilter.setOnAction(e -> filterReports.run()); filterReports.run();
        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("dash-btn-secondary");
        refresh.setOnAction(e -> showAdminPanel(adminEmail));
        HBox searchRow = new HBox(9, search, reportFilter, reportCount, refresh); searchRow.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(search, Priority.ALWAYS);
        Label detailTitle = new Label("Report details"); detailTitle.getStyleClass().add("admin-report-detail-title");
        Label summary = new Label("Select a report above to review its listing, people involved, reason, and submitted details.");
        summary.setWrapText(true); summary.setMaxWidth(Double.MAX_VALUE);
        summary.getStyleClass().add("admin-report-detail-text");
        VBox detailCard = new VBox(8, detailTitle, summary);detailCard.getStyleClass().add("admin-report-detail-card");
        detailCard.setPadding(new Insets(14));
        reports.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            detailTitle.setText(selected == null ? "Report details" : "Report #" + selected.id + " · " + selected.status);
            summary.setText(selected == null ? "Select a report above to review its listing, people involved, reason, and submitted details." : selected.summary);
        });
        Button resolve = new Button("Mark resolved");
        resolve.getStyleClass().add("dash-btn-primary");
        Button dismiss = new Button("Dismiss report");
        dismiss.getStyleClass().add("dash-btn-danger");
        resolve.setDisable(true); dismiss.setDisable(true);
        reports.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            boolean open = selected != null && "OPEN".equals(selected.status);
            resolve.setDisable(!open); dismiss.setDisable(!open);
        });
        resolve.setOnAction(e -> reviewAdminReport(adminEmail, reports.getSelectionModel().getSelectedItem(), "RESOLVED"));
        dismiss.setOnAction(e -> reviewAdminReport(adminEmail, reports.getSelectionModel().getSelectedItem(), "DISMISSED"));
        HBox actions = new HBox(10, resolve, dismiss); actions.setAlignment(Pos.CENTER_RIGHT);
        content.getChildren().addAll(heading, hint, searchRow, reports, detailCard, actions);
        ScrollPane reportScroll = new ScrollPane(content);
        reportScroll.setFitToWidth(true);
        reportScroll.setStyle("-fx-background-color:transparent;-fx-background:transparent;-fx-border-color:transparent;");
        return adminTab("Reports", reportScroll);
    }

    private TextField adminSearch(String prompt) {
        TextField search = new TextField();
        search.setPromptText(prompt);
        HBox.setHgrow(search, Priority.ALWAYS);
        return search;
    }

    private void reviewAdminReport(String adminEmail, DatabaseHandler.AdminReport report, String status) {
        if (report != null && DatabaseHandler.reviewReport(adminEmail, report.id, status)) showAdminPanel(adminEmail);
        else if (report != null) showAlert("Could not update report", "Please try again.", AlertType.ERROR);
    }

    private ListView<String> createSimpleListView(String tagColor) {
        ListView<String> listView = new ListView<>();
        VBox.setVgrow(listView, Priority.ALWAYS);

        listView.setCellFactory(param -> new ListCell<String>() {
            private final VBox cardContainer = new VBox(4);
            private final Label titleLabel = new Label();
            private final Label infoLabel = new Label();

            {
                titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #2B242D;");
                infoLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + tagColor + ";");
                cardContainer.setPadding(new Insets(8, 12, 8, 12));
                cardContainer.setStyle("-fx-background-color: #ffffff; -fx-border-color: #E5DDE6; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                cardContainer.getChildren().addAll(titleLabel, infoLabel);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    titleLabel.setText(item.split("\\|")[0].trim());
                    infoLabel.setText(item.contains("|") ? item.substring(item.indexOf("|") + 1).trim() : "");
                    setGraphic(cardContainer);
                }
            }
        });
        return listView;
    }

    public void openLoginWindow(Stage stage) {
        if(badgeRefreshTimeline!=null){badgeRefreshTimeline.stop();badgeRefreshTimeline=null;}
        if(presenceRefreshTimeline!=null){presenceRefreshTimeline.stop();presenceRefreshTimeline=null;}
        if(chatRefreshTimeline!=null){chatRefreshTimeline.stop();chatRefreshTimeline=null;}
        if(activeChatPresenceEmail!=null){DatabaseHandler.updateChatPresence(activeChatPresenceEmail,false,false);activeChatPresenceEmail=null;}
        else if(signedInPresenceEmail!=null){DatabaseHandler.updateChatPresence(signedInPresenceEmail,false,false);}
        signedInPresenceEmail=null;
        AnchorPane root = new AnchorPane();
        root.setPrefSize(600, 480);

        AnchorPane cardBox = new AnchorPane();
        cardBox.setLayoutX(140); cardBox.setLayoutY(30);
        cardBox.setPrefSize(320, 410);
        cardBox.getStyleClass().add("card-box");

        Label title = new Label("Student Marketplace");
        title.setLayoutX(40); title.setLayoutY(40);
        title.setGraphic(marketplaceLogo(30));
        title.setGraphicTextGap(9);
        title.getStyleClass().add("header-title");

        Label subTitle = new Label("Sign in to access your account");
        subTitle.setLayoutX(65); subTitle.setLayoutY(78);
        subTitle.getStyleClass().add("sub-title");

        TextField emailF = new TextField(); emailF.setPromptText("Email Address"); emailF.setLayoutX(30); emailF.setLayoutY(120); emailF.setPrefWidth(260);
        PasswordField passF = new PasswordField(); passF.setPromptText("Password"); passF.setLayoutX(30); passF.setLayoutY(165); passF.setPrefWidth(260);

        Button loginBtn = new Button("Log In");
        loginBtn.setLayoutX(30); loginBtn.setLayoutY(220); loginBtn.setPrefWidth(260); loginBtn.setPrefHeight(34);
        loginBtn.getStyleClass().add("btn-primary");

        loginBtn.setOnAction(e -> {
            String email = emailF.getText().trim();
            String password = passF.getText();
            if (email.isEmpty() || password == null || password.isEmpty()) {
                showAlert("Missing login details", "Enter both your email and password to sign in.", AlertType.WARNING);
                return;
            }
            if (DatabaseHandler.loginUser(email, password)) {
                openMainDashboardLayout(stage, email);
            } else {
                showAlert("Error", "Invalid Email or Password!", AlertType.ERROR);
            }
        });

        Button forgotBtn = new Button("Forgot password?");
        forgotBtn.setLayoutX(30); forgotBtn.setLayoutY(270); forgotBtn.setPrefWidth(260);
        forgotBtn.getStyleClass().add("btn-secondary");
        forgotBtn.setOnAction(e -> showForgotPasswordDialog(stage, emailF.getText().trim()));

        Button adminSetupBtn = new Button("Admin account setup");
        adminSetupBtn.setLayoutX(30); adminSetupBtn.setLayoutY(305); adminSetupBtn.setPrefWidth(260);
        adminSetupBtn.getStyleClass().add("btn-secondary");
        adminSetupBtn.setOnAction(e -> showAdminAccountSetup(stage));

        Button regGoBtn = new Button("Don't have an account? Sign up");
        regGoBtn.setLayoutX(30); regGoBtn.setLayoutY(340); regGoBtn.setPrefWidth(260);
        regGoBtn.getStyleClass().add("btn-secondary");
        regGoBtn.setOnAction(e -> openRegisterWindow(stage));

        cardBox.getChildren().addAll(title, subTitle, emailF, passF, loginBtn, forgotBtn, adminSetupBtn, regGoBtn);
        root.getChildren().add(cardBox);

        Scene scene = new Scene(root, 600, 480);
        attachStyle(scene);

        stage.setTitle("Student Marketplace - Login");
        stage.setScene(scene);
    }

    private void showAdminAccountSetup(Stage owner) {
        if (DatabaseHandler.isAdminAccountRegistered()) {
            PremiumDialogs.show(owner, "Admin account already exists", "The admin account is already set up. Use Forgot password on the login screen to recover access with the admin email and its recovery method.", AlertType.INFORMATION); return;
        }
        Stage setup=new Stage(); setup.initOwner(owner); setup.initModality(javafx.stage.Modality.APPLICATION_MODAL); setup.initStyle(javafx.stage.StageStyle.TRANSPARENT); setup.setTitle("Admin account setup");
        Label eyebrow=new Label("ONE-TIME ADMIN SETUP"); eyebrow.getStyleClass().add("premium-modal-eyebrow");
        Label title=new Label("Create admin account"); title.getStyleClass().add("premium-modal-title");
        Label subtitle=new Label("Only the configured admin email can be registered. Choose a password you will use to sign in."); subtitle.getStyleClass().add("premium-modal-subtitle"); subtitle.setWrapText(true);
        Button close=new Button("×"); close.getStyleClass().add("premium-modal-close"); close.setOnAction(e->setup.close()); Region spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);HBox top=new HBox(eyebrow,spacer,close);top.setAlignment(Pos.CENTER_LEFT);
        VBox header=new VBox(8,top,title,subtitle);header.getStyleClass().add("premium-modal-header");
        Label email=new Label("Admin email  ·  "+DatabaseHandler.configuredAdminEmail()); email.setWrapText(true);
        TextField name=new TextField();name.setPromptText("Admin display name");
        PasswordField password=new PasswordField();password.setPromptText("Create password — at least 6 characters");
        PasswordField confirm=new PasswordField();confirm.setPromptText("Confirm password");
        Label rules=new Label("Password rules: 6–128 characters, no spaces. The password you enter here will be your login password.");rules.setWrapText(true);rules.getStyleClass().add("premium-modal-note");
        Label status=new Label("Password strength: not entered");status.getStyleClass().add("premium-modal-note");
        password.textProperty().addListener((obs,oldValue,value)->{if(value.isEmpty())status.setText("Password strength: not entered");else if(value.length()>=6&&!value.matches(".*\\s.*"))status.setText("Minimum length met");else status.setText("Enter at least 6 characters without spaces.");});
        Button cancel=new Button("Cancel");cancel.getStyleClass().add("dash-btn-secondary");cancel.setOnAction(e->setup.close());
        Button create=new Button("Create admin account");create.getStyleClass().add("dash-btn-primary");create.setGraphic(icon("check",15,"#ffffff"));
        create.setOnAction(e->{if(name.getText().trim().length()<2){showAlert("Name required","Enter an admin display name.",AlertType.WARNING);return;}if(password.getText().length()<6||password.getText().matches(".*\\s.*")){showAlert("Password needs attention","Use at least 6 characters with no spaces.",AlertType.WARNING);return;}if(!password.getText().equals(confirm.getText())){showAlert("Passwords do not match","Enter the same password in both fields.",AlertType.WARNING);return;}String recovery=DatabaseHandler.createAdminAccount(name.getText(),password.getText());if(recovery==null){showAlert("Setup could not finish","The admin account may already exist. Use Forgot password if it has already been created.",AlertType.WARNING);return;}password.clear();confirm.clear();setup.close();showAlert("Admin account created","Sign in with "+DatabaseHandler.configuredAdminEmail()+" and the password you just set. Save this one-time recovery code privately:\n\n"+recovery,AlertType.INFORMATION);openLoginWindow(owner);});
        HBox actions=new HBox(10,cancel,create);actions.setAlignment(Pos.CENTER_RIGHT);
        VBox body=new VBox(12,email,labelled("Admin name",name),labelled("Password",password),labelled("Confirm password",confirm),rules,status,actions);body.getStyleClass().add("premium-modal-body");
        VBox root=new VBox(header,body);root.getStyleClass().add("premium-modal-card");Scene scene=new Scene(root,500,480);scene.setFill(Color.TRANSPARENT);attachStyle(scene);setup.setScene(scene);setup.showAndWait();
    }
    private void showForgotPasswordDialog(Stage owner, String suggestedEmail) {
        Stage reset = new Stage(); reset.initOwner(owner); reset.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        reset.initStyle(javafx.stage.StageStyle.TRANSPARENT); reset.setTitle("Reset password · Student Marketplace");
        Label eyebrow = new Label("ACCOUNT RECOVERY"); eyebrow.getStyleClass().add("premium-modal-eyebrow");
        Label title = new Label("Reset your password"); title.getStyleClass().add("premium-modal-title");
        Label subtitle = new Label("Get a one-time code by email, or use the recovery code you saved earlier.");
        subtitle.getStyleClass().add("premium-modal-subtitle"); subtitle.setWrapText(true);
        Button close = new Button("×"); close.getStyleClass().add("premium-modal-close"); close.setOnAction(e -> reset.close());
        Region spacer = new Region(); HBox.setHgrow(spacer,Priority.ALWAYS);
        HBox top = new HBox(eyebrow,spacer,close); top.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(8,top,title,subtitle); header.getStyleClass().add("premium-modal-header");
        TextField email = new TextField(suggestedEmail==null?"":suggestedEmail); email.setPromptText("Account email");
        TextField code = new TextField(); code.setPromptText("6-digit code or older saved code");
        code.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("[A-Fa-f0-9-]{0,35}") ? change : null));
        Button emailCodeButton = new Button("Email me a code"); emailCodeButton.getStyleClass().add("dash-btn-secondary");
        emailCodeButton.setGraphic(icon("message",14,"#29242E"));
        Label emailStatus = new Label(EmailService.isConfigured()
                ? "Email codes expire in 15 minutes. Requests are limited to 5 per day."
                : "Email delivery is not configured yet. Your saved recovery code will still work.");
        emailStatus.getStyleClass().add("premium-modal-note"); emailStatus.setWrapText(true);
        emailCodeButton.setDisable(!EmailService.isConfigured());
        emailCodeButton.setOnAction(event -> {
            if (!DatabaseHandler.isValidEmail(email.getText())) {
                showAlert("Enter a valid email","Type the email address linked to your account.",AlertType.WARNING); return;
            }
            emailCodeButton.setDisable(true); emailStatus.setText("Sending code securely…");
            String address=email.getText().trim();
            Thread worker=new Thread(() -> {
                DatabaseHandler.EmailResetRequestStatus result=DatabaseHandler.requestEmailPasswordReset(address);
                javafx.application.Platform.runLater(() -> {
                    emailCodeButton.setDisable(!EmailService.isConfigured());
                    switch (result) {
                        case SENT: emailStatus.setText("If this address is registered, a code was sent. Check your inbox; the code expires in 15 minutes."); break;
                        case RATE_LIMITED: emailStatus.setText("Please wait before requesting another code. Email requests are limited to 5 per day."); break;
                        case NOT_CONFIGURED: emailStatus.setText("Email delivery is not configured. Use your saved recovery code."); break;
                        case INVALID_EMAIL: emailStatus.setText("Enter a valid email address and try again."); break;
                        default: emailStatus.setText("We could not send the email. Check the SMTP setup or use your saved recovery code."); break;
                    }
                });
            },"password-reset-email");
            worker.setDaemon(true); worker.start();
        });
        PasswordField password = new PasswordField(); password.setPromptText("New password");
        PasswordField confirm = new PasswordField(); confirm.setPromptText("Confirm new password");
        Label rules = new Label("6+ characters, uppercase and lowercase, a number, and a symbol. No spaces.");
        rules.getStyleClass().add("premium-modal-note"); rules.setWrapText(true);
        Label security = new Label("Email code: expires in 15 minutes and locks after 5 wrong tries. Saved recovery code remains available when email is not set up.");
        security.getStyleClass().add("premium-modal-note"); security.setWrapText(true);
        VBox form = new VBox(11,labelled("Email address",email),emailCodeButton,emailStatus,
                labelled("Email or saved recovery code",code),labelled("New password",password),
                labelled("Confirm new password",confirm),rules,security);
        form.getStyleClass().add("premium-modal-body");
        Button cancel = new Button("Cancel"); cancel.getStyleClass().add("dash-btn-secondary"); cancel.setOnAction(e -> reset.close());
        Button useSaved = new Button("Reset with saved code"); useSaved.getStyleClass().add("dash-btn-secondary");
        Button useEmail = new Button("Reset with email code"); useEmail.getStyleClass().add("dash-btn-primary");
        HBox actions = new HBox(8,cancel,useSaved,useEmail); actions.setAlignment(Pos.CENTER_RIGHT);
        VBox card = new VBox(0,header,form,actions); card.getStyleClass().add("premium-modal-card");
        VBox.setMargin(actions,new Insets(0,24,22,24));
        StackPane root = new StackPane(card); root.getStyleClass().add("premium-modal-root");
        Scene scene = new Scene(root,560,700,Color.TRANSPARENT); attachStyle(scene); reset.setScene(scene);
        java.util.function.Consumer<Boolean> resetWithEmail = byEmail -> {
            String problem=DatabaseHandler.validateRegistration("Student","student",email.getText(),password.getText());
            if (!problem.isEmpty()) { showAlert("Check your new password",problem,AlertType.WARNING); return; }
            if (!password.getText().equals(confirm.getText())) { showAlert("Passwords do not match","Enter the same new password twice.",AlertType.WARNING); return; }
            boolean changed=byEmail
                    ? DatabaseHandler.resetPasswordWithEmailCode(email.getText(),code.getText(),password.getText())
                    : DatabaseHandler.resetPasswordWithRecoveryCode(email.getText(),code.getText(),password.getText());
            if (!changed) {
                showAlert("Could not reset password",byEmail
                        ? "The email code is invalid, expired, already used, or temporarily locked."
                        : "The saved recovery code is incorrect, already used, or temporarily locked.",AlertType.ERROR);
                return;
            }
            reset.close(); showAlert("Password updated","Sign in with your new password. Generate and save a new recovery code after signing in.",AlertType.INFORMATION);
        };
        useSaved.setOnAction(e -> resetWithEmail.accept(false));
        useEmail.setOnAction(e -> resetWithEmail.accept(true));
        reset.showAndWait();
    }

    private void openRegisterWindow(Stage stage) {
        AnchorPane root = new AnchorPane();
        root.setPrefSize(600, 650);

        AnchorPane cardBox = new AnchorPane();
        cardBox.setLayoutX(120); cardBox.setLayoutY(16);
        cardBox.setPrefSize(360, 610);
        cardBox.getStyleClass().add("card-box");

        Label title = new Label("Create your account");
        title.setLayoutX(32); title.setLayoutY(20);
        title.getStyleClass().add("header-title");

        Label subtitle = new Label("A few details to join your campus marketplace");
        subtitle.setLayoutX(32); subtitle.setLayoutY(52); subtitle.getStyleClass().add("sub-title");

        TextField nameF = new TextField(); nameF.setPromptText("Full name"); nameF.setLayoutX(32); nameF.setLayoutY(91); nameF.setPrefWidth(296);
        nameF.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 80 ? change : null));
        TextField idF = new TextField(); idF.setPromptText("Student ID"); idF.setLayoutX(32); idF.setLayoutY(136); idF.setPrefWidth(296);
        idF.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 50 ? change : null));
        TextField emailF = new TextField(); emailF.setPromptText("Email address (name@example.com)"); emailF.setLayoutX(32); emailF.setLayoutY(181); emailF.setPrefWidth(296);
        emailF.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 254 ? change : null));
        TextField confirmEmailF = new TextField(); confirmEmailF.setPromptText("Confirm email address"); confirmEmailF.setLayoutX(32); confirmEmailF.setLayoutY(226); confirmEmailF.setPrefWidth(296);
        confirmEmailF.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 254 ? change : null));
        PasswordField passF = new PasswordField(); passF.setPromptText("Create a password"); passF.setLayoutX(32); passF.setLayoutY(271); passF.setPrefWidth(296);
        PasswordField confirmF = new PasswordField(); confirmF.setPromptText("Confirm password"); confirmF.setLayoutX(32); confirmF.setLayoutY(316); confirmF.setPrefWidth(296);

        Label passwordRules = new Label("Use 6+ characters with uppercase, lowercase, a number and a symbol. No spaces.");
        passwordRules.setWrapText(true);
        passwordRules.setLayoutX(34); passwordRules.setLayoutY(356); passwordRules.setPrefWidth(292); passwordRules.setPrefHeight(42);
        passwordRules.setStyle("-fx-font-size: 11px; -fx-text-fill: #716873;");
        Label passwordStrength = new Label("Password strength: not entered");
        passwordStrength.setLayoutX(34); passwordStrength.setLayoutY(403);
        passwordStrength.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #918895;");
        passF.textProperty().addListener((obs, oldValue, value) -> {
            if (value.isEmpty()) {
                passwordStrength.setText("Password strength: not entered");
                passwordStrength.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #918895;");
            } else if (DatabaseHandler.isStrongPassword(value)) {
                passwordStrength.setText("Strong password");
                passwordStrength.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #C13584;");
            } else {
                passwordStrength.setText("Not strong enough yet");
                passwordStrength.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #A9863E;");
            }
        });
        TextField roleF = new TextField("Student"); roleF.setLayoutX(32); roleF.setLayoutY(430); roleF.setPrefWidth(296);
        roleF.setEditable(false); roleF.setFocusTraversable(false);
        roleF.setStyle("-fx-background-color: #F5F1F5; -fx-text-fill: #716873;");
        Label roleHint = new Label("Marketplace account type");
        roleHint.setLayoutX(36); roleHint.setLayoutY(463); roleHint.setStyle("-fx-font-size: 10px; -fx-text-fill: #918895;");

        Button regBtn = new Button("Register Now");
        regBtn.setLayoutX(32); regBtn.setLayoutY(493); regBtn.setPrefWidth(296); regBtn.setPrefHeight(38);
        regBtn.getStyleClass().add("btn-primary");

        regBtn.setOnAction(e -> {
            String email = emailF.getText().trim();
            String validation = DatabaseHandler.validateRegistration(nameF.getText(), idF.getText(), email, passF.getText());
            if (!validation.isEmpty()) {
                showAlert("Check your details", validation, AlertType.WARNING);
                return;
            }
            if (!email.equalsIgnoreCase(confirmEmailF.getText().trim())) {
                showAlert("Email addresses do not match", "Check that both email fields contain the same address.", AlertType.WARNING);
                return;
            }
            if (!passF.getText().equals(confirmF.getText())) {
                showAlert("Passwords do not match", "Re-enter the same password in both password fields.", AlertType.WARNING);
                return;
            }
            String recoveryCode = DatabaseHandler.registerUserWithRecoveryCode(nameF.getText(), idF.getText(), email, passF.getText(), "Student");
            if (recoveryCode != null) {
                showAlert("Save your recovery code", "Account created. Keep this 6-digit one-time code somewhere private. You will need it if you forget your password:\n\n" + recoveryCode + "\n\nIt cannot be shown again. Sign in with " + email + " and your password.", AlertType.INFORMATION);
                openLoginWindow(stage);
            } else {
                showAlert("Account already exists", "That email address or student ID is already registered. Try signing in or use different details.", AlertType.WARNING);
            }
        });

        Button backBtn = new Button("Already have an account? Log In");
        backBtn.setLayoutX(32); backBtn.setLayoutY(551); backBtn.setPrefWidth(296);
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setOnAction(e -> openLoginWindow(stage));

        cardBox.getChildren().addAll(title, subtitle, nameF, idF, emailF, confirmEmailF, passF, confirmF,
                passwordRules, passwordStrength, roleF, roleHint, regBtn, backBtn);
        root.getChildren().add(cardBox);

        Scene scene = new Scene(root, 600, 650);
        attachStyle(scene);
        stage.setTitle("Student Registration");
        stage.setScene(scene);
    }

    private void attachStyle(Scene scene) {
        try {
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        } catch (Exception ignored) {}
        applyAppearance(scene);
    }

    private javafx.stage.Window getDialogOwner() {
        if (contentArea != null && contentArea.getScene() != null) return contentArea.getScene().getWindow();
        if (emailField != null && emailField.getScene() != null) return emailField.getScene().getWindow();
        return null;
    }

    private void showAlert(String title, String message, AlertType type) {
        PremiumDialogs.show(getDialogOwner(), title, message, type);
    }
}
