package com.parksmart.ui;

import com.parksmart.ui.navigation.Navigator;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/** Application JavaFX ParkSmart AI : ouvre l'écran de connexion. */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("ParkSmart AI — Smart Parking Management System");
        var icon = MainApp.class.getResourceAsStream("/images/logo.png");
        if (icon != null) stage.getIcons().add(new Image(icon));
        stage.setMinWidth(1180);
        stage.setMinHeight(740);
        Navigator.init(stage);
        Navigator.showLogin();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
