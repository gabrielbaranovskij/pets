module com.petcare.desktop {
    requires javafx.controls;
    requires javafx.fxml;
    requires static lombok;
    requires mysql.connector.j;
    requires java.sql;
    requires java.naming;
    requires org.hibernate.orm.core;
    requires jakarta.persistence;
    requires bcrypt;

    opens com.petcare.desktop to javafx.fxml;
    exports com.petcare.desktop;
    opens com.petcare.desktop.controllers to javafx.fxml;
    exports com.petcare.desktop.controllers;
    opens com.petcare.desktop.model to javafx.fxml, org.hibernate.orm.core;
    exports com.petcare.desktop.model;
}
