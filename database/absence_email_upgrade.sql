-- EduSynapse AI: automatic absence e-mails to parents/guardians.
-- Run ONCE per database (safe to run again): adds students.guardian_email and the absence_notifications log table.
-- Usage: mysql -u root -p < database/absence_email_upgrade.sql
USE edusynapse_db;

-- 1) guardian e-mail column on students (only added if missing)
SET @has_col = (SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = 'edusynapse_db' AND TABLE_NAME = 'students' AND COLUMN_NAME = 'guardian_email');
SET @ddl = IF(@has_col = 0, 'ALTER TABLE students ADD COLUMN guardian_email VARCHAR(150) NULL AFTER guardian_phone', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) log of every absence e-mail attempt (one row per student per absent date, so parents are never e-mailed twice)
CREATE TABLE IF NOT EXISTS absence_notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  attendance_date DATE NOT NULL,
  recipient VARCHAR(150),
  status VARCHAR(20) NOT NULL,            -- SENT | FAILED | SKIPPED
  error_message VARCHAR(255),
  sent_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_absn_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
  UNIQUE KEY uq_absence_notification (student_id, attendance_date),
  INDEX idx_absn_status (status)
) ENGINE=InnoDB;

-- 3) TO TEST WITH YOUR OWN INBOX: put your e-mail on a few students (edit the ids/address, then remove the leading --)
-- UPDATE students SET guardian_email = 'your.name@gmail.com', guardian_name = 'Test Parent' WHERE id IN (1, 2, 3);
