CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(100) NOT NULL,
  real_name VARCHAR(50) NULL,
  phone VARCHAR(20) NULL,
  email VARCHAR(100) NULL,
  avatar_url VARCHAR(255) NULL,
  status TINYINT NOT NULL DEFAULT 1,
  last_login_time DATETIME NULL,
  deleted_flag TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_code VARCHAR(50) NOT NULL,
  role_name VARCHAR(50) NOT NULL,
  description VARCHAR(255) NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL,
  CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS file_resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  file_name VARCHAR(255) NOT NULL,
  file_type VARCHAR(50) NOT NULL,
  file_suffix VARCHAR(20) NULL,
  file_path VARCHAR(500) NOT NULL,
  file_url VARCHAR(500) NULL,
  file_size BIGINT NULL,
  md5 VARCHAR(64) NULL,
  uploaded_by BIGINT NOT NULL,
  uploaded_at DATETIME NOT NULL,
  CONSTRAINT fk_file_user FOREIGN KEY (uploaded_by) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS dangerous_item_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_code VARCHAR(50) NOT NULL,
  category_name VARCHAR(100) NOT NULL,
  risk_level TINYINT NOT NULL,
  description VARCHAR(255) NULL,
  status TINYINT NOT NULL DEFAULT 1,
  sort_no INT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS model_version (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  model_name VARCHAR(100) NOT NULL,
  version_no VARCHAR(50) NOT NULL,
  framework_type VARCHAR(50) NOT NULL,
  model_path VARCHAR(500) NOT NULL,
  input_size VARCHAR(50) NULL,
  threshold_default DECIMAL(5,4) NULL,
  is_active TINYINT NOT NULL DEFAULT 0,
  remark VARCHAR(255) NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS detection_task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_no VARCHAR(64) NOT NULL UNIQUE,
  source_file_id BIGINT NOT NULL,
  created_by BIGINT NOT NULL,
  model_version_id BIGINT NOT NULL,
  task_type VARCHAR(30) NOT NULL,
  batch_no VARCHAR(64) NULL,
  parent_task_id BIGINT NULL,
  frame_no INT NULL,
  frame_time_ms INT NULL,
  confidence_threshold DECIMAL(5,4) NULL,
  status VARCHAR(30) NOT NULL,
  total_objects INT NULL,
  hit_flag TINYINT NOT NULL DEFAULT 0,
  start_time DATETIME NULL,
  finish_time DATETIME NULL,
  cost_ms INT NULL,
  error_message VARCHAR(500) NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  CONSTRAINT fk_task_file FOREIGN KEY (source_file_id) REFERENCES file_resource(id),
  CONSTRAINT fk_task_user FOREIGN KEY (created_by) REFERENCES sys_user(id),
  CONSTRAINT fk_task_model FOREIGN KEY (model_version_id) REFERENCES model_version(id),
  CONSTRAINT fk_task_parent FOREIGN KEY (parent_task_id) REFERENCES detection_task(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS video_frame (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  batch_no VARCHAR(64) NOT NULL,
  video_file_id BIGINT NOT NULL,
  frame_file_id BIGINT NOT NULL,
  parent_task_id BIGINT NOT NULL,
  child_task_id BIGINT NULL,
  frame_no INT NOT NULL,
  frame_time_ms INT NOT NULL,
  status VARCHAR(30) NOT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  CONSTRAINT fk_video_frame_video_file FOREIGN KEY (video_file_id) REFERENCES file_resource(id),
  CONSTRAINT fk_video_frame_frame_file FOREIGN KEY (frame_file_id) REFERENCES file_resource(id),
  CONSTRAINT fk_video_frame_parent_task FOREIGN KEY (parent_task_id) REFERENCES detection_task(id),
  CONSTRAINT fk_video_frame_child_task FOREIGN KEY (child_task_id) REFERENCES detection_task(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS detection_result (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_id BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  result_index INT NOT NULL,
  label_name VARCHAR(100) NOT NULL,
  confidence_score DECIMAL(6,4) NOT NULL,
  bbox_xmin INT NOT NULL,
  bbox_ymin INT NOT NULL,
  bbox_xmax INT NOT NULL,
  bbox_ymax INT NOT NULL,
  result_image_id BIGINT NULL,
  created_at DATETIME NOT NULL,
  CONSTRAINT fk_result_task FOREIGN KEY (task_id) REFERENCES detection_task(id),
  CONSTRAINT fk_result_category FOREIGN KEY (category_id) REFERENCES dangerous_item_category(id),
  CONSTRAINT fk_result_image FOREIGN KEY (result_image_id) REFERENCES file_resource(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS review_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_id BIGINT NOT NULL,
  reviewer_id BIGINT NOT NULL,
  review_result VARCHAR(30) NOT NULL,
  review_comment VARCHAR(500) NULL,
  corrected_category_id BIGINT NULL,
  processed_flag TINYINT NOT NULL DEFAULT 0,
  processed_at DATETIME NULL,
  created_at DATETIME NOT NULL,
  CONSTRAINT fk_review_task FOREIGN KEY (task_id) REFERENCES detection_task(id),
  CONSTRAINT fk_review_user FOREIGN KEY (reviewer_id) REFERENCES sys_user(id),
  CONSTRAINT fk_review_category FOREIGN KEY (corrected_category_id) REFERENCES dangerous_item_category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS audit_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  operator_id BIGINT NULL,
  operator_name VARCHAR(100) NULL,
  operation_type VARCHAR(50) NOT NULL,
  biz_type VARCHAR(50) NULL,
  biz_id BIGINT NULL,
  request_uri VARCHAR(255) NULL,
  ip_address VARCHAR(50) NULL,
  operation_result VARCHAR(20) NOT NULL,
  detail VARCHAR(1000) NULL,
  created_at DATETIME NOT NULL,
  CONSTRAINT fk_audit_user FOREIGN KEY (operator_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE UNIQUE INDEX uk_username ON sys_user(username);
CREATE UNIQUE INDEX uk_role_code ON sys_role(role_code);
CREATE UNIQUE INDEX uk_user_role ON sys_user_role(user_id, role_id);
CREATE UNIQUE INDEX uk_task_no ON detection_task(task_no);
CREATE UNIQUE INDEX uk_category_code ON dangerous_item_category(category_code);
CREATE INDEX idx_uploaded_by ON file_resource(uploaded_by);
CREATE INDEX idx_task_status_created ON detection_task(status, created_at);
CREATE INDEX idx_task_model_version ON detection_task(model_version_id);
CREATE INDEX idx_task_parent_frame ON detection_task(parent_task_id, frame_no);
CREATE INDEX idx_task_batch_no ON detection_task(batch_no);
CREATE INDEX idx_video_frame_parent_no ON video_frame(parent_task_id, frame_no);
CREATE INDEX idx_task_id ON detection_result(task_id);
CREATE INDEX idx_category_conf ON detection_result(category_id, confidence_score);
CREATE INDEX idx_task_reviewer ON review_record(task_id, reviewer_id);
CREATE INDEX idx_operator_time ON audit_log(operator_id, created_at);
