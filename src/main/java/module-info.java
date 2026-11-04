module coursework.courseworkprif {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires org.kordamp.bootstrapfx.core;
    requires static lombok;
    requires mysql.connector.j;
    requires java.sql;
    requires java.naming;
    requires org.hibernate.orm.core;
    requires jakarta.persistence;
    requires bcrypt;

    opens coursework.courseworkprif to javafx.fxml;
    exports coursework.courseworkprif;
    opens coursework.courseworkprif.fxcontrollers to javafx.fxml;
    exports coursework.courseworkprif.fxcontrollers;
    opens coursework.courseworkprif.model to javafx.fxml, org.hibernate.orm.core;
    exports coursework.courseworkprif.model;
    exports coursework.courseworkprif.ui;
    exports coursework.courseworkprif.utils;
}