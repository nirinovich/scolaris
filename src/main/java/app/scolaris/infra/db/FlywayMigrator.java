package app.scolaris.infra.db;

import org.flywaydb.core.Flyway;

import java.io.InputStream;
import java.util.Properties;

public class FlywayMigrator {
    public static void migrate() {
        String url = resolveDbUrl();
        Flyway flyway = Flyway.configure(FlywayMigrator.class.getClassLoader())
                .dataSource(url, "", "")
                .locations("classpath:db-migration")
                .load();
        flyway.migrate();
    }

    /** Uses same source as DatabaseManager so migrations and app use the same DB. */
    private static String resolveDbUrl() {
        String fromEnv = System.getenv("SCOLARIS_DB_URL");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        Properties props = new Properties();
        try (InputStream in = FlywayMigrator.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception ignored) {
        }
        return props.getProperty("db.url", "jdbc:sqlite:scolaris.db");
    }
}