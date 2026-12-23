module com.example.kyrsavaya_generator {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.example.kyrsavaya_generator to javafx.fxml;
    exports com.example.kyrsavaya_generator;
}