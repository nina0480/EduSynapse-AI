-- EduSynapse AI: upgrade a MILESTONE 1 database to MILESTONE 2.
-- Safe because these four tables were empty placeholders in milestone 1.
-- Usage: mysql -u root -p < database/milestone2_upgrade.sql   (then load sample_data.sql for demo data)
USE edusynapse_db;
SET FOREIGN_KEY_CHECKS=0;
DROP TABLE IF EXISTS ai_recommendations, assessments, resources, admissions;
SET FOREIGN_KEY_CHECKS=1;

CREATE TABLE IF NOT EXISTS assessments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  title VARCHAR(150) NOT NULL,
  assessment_type VARCHAR(30) NOT NULL,
  max_score DECIMAL(6,2) NOT NULL,
  score DECIMAL(6,2),
  assessed_on DATE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_asm_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
  CONSTRAINT fk_asm_course FOREIGN KEY (course_id) REFERENCES courses(id),
  CONSTRAINT chk_asm_score CHECK (score IS NULL OR (score >= 0 AND score <= max_score)),
  INDEX idx_asm_student (student_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resources (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  branch_id BIGINT NOT NULL,
  resource_type VARCHAR(40) NOT NULL,
  name VARCHAR(120) NOT NULL,
  quantity INT NOT NULL DEFAULT 0,
  available_quantity INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_res_branch FOREIGN KEY (branch_id) REFERENCES branches(id),
  CONSTRAINT chk_res_qty CHECK (available_quantity >= 0 AND available_quantity <= quantity),
  UNIQUE KEY uq_resource (branch_id, resource_type, name),
  INDEX idx_res_branch (branch_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS admissions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  branch_id BIGINT NOT NULL,
  course_id BIGINT NOT NULL,
  applicant_name VARCHAR(100) NOT NULL,
  email VARCHAR(150),
  phone VARCHAR(20),
  status VARCHAR(20) NOT NULL DEFAULT 'APPLIED',
  applied_on DATE NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_adm_branch FOREIGN KEY (branch_id) REFERENCES branches(id),
  CONSTRAINT fk_adm_course FOREIGN KEY (course_id) REFERENCES courses(id),
  INDEX idx_adm_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ai_recommendations (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  branch_id BIGINT NULL,
  target_branch_id BIGINT NULL,          -- the OTHER branch involved (e.g. the source of a transfer)
  student_id BIGINT NULL,
  agent_name VARCHAR(60) NOT NULL,
  recommendation_type VARCHAR(40) NOT NULL,   -- STUDENT_SUPPORT | RESOURCE_TRANSFER | RESOURCE_PRESSURE | FACULTY_REALLOCATION
  title VARCHAR(200) NOT NULL,
  details TEXT,
  evidence TEXT,                          -- JSON: the facts the agent based the recommendation on
  priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',  -- PENDING | APPROVED | EXECUTED | REJECTED
  action_type VARCHAR(40) NOT NULL DEFAULT 'NONE', -- NONE (advisory) | TRANSFER_RESOURCE
  action_payload TEXT,                    -- JSON parameters for the executable action
  dedupe_key VARCHAR(150),
  run_id VARCHAR(40),
  decided_by BIGINT NULL,
  decided_at DATETIME NULL,
  decision_note VARCHAR(255),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_rec_branch FOREIGN KEY (branch_id) REFERENCES branches(id) ON DELETE SET NULL,
  CONSTRAINT fk_rec_target FOREIGN KEY (target_branch_id) REFERENCES branches(id) ON DELETE SET NULL,
  CONSTRAINT fk_rec_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
  CONSTRAINT fk_rec_user FOREIGN KEY (decided_by) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_rec_status (status),
  INDEX idx_rec_dedupe (dedupe_key)
) ENGINE=InnoDB;
