package com.uniconnect.config;

import com.uniconnect.service.ContextService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Local-development fixes for columns created by earlier priorities.
 * Hibernate's "update" mode never changes an existing column, so it cannot widen a MySQL ENUM or rename its values.
 * This runner converts cases.priority_badge and cases.resolution_status from ENUM to VARCHAR when needed and renames
 * the old priority values. It is idempotent: on an up-to-date database it changes nothing.
 * Replace with Flyway before production.
 */
@Component
@Order(0)
public class SchemaMigrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaMigrator.class);

    private final JdbcTemplate jdbc;

    public SchemaMigrator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!columnExists("cases", "priority_badge")) {
            return; // Tables do not exist yet. Hibernate creates them with the right types.
        }

        convertEnumToVarchar("cases", "priority_badge", "VARCHAR(20) NOT NULL DEFAULT 'STANDARD_48H'");
        convertEnumToVarchar("cases", "resolution_status", "VARCHAR(20) NOT NULL DEFAULT 'OPEN'");

        int renamed = jdbc.update("UPDATE cases SET priority_badge = 'STANDARD_48H' WHERE priority_badge = 'STANDARD'")
                + jdbc.update("UPDATE cases SET priority_badge = 'PRIORITY_NEXT_DAY' WHERE priority_badge = 'PRIORITY'")
                + jdbc.update("UPDATE cases SET priority_badge = 'URGENT_SAME_DAY' WHERE priority_badge = 'URGENT'");
        if (renamed > 0) {
            log.info("Renamed legacy priority badge values on {} case row(s).", renamed);
        }

        rewordUrgentRoutingCapsules();
    }

    /**
     * Escalated cases used to get a Capsule 3 saying no team matched, which read like a failure. Rewrite it to the
     * current wording and protect it, but only where the student never edited the text. Values are bound, not concatenated.
     */
    private void rewordUrgentRoutingCapsules() {
        if (!columnExists("context_bullets", "content")) {
            return;
        }
        int updated = jdbc.update(
                "UPDATE context_bullets b JOIN cases c ON c.id = b.case_id "
                        + "SET b.content = ?, b.is_clinical = 1 "
                        + "WHERE c.urgent_escalation = 1 AND b.content = ?",
                ContextService.URGENT_ROUTING_TEXT, ContextService.LEGACY_URGENT_ROUTING_TEXT);
        if (updated > 0) {
            log.info("Reworded the routing capsule on {} escalated case(s).", updated);
        }
    }

    private boolean columnExists(String table, String column) {
        return columnType(table, column) != null;
    }

    private String columnType(String table, String column) {
        return jdbc.query(
                "SELECT COLUMN_TYPE FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                rs -> rs.next() ? rs.getString(1) : null,
                table, column);
    }

    /** Table and column names here are fixed strings in this class, never user input. */
    private void convertEnumToVarchar(String table, String column, String newDefinition) {
        String type = columnType(table, column);
        if (type != null && type.toLowerCase().startsWith("enum")) {
            jdbc.execute("ALTER TABLE " + table + " MODIFY COLUMN " + column + " " + newDefinition);
            log.info("Migrated {}.{} from ENUM to VARCHAR.", table, column);
        }
    }
}
