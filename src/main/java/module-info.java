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
    requires flyway.core; 
    requires jbcrypt;
    requires java.desktop;
    requires com.github.librepdf.openpdf;

    exports app.scolaris;
    exports app.scolaris.auth.ui;
    exports app.scolaris.controller;
    exports app.scolaris.student.ui;
    exports app.scolaris.academic.ui;
    exports app.scolaris.grade.ui;
    exports app.scolaris.payment.ui;
    exports app.scolaris.dashboard;

    opens app.scolaris to javafx.fxml;
    opens app.scolaris.auth.ui to javafx.fxml;
    opens app.scolaris.controller to javafx.fxml;
    opens app.scolaris.student.ui to javafx.fxml;
    opens app.scolaris.academic.ui to javafx.fxml;
    opens app.scolaris.grade.ui to javafx.fxml;
    opens app.scolaris.payment.ui to javafx.fxml;
    opens app.scolaris.dashboard to javafx.fxml;

    // Open model packages for Hibernate Validator reflection
    opens app.scolaris.student.model to org.hibernate.validator;
    opens app.scolaris.academic.model to org.hibernate.validator;
    opens app.scolaris.grade.model to org.hibernate.validator;
    opens app.scolaris.payment.model to org.hibernate.validator;

    opens db.migration;
}