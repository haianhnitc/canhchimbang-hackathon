package vn.eduone.auth.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.eduone.logging.LokiLoggerUtil;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class SchemaCompatibilityInitializer {

    private final JdbcTemplate jdbcTemplate;
    private final LokiLoggerUtil lokiLoggerUtil;

    @Bean
    ApplicationRunner ensureAuthColumnsExist() {
        return args -> {
            try {
                jdbcTemplate.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(255)");
                jdbcTemplate.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255)");
                jdbcTemplate.execute(
                        "ALTER TABLE prompt_templates ADD COLUMN IF NOT EXISTS scope VARCHAR(32) DEFAULT 'ALL'");
                jdbcTemplate.execute("ALTER TABLE prompt_templates ADD COLUMN IF NOT EXISTS owner_id UUID");
                jdbcTemplate.execute("ALTER TABLE exam_blueprints ADD COLUMN IF NOT EXISTS logo_url VARCHAR(255)");
                jdbcTemplate
                        .execute("ALTER TABLE exam_blueprints ADD COLUMN IF NOT EXISTS is_active INTEGER DEFAULT 0");
                jdbcTemplate.execute(
                        "ALTER TABLE exam_blueprints ADD COLUMN IF NOT EXISTS allow_full_mode BOOLEAN DEFAULT TRUE");
                jdbcTemplate.execute(
                        "ALTER TABLE exam_blueprints ADD COLUMN IF NOT EXISTS allow_practice_mode BOOLEAN DEFAULT TRUE");
                jdbcTemplate
                        .execute("ALTER TABLE generated_exams ADD COLUMN IF NOT EXISTS question_replacement_meta TEXT");
                jdbcTemplate.execute(
                        "ALTER TABLE generated_exams ADD COLUMN IF NOT EXISTS access_mode VARCHAR(32) DEFAULT 'PRIVATE'");
                jdbcTemplate.execute("UPDATE exam_blueprints SET is_active = 0 WHERE is_active IS NULL");
                jdbcTemplate.execute("UPDATE exam_blueprints SET allow_full_mode = TRUE WHERE allow_full_mode IS NULL");
                jdbcTemplate.execute(
                        "UPDATE exam_blueprints SET allow_practice_mode = TRUE WHERE allow_practice_mode IS NULL");
                jdbcTemplate.execute("UPDATE generated_exams SET access_mode = 'PRIVATE' WHERE access_mode IS NULL");
                jdbcTemplate.execute("""
                        CREATE TABLE IF NOT EXISTS literature_author_bank (
                            id BIGSERIAL PRIMARY KEY,
                            pen_name TEXT NOT NULL,
                            real_name TEXT,
                            country TEXT,
                            period TEXT,
                            url TEXT
                        )
                        """);
                jdbcTemplate.execute("""
                        CREATE TABLE IF NOT EXISTS literature_stimuli_bank (
                            id BIGSERIAL PRIMARY KEY,
                            author_id BIGINT NOT NULL REFERENCES literature_author_bank(id),
                            name TEXT NOT NULL,
                            content TEXT NOT NULL,
                            url TEXT,
                            type VARCHAR(32) NOT NULL,
                            notes JSONB
                        )
                        """);
                jdbcTemplate.execute("""
                        DO $$
                        BEGIN
                            IF EXISTS (
                                SELECT 1
                                FROM information_schema.tables
                                WHERE table_schema = 'public'
                                  AND table_name = 'literature_stimuli_bank'
                            ) THEN
                                ALTER TABLE literature_stimuli_bank
                                    DROP CONSTRAINT IF EXISTS literature_stimuli_bank_type_check;

                                ALTER TABLE literature_stimuli_bank
                                    ADD CONSTRAINT literature_stimuli_bank_type_check
                                    CHECK (type IN ('POEM', 'PROSE', 'NEWS', 'ADMINISTRATIVE_DOCUMENT', 'LETTER'));
                            END IF;
                        END $$;
                        """);
                log.info("Schema compatibility checks completed.");
            } catch (Exception ex) {
                log.error("Failed to apply schema compatibility updates", ex);
                lokiLoggerUtil.error(SchemaCompatibilityInitializer.class,
                        "Failed to apply schema compatibility updates",
                        lokiLoggerUtil.context("component", "schemaCompatibilityInitializer"),
                        ex);
                throw ex;
            }
        };
    }
}
