package client.boundary;

import client.control.ClientLoginController;
import client.control.ClientResourceController;
import client.control.CrisisSyncClient;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

// The first client screen: the user types the server's IP address and port
// (never hard-coded), connects, and the equipment screen opens.
// It only reads the input and shows results; ClientLoginController does the connecting.
public class LoginScreen {

    @FXML private TextField serverIpField;
    @FXML private TextField serverPortField;
    @FXML private Button loginButton;
    @FXML private Label messageLabel;

    private final ClientLoginController loginController = new ClientLoginController();

    // "Connect" button.
    @FXML
    public void onLoginClicked() {
        String host = serverIpField.getText();
        String port = serverPortField.getText();

        loginButton.setDisable(true);
        showMessage("Connecting to " + host + ":" + port + " ...", false);

        // Connecting can take a few seconds if the IP is wrong, so it runs in the
        // background and the window does not freeze.
        Thread worker = new Thread(() -> {
            try {
                CrisisSyncClient client = loginController.connect(host, port);
                Platform.runLater(() -> openRoleScreen(client));
            } catch (IllegalArgumentException | IOException e) {
                Platform.runLater(() -> {
                    showMessage(e.getMessage(), true);
                    loginButton.setDisable(false);
                });
            }
        }, "client-connect");
        worker.setDaemon(true);
        worker.start();
    }

    // Opens the equipment screen (in the prototype every station works as a
    // logistics officer) in the same window.
    public void openRoleScreen(CrisisSyncClient client) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/client/boundary/EquipmentTable.fxml"));
            Scene scene = new Scene(loader.load());
            LogisticsOfficerScreen screen = loader.getController();
            screen.setConnectionInfo(client.getHost(), client.getPort());
            screen.setController(new ClientResourceController(client));

            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setTitle("CrisisSync Client - connected to "
                    + client.getHost() + ":" + client.getPort());
            stage.setScene(scene);
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (IOException e) {
            showMessage("Could not open the equipment screen: " + e.getMessage(), true);
            loginButton.setDisable(false);
        }
    }

    // Closes the connection when the client window is closed.
    public void shutdown() {
        loginController.logout();
    }

    // Blue message for progress, red for errors (styles in theme.css).
    private void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().removeAll("message", "info", "error");
        messageLabel.getStyleClass().addAll("message", isError ? "error" : "info");
    }
}
