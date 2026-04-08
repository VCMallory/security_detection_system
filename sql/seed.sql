INSERT INTO sys_role(role_code, role_name, description, status, created_at, updated_at)
VALUES
  ('ADMIN', '管理员', '系统管理员', 1, NOW(), NOW()),
  ('INSPECTOR', '安检员', '普通安检员', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
  role_name = VALUES(role_name),
  description = VALUES(description),
  status = VALUES(status);

INSERT INTO sys_user(username, password, real_name, phone, email, status, last_login_time, created_at, updated_at, deleted_flag)
VALUES
  ('admin', '123456', '管理员', NULL, NULL, 1, NULL, NOW(), NOW(), 0),
  ('inspector', '123456', '安检员', NULL, NULL, 1, NULL, NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE
  real_name = VALUES(real_name),
  status = VALUES(status),
  deleted_flag = VALUES(deleted_flag);

INSERT IGNORE INTO sys_user_role(user_id, role_id, created_at)
SELECT u.id, r.id, NOW()
FROM sys_user u, sys_role r
WHERE u.username = 'admin' AND r.role_code = 'ADMIN';

INSERT IGNORE INTO sys_user_role(user_id, role_id, created_at)
SELECT u.id, r.id, NOW()
FROM sys_user u, sys_role r
WHERE u.username = 'inspector' AND r.role_code = 'INSPECTOR';

INSERT INTO dangerous_item_category(category_code, category_name, risk_level, description, status, sort_no, created_at, updated_at)
VALUES
  ('UNKNOWN', '未知类别', 1, '未匹配到的类别', 1, 999, NOW(), NOW()),
  ('knife', '刀具', 5, '各类管制刀具和锋利器具', 1, 1, NOW(), NOW()),
  ('gun', '枪支', 5, '枪支与类似武器', 1, 2, NOW(), NOW()),
  ('gun_part', '枪支部件', 5, '枪支配件或核心部件', 1, 3, NOW(), NOW()),
  ('explosive', '爆炸物', 5, '爆炸物或高危爆炸危险品', 1, 4, NOW(), NOW()),
  ('lighter', '打火机', 4, '打火机及火种', 1, 5, NOW(), NOW()),
  ('flammable_liquid', '易燃液体', 4, '易燃或高风险液体', 1, 6, NOW(), NOW()),
  ('blunt_weapon', '钝器', 4, '棍棒类钝器', 1, 7, NOW(), NOW()),
  ('wrench', '扳手', 4, '扳手等重型工具', 1, 8, NOW(), NOW()),
  ('pliers', '钳子', 4, '钳子类工具', 1, 9, NOW(), NOW()),
  ('scissors', '剪刀', 4, '剪刀等锋利器具', 1, 10, NOW(), NOW()),
  ('hammer', '锤子', 4, '锤子等敲击工具', 1, 11, NOW(), NOW()),
  ('handcuffs', '手铐', 4, '手铐等约束器具', 1, 12, NOW(), NOW()),
  ('baton', '警棍', 4, '警棍或伸缩棍', 1, 13, NOW(), NOW()),
  ('sprayer', '喷雾器', 3, '喷雾瓶、喷射器具', 1, 14, NOW(), NOW()),
  ('powerbank', '充电宝', 3, '充电宝和便携电池', 1, 15, NOW(), NOW()),
  ('bullet', '子弹', 5, '子弹及弹药', 1, 16, NOW(), NOW()),
  ('water', '液体容器', 2, '饮用水或液体瓶装物', 1, 17, NOW(), NOW()),
  ('mobile_phone', '手机', 2, '手机电子设备', 1, 18, NOW(), NOW()),
  ('laptop', '笔记本电脑', 2, '笔记本电脑设备', 1, 19, NOW(), NOW()),
  ('tablet', '平板电脑', 2, '平板电脑设备', 1, 20, NOW(), NOW()),
  ('cosmetic', '化妆品', 2, '化妆品或洗护容器', 1, 21, NOW(), NOW())
ON DUPLICATE KEY UPDATE
  category_name = VALUES(category_name),
  risk_level = VALUES(risk_level),
  description = VALUES(description),
  status = VALUES(status),
  sort_no = VALUES(sort_no);

INSERT INTO model_version(model_name, version_no, framework_type, model_path, input_size, threshold_default, is_active, remark, created_at, updated_at)
SELECT 'SecurityDemoRule', 'v1', 'demo_rule', '../models/demo-rule/security_demo_rule_model.json', '128x128', 0.25, 0,
       '内置演示规则模型，可用于联调，不建议作为正式识别模型。', NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM model_version WHERE model_name = 'SecurityDemoRule' AND version_no = 'v1'
);

INSERT INTO model_version(model_name, version_no, framework_type, model_path, input_size, threshold_default, is_active, remark, created_at, updated_at)
SELECT 'YOLOv8-PIDray', 'public-hf', 'python_service',
       'https://huggingface.co/jgen/xray-comparative-evaluation/resolve/main/yolov8/yolov8_PIDray/best.pt',
       '640x640', 0.25, 1,
       '公开 PIDray 预训练权重，适合 12 类安检违禁品检测。首次启用时会自动下载并缓存。', NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM model_version WHERE model_name = 'YOLOv8-PIDray' AND version_no = 'public-hf'
);

INSERT INTO model_version(model_name, version_no, framework_type, model_path, input_size, threshold_default, is_active, remark, created_at, updated_at)
SELECT 'YOLOv8-SIXray', 'public-hf', 'python_service',
       'https://huggingface.co/jgen/xray-comparative-evaluation/resolve/main/yolov8/yolov8_SIXray/best.pt',
       '640x640', 0.25, 0,
       '公开 SIXray 预训练权重，适合枪支、刀具、扳手、钳子、剪刀、锤子检测。', NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM model_version WHERE model_name = 'YOLOv8-SIXray' AND version_no = 'public-hf'
);

INSERT INTO model_version(model_name, version_no, framework_type, model_path, input_size, threshold_default, is_active, remark, created_at, updated_at)
SELECT 'YOLOv8-OPIXray', 'public-hf', 'python_service',
       'https://huggingface.co/jgen/xray-comparative-evaluation/resolve/main/yolov8/yolov8_OPIXray/best.pt',
       '640x640', 0.25, 0,
       '公开 OPIXray 预训练权重，适合刀具专项与重叠遮挡场景。', NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM model_version WHERE model_name = 'YOLOv8-OPIXray' AND version_no = 'public-hf'
);

INSERT INTO model_version(model_name, version_no, framework_type, model_path, input_size, threshold_default, is_active, remark, created_at, updated_at)
SELECT 'YOLOv8-HiXray', 'public-hf', 'python_service',
       'https://huggingface.co/jgen/xray-comparative-evaluation/resolve/main/yolov8/yolov8_HiXray/best.pt',
       '640x640', 0.25, 0,
       '公开 HiXray 预训练权重，适合液体、打火机、充电宝和电子设备等细粒度安检目标。', NOW(), NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM model_version WHERE model_name = 'YOLOv8-HiXray' AND version_no = 'public-hf'
);
