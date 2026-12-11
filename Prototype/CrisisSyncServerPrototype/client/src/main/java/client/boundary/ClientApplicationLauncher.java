package client.boundary;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ClientApplicationLauncher extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // Load the screen design from the FXML file
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/client/boundary/EquipmentTable.fxml"));
        Scene scene = new Scene(loader.load());

        stage.setTitle("CrisisSync Client");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}