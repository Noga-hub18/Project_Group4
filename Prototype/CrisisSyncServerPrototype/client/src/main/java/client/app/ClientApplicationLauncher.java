package client.app;

import client.boundary.LoginScreen;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

// Starts the CrisisSync client (the main class of G04_Prototype_Client.jar):
// opens the login screen, where the user enters the server IP and port.
public class ClientApplicationLauncher extends Application {

    private LoginScreen loginScreen;

    @Override
    public void start(Stage stage) throws Exception {
        // Load the login screen design from the FXML file
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/client/boundary/LoginScreen.fxml"));
        Scene scene = new Scene(loader.load());
        loginScreen = loader.getController();

        stage.setTitle("CrisisSync Client");
        stage.setScene(scene);
        stage.show();
    }

    // The window was closed: disconnect from the server cleanly.
    @Override
    public void stop() {
        if (loginScreen != null) {
            loginScreen.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
