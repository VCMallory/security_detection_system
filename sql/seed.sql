-- seed data
INSERT INTO sys_role(role_code, role_name, description, status, created_at, updated_at)
VALUES
 ('ADMIN','管理员','系统管理员',1,NOW(),NOW()),
 ('INSPECTOR','安检员','普通安检员',1,NOW(),NOW())
ON DUPLICATE KEY UPDATE role_name=VALUES(role_name);

-- 初始用户：为了开箱即用，password 先写明文 123456
-- 后端首次登录会自动升级为 BCrypt
INSERT INTO sys_user(username, password, real_name, phone, email, status, last_login_time, created_at, updated_at, deleted_flag)
VALUES
 ('admin','123456','管理员',NULL,NULL,1,NULL,NOW(),NOW(),0),
 ('inspector','123456','安检员',NULL,NULL,1,NULL,NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE real_name=VALUES(real_name), status=VALUES(status), deleted_flag=VALUES(deleted_flag);

-- 绑定角色
INSERT IGNORE INTO sys_user_role(user_id, role_id, created_at)
SELECT u.id, r.id, NOW()
FROM sys_user u, sys_role r
WHERE u.username='admin' AND r.role_code='ADMIN';

INSERT IGNORE INTO sys_user_role(user_id, role_id, created_at)
SELECT u.id, r.id, NOW()
FROM sys_user u, sys_role r
WHERE u.username='inspector' AND r.role_code='INSPECTOR';

-- 类别
INSERT INTO dangerous_item_category(category_code, category_name, risk_level, description, status, sort_no, created_at, updated_at)
VALUES
 ('UNKNOWN','未知',1,'未匹配的类别',1,999,NOW(),NOW()),
 ('knife','刀具',5,'管制刀具',1,1,NOW(),NOW()),
 ('gun_part','枪械部件',5,'枪械/配件',1,2,NOW(),NOW()),
 ('explosive','易燃易爆物',5,'爆炸物/危险品',1,3,NOW(),NOW()),
 ('lighter','打火机',3,'打火机/火种',1,4,NOW(),NOW()),
 ('flammable_liquid','易燃液体',4,'易燃液体',1,5,NOW(),NOW())
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name), risk_level=VALUES(risk_level), status=VALUES(status);

-- 模型版本（示例）
INSERT INTO model_version(model_name, version_no, framework_type, model_path, input_size, threshold_default, is_active, remark, created_at, updated_at)
VALUES
 ('SecurityDemoRule','v1','demo_rule','../models/demo-rule/security_demo_rule_model.json','128x128',0.25,1,'内置可直接联调的示例模型，适配本项目补充进去的合成训练集',NOW(),NOW()),
 ('YOLOv8','v1','python_service','../model-training/runs/yolov8_security_demo/weights/best.pt','640x640',0.25,0,'训练完成后可改为真实 YOLOv8 权重路径',NOW(),NOW()),
 ('YOLOv8-ONNX','v1','python_service','../model-training/runs/yolov8_security_demo/weights/best.onnx','640x640',0.25,0,'导出 ONNX 后可切换到该路径',NOW(),NOW())
ON DUPLICATE KEY UPDATE framework_type=VALUES(framework_type), model_path=VALUES(model_path), is_active=VALUES(is_active), remark=VALUES(remark);
