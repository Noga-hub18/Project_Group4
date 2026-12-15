package server.app;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import server.boundary.ServerMonitorScreen;
import server.control.CrisisSyncServer;
import server.dao.DBConnector;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

// Starts the CrisisSync server (the main class of G04_Prototype_Server.jar):
//  1. asks for the port and the MySQL password (nothing is hard-coded),
//  2. checks that the database connection works,
//  3. opens the Server Monitor window and starts listening for clients.
// It only wires the parts together; the logic lives in control, boundary and dao.
public class ServerApplication extends Application {

    private CrisisSyncServer server;

    @Override
    public void start(Stage stage) throws IOException {
        // 1 + 2. Ask until the database answers (or the user cancels)
        Integer port = askSettingsUntilDatabaseWorks();
        if (port == null) {
            Platform.exit();
            return;
        }

        // 3. Open the monitor screen
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/server/boundary/server-monitor.fxml"));
        Scene scene = new Scene(loader.load());
        ServerMonitorScreen monitor = loader.getController();

        stage.setTitle("CrisisSync Server - port " + port);
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        stage.setOnCloseRequest(event -> stopServer());
        stage.show();

        // 4. Start listening; the monitor receives every connect, disconnect and request
        server = new CrisisSyncServer(port, monitor);
        try {
            server.listen();
            monitor.showServerInfo("Listening on port " + port
                    + "  |  Clients connect to: " + String.join(", ", localAddresses()));
        } catch (IOException e) {
            monitor.showServerInfo("Could not listen on port " + port + ": " + e.getMessage());
            monitor.appendLog("ERROR: the port may already be in use. Close this window and try another port.");
        }
    }

    @Override
    public void stop() {
        stopServer();
    }

    // Shows the settings dialog until the DB connection works. Returns the port, or null if cancelled.
    private Integer askSettingsUntilDatabaseWorks() {
        String error = "";
        String portText = String.valueOf(CrisisSyncServer.DEFAULT_PORT);

        while (true) {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("CrisisSync Server");
            dialog.setHeaderText("Start the CrisisSync server");
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            URL theme = getClass().getResource("/server/boundary/theme.css");
            if (theme != null) {
                dialog.getDialogPane().getStylesheets().add(theme.toExternalForm());
            }

            TextField portField = new TextField(portText);
            PasswordField passwordField = new PasswordField();
            Label errorLabel = new Label(error);
            errorLabel.getStyleClass().add("error-text");
            errorLabel.setWrapText(true);          // show the whole message
            errorLabel.setMaxWidth(420);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(15));
            portField.setPrefWidth(240);
            passwordField.setPromptText("MySQL root password");
            grid.addRow(0, new Label("Port"), portField);
            grid.addRow(1, new Label("MySQL password"), passwordField);
            grid.add(errorLabel, 0, 2, 2, 1);
            dialog.getDialogPane().setContent(grid);
            Platform.runLater(passwordField::requestFocus);

            Optional<ButtonType> choice = dialog.showAndWait();
            if (choice.isEmpty() || choice.get() != ButtonType.OK) {
                return null;   // cancelled
            }

            portText = portField.getText().trim();
            int port;
            try {
                port = Integer.parseInt(portText);
                if (port < 1 || port > 65535) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                error = "Port must be a number between 1 and 65535";
                continue;
            }

            DBConnector.setPassword(passwordField.getText());
            try (Connection ignored = new DBConnector().getConnection()) {
                return port;   // the database answered
            } catch (SQLException e) {
                error = "Cannot connect to MySQL: " + e.getMessage();
            }
        }
    }

    private void stopServer() {
        if (server != null) {
            try {
                server.close();
            } catch (IOException ignored) {
                // the server is shutting down anyway
            }
            server = null;
        }
    }

    // This computer's IPv4 addresses, so the clients know what to type in their login screen.
    private static List<String> localAddresses() {
        List<String> result = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                for (InetAddress address : Collections.list(ni.getInetAddresses())) {
                    if (address instanceof Inet4Address) {
                        result.add(address.getHostAddress());
                    }
                }
            }
        } catch (SocketException ignored) {
            // fall back to localhost below
        }
        if (result.isEmpty()) {
            result.add("127.0.0.1");
        }
        return result;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
