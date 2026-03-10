module game24.com {
    requires javafx.controls;
    requires javafx.fxml;

    opens game24.com to javafx.fxml;
    exports game24.com;
}
