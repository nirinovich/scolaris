package app.scolaris.infra.db;

import org.flywaydb.core.Flyway;

public class FlywayMigrator {
    public static void migrate() {
        Flyway flyway = Flyway.configure(FlywayMigrator.class.getClassLoader())
                .dataSource("jdbc:sqlite:scolaris.db", "", "")
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
    }
}