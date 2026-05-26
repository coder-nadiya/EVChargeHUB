package com.evcharge;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class MainApp extends Application {

    private ConfigurableApplicationContext springContext;

    @Override
    public void init() {
        // Start Spring Boot in the background
        springContext = new SpringApplicationBuilder(EVChargeHubApplication.class).run();
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Create an FXMLLoader that uses Spring to create controllers
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/login.fxml"));
        loader.setControllerFactory(springContext::getBean); 

        Parent root = loader.load();
        primaryStage.setTitle("EV Charge Hub - Login");
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    @Override
    public void stop() {
        springContext.close();
        Platform.exit();
    }

    public void switchScene(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            loader.setControllerFactory(springContext::getBean);
            Parent root = loader.load();
            
            Stage stage = (Stage) Stage.getWindows().stream()
                    .filter(window -> window.isFocused())
                    .findFirst()
                    .orElse(Stage.getWindows().get(0));
            
            stage.getScene().setRoot(root);
            stage.setTitle(title);
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}