module app.scolaris {
    requires javafx.controls;
    requires javafx.fxml;

    requires atlantafx.base;
    requires org.xerial.sqlitejdbc;
    requires com.zaxxer.hikari;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.materialdesign2;
    requires org.hibernate.validator;
    requires jakarta.validation;
    requires org.glassfish.expressly;

    exports app.scolaris;
    opens app.scolaris to javafx.fxml;
}