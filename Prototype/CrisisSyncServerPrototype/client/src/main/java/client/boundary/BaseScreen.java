package client.boundary;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;

// Base class of every client screen (as in the class diagram).
// It holds the message line at the bottom of the screen and knows how to close the window.
// Every screen's FXML has a Label with fx:id="messageLabel"; JavaFX fills this field.
public abstract class BaseScreen {

    @FXML protected Label messageLabel;

    // Shows a green message (success) or a red message (error) at the bottom of the screen.
    public void showMessage(String message, boolean isError) {
        setMessage(message, isError ? "error" : "success");
    }

    // Closes this screen's window.
    public void closeScreen() {
        Stage stage = (Stage) messageLabel.getScene().getWindow();
        stage.close();
    }

    // Shows a message with one of the styles in theme.css: "success", "error" or "info".
    protected void setMessage(String message, String kind) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().removeAll("message", "success", "error", "info");
        messageLabel.getStyleClass().addAll("message", kind);
    }
}