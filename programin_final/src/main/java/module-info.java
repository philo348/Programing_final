module com.mycompany.programin_final {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.mycompany.programin_final to javafx.fxml;
    exports com.mycompany.programin_final;
}
