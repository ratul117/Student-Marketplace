package com.marketplace1;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

/** Small, app-styled replacement for native system alerts. */
public final class PremiumDialogs {
    private PremiumDialogs() { }

    public static void show(Window owner, String title, String message, AlertType type) {
        present(owner, title, message, type, false, "Got it", false);
    }

    public static boolean confirm(Window owner, String title, String message, String confirmLabel, boolean danger) {
        return present(owner, title, message, AlertType.CONFIRMATION, true, confirmLabel, danger);
    }

    private static boolean present(Window owner, String title, String message, AlertType type,
                                   boolean confirmation, String confirmLabel, boolean danger) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        if (owner != null) dialog.initOwner(owner);
        dialog.initModality(owner == null ? Modality.APPLICATION_MODAL : Modality.WINDOW_MODAL);
        dialog.setTitle(title == null ? "Student Marketplace" : title);

        String kind = type == AlertType.ERROR ? "error" : type == AlertType.WARNING ? "warning"
                : type == AlertType.CONFIRMATION ? "warning" : "success";
        String symbol = "error".equals(kind) ? "×" : "warning".equals(kind) ? "!" : "✓";
        Label mark = new Label(symbol); mark.getStyleClass().addAll("premium-dialog-mark", "premium-dialog-" + kind);
        Label heading = new Label(title == null ? "Notice" : title); heading.getStyleClass().add("premium-dialog-title");
        Button close = new Button("×"); close.getStyleClass().add("premium-dialog-close"); close.setOnAction(event -> dialog.close());
        Region spacer = new Region(); HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        HBox top = new HBox(10, mark, heading, spacer, close); top.setAlignment(Pos.CENTER_LEFT);
        Label body = new Label(message == null ? "" : message); body.getStyleClass().add("premium-dialog-message");
        body.setWrapText(true); body.setMaxWidth(420); body.setMinHeight(Region.USE_PREF_SIZE);
        Button cancel = new Button("Cancel"); cancel.getStyleClass().add("dash-btn-secondary"); cancel.setOnAction(event -> dialog.close());
        Button action = new Button(confirmLabel); action.getStyleClass().add(danger ? "dash-btn-danger" : "dash-btn-primary");
        boolean[] accepted = {false};
        action.setOnAction(event -> { accepted[0] = true; dialog.close(); });
        HBox actions = new HBox(9);
        actions.setAlignment(Pos.CENTER_RIGHT);
        if (confirmation) actions.getChildren().add(cancel);
        actions.getChildren().add(action);
        VBox card = new VBox(18, top, body, actions); card.getStyleClass().add("premium-alert-card");
        StackPane root = new StackPane(card); root.getStyleClass().add("premium-alert-overlay");
        Scene scene = new Scene(root, 500, 260, Color.TRANSPARENT);
        try {
            scene.getStylesheets().add(PremiumDialogs.class.getResource("/style.css").toExternalForm());
        } catch (Exception ignored) { }
        if (owner != null && owner.getScene() != null && owner.getScene().getRoot() != null) {
            for (String style : owner.getScene().getRoot().getStyleClass()) {
                if (style.startsWith("theme-") || style.startsWith("accent-")) root.getStyleClass().add(style);
            }
        }
        dialog.setScene(scene);
        dialog.sizeToScene();
        dialog.showAndWait();
        return accepted[0];
    }
}
