package com.ipl.prediction.sync;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class SequenceAlignmentService {

    private final JdbcTemplate jdbcTemplate;
    public SequenceAlignmentService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void alignTables(String... tableNames) {
        Set<String> uniqueTables = new LinkedHashSet<>();
        for (String tableName : tableNames) {
            if (tableName != null && !tableName.isBlank()) {
                uniqueTables.add(tableName);
            }
        }
        for (String tableName : uniqueTables) {
            alignTable(tableName);
        }
    }

    private void alignTable(String tableName) {
        Long nextId = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) + 1 FROM " + tableName, Long.class);
        if (nextId == null || nextId < 1) {
            nextId = 1L;
        }

        String databaseProductName = databaseProductName();
        if (databaseProductName.contains("postgresql")) {
            jdbcTemplate.queryForObject(
                    "SELECT setval(pg_get_serial_sequence(?, 'id'), ?, false)",
                    Long.class,
                    tableName,
                    nextId
            );
            return;
        }

        if (databaseProductName.contains("h2")) {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " ALTER COLUMN id RESTART WITH " + nextId);
            return;
        }

        throw new IllegalStateException("Unsupported database for sequence alignment: " + databaseProductName);
    }

    private String databaseProductName() {
        try {
            ConnectionCallback<String> callback =
                    connection -> connection.getMetaData().getDatabaseProductName().toLowerCase();
            return jdbcTemplate.execute(callback);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to inspect database metadata for sequence alignment", exception);
        }
    }
}
