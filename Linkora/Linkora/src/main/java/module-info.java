module com.contacts.linkora {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires java.prefs;
    requires org.slf4j;

    requires org.controlsfx.controls;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.materialdesign2;

    opens com.linkora to javafx.fxml;
    opens com.linkora.controller to javafx.fxml;
    opens com.linkora.model to javafx.fxml;
    opens com.linkora.service to javafx.fxml;

    exports com.linkora;
    exports com.linkora.controller;
    exports com.linkora.model;
    exports com.linkora.service;
}