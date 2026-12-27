
/* 通用配置 */
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 0. 清空当前数据库中的所有表（重新初始化用，慎用！）
--    作用：删除【当前连接的数据库】里的全部表（含数据），
--    否则旧表存在时可能导致建表失败。
--    注意：执行本脚本前，请确认已选中正确的数据库（phpMyAdmin
--    左侧先点中 xueyu_db，或在命令行 mysql -D xueyu_db 下执行）。
-- ============================================================
SET GROUP_CONCAT_MAX_LEN = 32768;
SET @drop_tables = NULL;
SELECT GROUP_CONCAT('`', table_name, '`') INTO @drop_tables
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_type = 'BASE TABLE';

SET @drop_sql = CONCAT('DROP TABLE IF EXISTS ', IFNULL(@drop_tables, 'nothing_to_drop'));
PREPARE drop_stmt FROM @drop_sql;
EXECUTE drop_stmt;
DEALLOCATE PREPARE drop_stmt;

-- ----------------------------
-- 1. 用户表 (user)
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
                        `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
                        `person_id` varchar(13) NOT NULL COMMENT '13位数字用户标识',
                        `real_name` varchar(20) NOT NULL COMMENT '真实姓名（2-20位中文/字母）',
                        `avatar` varchar(500) DEFAULT NULL COMMENT '头像URL',
                        `password` varchar(100) NOT NULL COMMENT 'Bcrypt加密后的密码',
                        `phone` varchar(11) NOT NULL COMMENT '11位手机号',
                        `role` varchar(20) NOT NULL DEFAULT '普通用户' COMMENT '用户角色：普通用户/管理员/超级管理员',
                        `credit_score` int NOT NULL DEFAULT 100 COMMENT '信用分（初始100）',
                        `register_time` datetime NOT NULL COMMENT '注册时间',
                        `room_types` varchar(100) DEFAULT NULL COMMENT '偏好自习室类型（JSON数组：["SILENT","COMPUTER"]）',
                        `seat_features` varchar(100) DEFAULT NULL COMMENT '偏好座位属性（JSON数组：["hasPower","hasWindow"]）',
                        `avoid_peak_hours` tinyint(1) DEFAULT 0 COMMENT '是否避开高峰时段：0=否，1=是',
                        `max_reserve_duration` int DEFAULT 4 COMMENT '单次预约最长时长（小时，1-6）',
                        `season_name` varchar(50) DEFAULT NULL COMMENT '当前赛季名称',
                        `personal_points` int DEFAULT 0 COMMENT '赛季个人积分',
                        `total_study_time` decimal(10,1) DEFAULT 0 COMMENT '总学习时长（小时）',
                        `total_pomodoro` int DEFAULT 0 COMMENT '总番茄钟数量',
                        `total_study_day` int DEFAULT 0 COMMENT '总学习天数',
                        `total_todo` int DEFAULT 0 COMMENT '总待办任务数',
                        `consecutive_days` int DEFAULT 0 COMMENT '连续打卡天数',
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `uk_person_id` (`person_id`),
                        KEY `idx_role` (`role`),
                        KEY `idx_register_time` (`register_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户核心表';

-- ----------------------------
-- 2. 自习室表 (study_room)
-- ----------------------------
DROP TABLE IF EXISTS `study_room`;
CREATE TABLE `study_room` (
                              `id` int NOT NULL AUTO_INCREMENT COMMENT '自习室ID',
                              `room_name` varchar(50) NOT NULL COMMENT '自习室名称',
                              `campus` varchar(50) NOT NULL COMMENT '校区名称（如：主校区）',
                              `address` varchar(200) NOT NULL COMMENT '详细地址',
                              `open_time` varchar(20) NOT NULL DEFAULT '08:00-22:00' COMMENT '开放时间',
                              `total_seats` int NOT NULL COMMENT '总座位数',
                              `free_seats` int NOT NULL COMMENT '空闲座位数',
                              `status` tinyint NOT NULL DEFAULT 1 COMMENT '座位状态：1=空闲（可预约），0=不可用',
                              `description` varchar(500) DEFAULT NULL COMMENT '自习室描述',
                              `room_type` varchar(20) NOT NULL COMMENT '自习室类型：SILENT/COMPUTER/DISCUSSION',
                              PRIMARY KEY (`id`),
                              KEY `idx_campus` (`campus`),
                              KEY `idx_room_type` (`room_type`),
                              KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自习室信息表';

-- ----------------------------
-- 3. 座位表 (seat)
-- ----------------------------
DROP TABLE IF EXISTS `seat`;
CREATE TABLE `seat` (
                        `id` int NOT NULL AUTO_INCREMENT COMMENT '座位ID',
                        `seat_code` varchar(20) NOT NULL COMMENT '座位编码（如：E区-01）',
                        `room_id` int NOT NULL COMMENT '所属自习室ID',
                        `seat_type` varchar(20) DEFAULT 'SINGLE' COMMENT '座位类型：SINGLE/DOUBLE/TALKSEATS',
                        `status` tinyint NOT NULL DEFAULT 1 COMMENT '座位状态：1=空闲，0=不可用',
                        `has_power` tinyint(1) DEFAULT 0 COMMENT '是否带电源：0=否，1=是',
                        `has_window` tinyint(1) DEFAULT 0 COMMENT '是否靠窗：0=否，1=是',
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `uk_room_seat_code` (`room_id`,`seat_code`),
                        KEY `idx_status` (`status`),
                        KEY `idx_seat_type` (`seat_type`),
                        KEY `idx_features` (`has_power`,`has_window`),
                        CONSTRAINT `fk_seat_room` FOREIGN KEY (`room_id`) REFERENCES `study_room` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='座位信息表';

-- ----------------------------
-- 4. 预约表 (reservation)
-- ----------------------------
DROP TABLE IF EXISTS `reservation`;
CREATE TABLE `reservation` (
                               `id` bigint NOT NULL AUTO_INCREMENT COMMENT '预约记录ID',
                               `seat_id` int NOT NULL COMMENT '座位ID',
                               `person_id` varchar(13) NOT NULL COMMENT '预约发起人ID',
                               `reserve_date` date NOT NULL COMMENT '预约日期（仅限今日/明日）',
                               `start_time` time NOT NULL COMMENT '预约开始时间（08:00-22:00）',
                               `end_time` time NOT NULL COMMENT '预约结束时间（08:00-22:00）',
                               `status` varchar(20) NOT NULL DEFAULT '未开始' COMMENT '预约状态：未开始/进行中/已结束/已取消',
                               `user_list` varchar(500) NOT NULL COMMENT '预约参与人列表（JSON数组：["2024091204005","2024091204006"]）',
                               `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                               `check_in_time` datetime DEFAULT NULL COMMENT '签到时间',
                               `check_out_time` datetime DEFAULT NULL COMMENT '签退时间',
                               PRIMARY KEY (`id`),
                               KEY `idx_person_id` (`person_id`),
                               KEY `idx_seat_id` (`seat_id`),
                               KEY `idx_reserve_date` (`reserve_date`),
                               KEY `idx_status` (`status`),
                               CONSTRAINT `fk_reservation_seat` FOREIGN KEY (`seat_id`) REFERENCES `seat` (`id`) ON DELETE CASCADE,
                               CONSTRAINT `fk_reservation_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='座位预约表';

-- ----------------------------
-- 5. 待办任务表 (to do)
-- ----------------------------
DROP TABLE IF EXISTS `todo`;
CREATE TABLE `todo` (
                        `id` bigint NOT NULL AUTO_INCREMENT COMMENT '待办任务ID',
                        `person_id` varchar(13) NOT NULL COMMENT '所属用户ID',
                        `title` varchar(100) NOT NULL COMMENT '任务标题',
                        `description` varchar(500) DEFAULT NULL COMMENT '任务描述',
                        `due_date` date NOT NULL COMMENT '截止日期',
                        `priority` varchar(10) NOT NULL COMMENT '优先级：HIGH/MEDIUM/LOW',
                        `status` varchar(20) NOT NULL DEFAULT 'IN_PROGRESS' COMMENT '任务状态：IN_PROGRESS/DONE',
                        `done_time` datetime DEFAULT NULL COMMENT '完成时间（状态为DONE时填充）',
                        `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                        PRIMARY KEY (`id`),
                        KEY `idx_person_id` (`person_id`),
                        KEY `idx_status` (`status`),
                        KEY `idx_due_date` (`due_date`),
                        CONSTRAINT `fk_todo_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='待办任务表';

-- ----------------------------
-- 6. 伙伴请求表 (partner_request)
-- ----------------------------
DROP TABLE IF EXISTS `partner_request`;
CREATE TABLE `partner_request` (
                                   `id` bigint NOT NULL AUTO_INCREMENT COMMENT '请求ID',
                                   `sender_person_id` varchar(13) NOT NULL COMMENT '发起方用户ID',
                                   `target_person_id` varchar(13) NOT NULL COMMENT '接收方用户ID',
                                   `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '请求状态：PENDING/ACCEPTED/REJECTED',
                                   `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                   `update_time` datetime DEFAULT NULL COMMENT '处理时间',
                                   PRIMARY KEY (`id`),
                                   UNIQUE KEY `uk_sender_target` (`sender_person_id`,`target_person_id`),
                                   KEY `idx_target_status` (`target_person_id`,`status`),
                                   CONSTRAINT `fk_request_sender` FOREIGN KEY (`sender_person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE,
                                   CONSTRAINT `fk_request_target` FOREIGN KEY (`target_person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='互促学习伙伴请求表';

-- ----------------------------
-- 7. 伙伴关系表 (partner_relation)
-- ----------------------------
DROP TABLE IF EXISTS `partner_relation`;
CREATE TABLE `partner_relation` (
                                    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '伙伴关系ID',
                                    `person_id` varchar(13) NOT NULL COMMENT '当前用户ID',
                                    `partner_person_id` varchar(13) NOT NULL COMMENT '伙伴用户ID',
                                    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立时间',
                                    PRIMARY KEY (`id`),
                                    UNIQUE KEY `uk_person_partner` (`person_id`,`partner_person_id`),
                                    KEY `idx_partner_id` (`partner_person_id`),
                                    CONSTRAINT `fk_relation_person` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE,
                                    CONSTRAINT `fk_relation_partner` FOREIGN KEY (`partner_person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='互促学习伙伴关系表';

-- ----------------------------
-- 8. 公告表 (announcement)
-- ----------------------------
DROP TABLE IF EXISTS `announcement`;
CREATE TABLE `announcement` (
                                `id` bigint NOT NULL AUTO_INCREMENT COMMENT '公告ID',
                                `title` varchar(100) NOT NULL COMMENT '公告标题',
                                `content` text NOT NULL COMMENT '公告内容',
                                `publish_time` datetime NOT NULL COMMENT '发布时间',
                                `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                PRIMARY KEY (`id`),
                                KEY `idx_publish_time` (`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

-- ----------------------------
-- 9. 番茄钟表 (pomodoro)
-- ----------------------------
DROP TABLE IF EXISTS `pomodoro`;
CREATE TABLE `pomodoro` (
                            `id` bigint NOT NULL AUTO_INCREMENT COMMENT '番茄钟ID',
                            `person_id` varchar(13) NOT NULL COMMENT '所属用户ID',
                            `duration` int NOT NULL DEFAULT 25 COMMENT '番茄钟时长（分钟）默认25分钟',
                            `break_duration` int NOT NULL DEFAULT 5 COMMENT '休息时长（分钟）默认5分钟',
                            `start_time` datetime NOT NULL COMMENT '开始时间',
                            `close_time` datetime DEFAULT NULL COMMENT '关闭时间',
                            PRIMARY KEY (`id`),
                            KEY `idx_person_id` (`person_id`),
                            KEY `idx_start_time` (`start_time`),
                            CONSTRAINT `fk_pomodoro_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='番茄钟记录表';

-- ----------------------------
-- 10. 勋章表 (medal)
-- ----------------------------
DROP TABLE IF EXISTS `medal`;
CREATE TABLE `medal` (
                         `id` bigint NOT NULL AUTO_INCREMENT COMMENT '勋章ID',
                         `medal_name` varchar(50) NOT NULL COMMENT '勋章名称',
                         `description` varchar(200) NOT NULL COMMENT '勋章描述',
                         `icon_url` varchar(500) NOT NULL COMMENT '勋章图标URL',
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `uk_medal_name` (`medal_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='勋章配置表';

-- ----------------------------
-- 11. 勋章分配表 (medal_assignment)
-- ----------------------------
DROP TABLE IF EXISTS `medal_assignment`;
CREATE TABLE `medal_assignment` (
                                    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分配记录ID',
                                    `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                    `medal_id` bigint NOT NULL COMMENT '勋章ID',
                                    `assign_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
                                    PRIMARY KEY (`id`),
                                    UNIQUE KEY `uk_person_medal` (`person_id`,`medal_id`),
                                    KEY `idx_person_id` (`person_id`),
                                    CONSTRAINT `fk_medal_assign_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE,
                                    CONSTRAINT `fk_medal_assign_medal` FOREIGN KEY (`medal_id`) REFERENCES `medal` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户勋章分配表';

-- ----------------------------
-- 12. 信用分记录表 (credit_record)
-- ----------------------------
DROP TABLE IF EXISTS `credit_appeal`;
DROP TABLE IF EXISTS `credit_record`;
CREATE TABLE `credit_record` (
                                 `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
                                 `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                 `change_type` varchar(10) NOT NULL COMMENT '变更类型：扣除/增加',
                                 `change_score` int NOT NULL COMMENT '变更分数（负数为扣除，正数为增加）',
                                 `current_score` int NOT NULL COMMENT '变更后当前分数',
                                 `reason` varchar(200) NOT NULL COMMENT '变更原因',
                                 `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                 `can_appeal` tinyint(1) DEFAULT 0 COMMENT '是否可申诉：0=否，1=是',
                                 PRIMARY KEY (`id`),
                                 KEY `idx_person_id` (`person_id`),
                                 KEY `idx_create_time` (`create_time`),
                                 CONSTRAINT `fk_credit_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分变更记录表';

-- ----------------------------
-- 12.1 信用申诉表 (credit_appeal)
-- ----------------------------
DROP TABLE IF EXISTS `credit_appeal`;
CREATE TABLE `credit_appeal` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申诉ID',
    `credit_record_id` bigint NOT NULL COMMENT '被申诉的信用流水ID',
    `person_id` varchar(13) NOT NULL COMMENT '申诉人用户ID',
    `appeal_reason` varchar(500) NOT NULL COMMENT '申诉原因',
    `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/APPROVED/REJECTED',
    `reviewer_person_id` varchar(13) DEFAULT NULL COMMENT '审核人用户ID',
    `review_remark` varchar(500) DEFAULT NULL COMMENT '审核备注',
    `restore_credit_record_id` bigint DEFAULT NULL COMMENT '申诉通过后恢复信用的流水ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `review_time` datetime DEFAULT NULL COMMENT '审核时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_credit_appeal_record` (`credit_record_id`),
    KEY `idx_appeal_person_time` (`person_id`,`create_time`),
    KEY `idx_appeal_status_time` (`status`,`create_time`),
    CONSTRAINT `fk_appeal_record` FOREIGN KEY (`credit_record_id`) REFERENCES `credit_record` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_appeal_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE,
    CONSTRAINT `fk_appeal_restore_record` FOREIGN KEY (`restore_credit_record_id`) REFERENCES `credit_record` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用申诉表';

-- ----------------------------
-- 13. 积分排行榜表 (points_ranking)
-- ----------------------------
DROP TABLE IF EXISTS `points_ranking`;
CREATE TABLE `points_ranking` (
                                  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '排行榜ID',
                                  `season_name` varchar(50) NOT NULL COMMENT '赛季名称',
                                  `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                  `points` int NOT NULL DEFAULT 0 COMMENT '赛季积分',
                                  `rank` int NOT NULL COMMENT '个人排名',
                                  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                  PRIMARY KEY (`id`),
                                  UNIQUE KEY `uk_season_person` (`season_name`,`person_id`),
                                  KEY `idx_season_rank` (`season_name`,`rank`),
                                  CONSTRAINT `fk_ranking_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='个人积分排行榜表';

-- ----------------------------
-- 13.1 积分排名更新存储过程
-- ----------------------------
DROP PROCEDURE IF EXISTS update_points_ranking;
DELIMITER $$
CREATE PROCEDURE update_points_ranking(IN p_season_name VARCHAR(50))
BEGIN
    SET @rank = 0;
    UPDATE points_ranking pr
    INNER JOIN (
        SELECT id, @rank := @rank + 1 as new_rank
        FROM points_ranking
        WHERE season_name = p_season_name
        ORDER BY points DESC, update_time ASC
    ) ranked ON pr.id = ranked.id
    SET pr.rank = ranked.new_rank
    WHERE pr.season_name = p_season_name;
END$$
DELIMITER ;

-- ----------------------------
-- 14. 伙伴积分排行榜表 (partner_points_ranking)
-- ----------------------------
DROP TABLE IF EXISTS `partner_points_ranking`;
CREATE TABLE `partner_points_ranking` (
                                          `id` bigint NOT NULL AUTO_INCREMENT COMMENT '伙伴排行榜ID',
                                          `season_name` varchar(50) NOT NULL COMMENT '赛季名称',
                                          `pair_id` bigint NOT NULL COMMENT '伙伴对ID（关联partner_relation表组合）',
                                          `members` varchar(200) NOT NULL COMMENT '伙伴成员（JSON数组：[{"personId":"xxx","realName":"xxx"},...]）',
                                          `total_points` int NOT NULL DEFAULT 0 COMMENT '伙伴总积分',
                                          `rank` int NOT NULL COMMENT '伙伴对排名',
                                          `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                          PRIMARY KEY (`id`),
                                          UNIQUE KEY `uk_season_pair` (`season_name`,`pair_id`),
                                          KEY `idx_season_rank` (`season_name`,`rank`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='伙伴积分排行榜表';

-- ----------------------------
-- 14.1 伙伴积分排名更新存储过程
-- ----------------------------
DROP PROCEDURE IF EXISTS update_partner_points_ranking;
DELIMITER $$
CREATE PROCEDURE update_partner_points_ranking(IN p_season_name VARCHAR(50))
BEGIN
    SET @rank = 0;
    UPDATE partner_points_ranking pr
    INNER JOIN (
        SELECT id, @rank := @rank + 1 as new_rank
        FROM partner_points_ranking
        WHERE season_name = p_season_name
        ORDER BY total_points DESC, update_time ASC
    ) ranked ON pr.id = ranked.id
    SET pr.rank = ranked.new_rank
    WHERE pr.season_name = p_season_name;
END$$
DELIMITER ;

-- ----------------------------
-- 15. 学习提醒表 (partner_reminder)
-- ----------------------------
DROP TABLE IF EXISTS `partner_reminder`;
CREATE TABLE `partner_reminder` (
                                    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '提醒ID',
                                    `partner_id` bigint NOT NULL COMMENT '伙伴关系ID',
                                    `sender_person_id` varchar(13) NOT NULL COMMENT '发送方用户ID',
                                    `receiver_person_id` varchar(13) NOT NULL COMMENT '接收方用户ID',
                                    `content` varchar(500) NOT NULL COMMENT '提醒内容',
                                    `sent_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
                                    PRIMARY KEY (`id`),
                                    KEY `idx_partner_id` (`partner_id`),
                                    KEY `idx_sent_time` (`sent_time`),
                                    CONSTRAINT `fk_reminder_partner` FOREIGN KEY (`partner_id`) REFERENCES `partner_relation` (`id`) ON DELETE CASCADE,
                                    CONSTRAINT `fk_reminder_sender` FOREIGN KEY (`sender_person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE,
                                    CONSTRAINT `fk_reminder_receiver` FOREIGN KEY (`receiver_person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='伙伴学习提醒表';

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------
-- AI异步任务控制表 (ai_task)
-- ----------------------------
DROP TABLE IF EXISTS `ai_task`;
CREATE TABLE `ai_task` (
    `request_id` varchar(36) NOT NULL COMMENT '任务唯一ID（UUID）',
    `person_id` varchar(13) NOT NULL COMMENT '任务所属用户',
    `session_id` varchar(64) DEFAULT NULL COMMENT '会话ID，预留给Agent会话隔离',
    `type` varchar(30) NOT NULL COMMENT 'SEAT_RECOMMEND/TODO_SUGGESTION/AI_ASSISTANT',
    `status` varchar(20) NOT NULL COMMENT 'PENDING/RUNNING/SUCCESS/FAILED/TIMEOUT/CANCELLED',
    `request_payload` json DEFAULT NULL COMMENT '请求快照',
    `result_payload` json DEFAULT NULL COMMENT '结果快照',
    `error_code` varchar(50) DEFAULT NULL COMMENT '失败错误码',
    `retry_count` int NOT NULL DEFAULT 0 COMMENT '重试次数',
    `created_at` datetime NOT NULL COMMENT '创建时间',
    `started_at` datetime DEFAULT NULL COMMENT '开始时间',
    `finished_at` datetime DEFAULT NULL COMMENT '完成时间',
    `expires_at` datetime NOT NULL COMMENT '过期时间',
    PRIMARY KEY (`request_id`),
    KEY `idx_ai_task_person_created` (`person_id`,`created_at`),
    KEY `idx_ai_task_status_expires` (`status`,`expires_at`),
    CONSTRAINT `fk_ai_task_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI异步任务表';

-- ----------------------------
-- Agent 写操作草稿表 (agent_action)
-- ----------------------------
DROP TABLE IF EXISTS `agent_action`;
CREATE TABLE `agent_action` (
    `action_id` varchar(36) NOT NULL COMMENT '草稿唯一ID（UUID）',
    `request_id` varchar(36) NOT NULL COMMENT '对应的AI助理requestId',
    `person_id` varchar(13) NOT NULL COMMENT '草稿所属用户',
    `session_id` varchar(64) DEFAULT NULL COMMENT '会话ID，可空',
    `type` varchar(40) NOT NULL COMMENT 'CREATE_TODO/COMPLETE_TODO/DELETE_TODO/BATCH_UPDATE_TODOS',
    `status` varchar(20) NOT NULL COMMENT 'PENDING/CONFIRMED/CANCELLED/EXPIRED/FAILED',
    `payload` json NOT NULL COMMENT '待执行参数',
    `summary` varchar(500) NOT NULL COMMENT '给用户看的操作摘要',
    `result_payload` json DEFAULT NULL COMMENT '确认执行后的结果快照',
    `expires_at` datetime NOT NULL COMMENT '过期时间',
    `created_at` datetime NOT NULL COMMENT '创建时间',
    `confirmed_at` datetime DEFAULT NULL COMMENT '确认时间',
    `cancelled_at` datetime DEFAULT NULL COMMENT '取消时间',
    `executed_at` datetime DEFAULT NULL COMMENT '执行时间',
    PRIMARY KEY (`action_id`),
    UNIQUE KEY `uk_agent_action_request_id` (`request_id`),
    KEY `idx_agent_action_person_created` (`person_id`,`created_at`),
    KEY `idx_agent_action_status_expires` (`status`,`expires_at`),
    CONSTRAINT `fk_agent_action_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent写操作草稿表';

-- ----------------------------
-- 16. ML服务 - 座位推荐结果表 (ml_seat_recommend_result)
-- ----------------------------
DROP TABLE IF EXISTS `ml_seat_recommend_result`;
CREATE TABLE `ml_seat_recommend_result` (
                                            `id` bigint NOT NULL AUTO_INCREMENT COMMENT '结果ID',
                                            `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                            `reserve_date` date DEFAULT NULL COMMENT '预约日期',
                                            `recommendations` json NOT NULL COMMENT '推荐结果（JSON数组）',
                                            `calculate_time` datetime NOT NULL COMMENT '计算时间',
                                            `calculate_duration` int DEFAULT NULL COMMENT '计算耗时（毫秒）',
                                            `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                            PRIMARY KEY (`id`),
                                            KEY `idx_person_id` (`person_id`),
                                            KEY `idx_create_time` (`create_time`),
                                            CONSTRAINT `fk_ml_seat_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ML座位推荐结果表';

-- ----------------------------
-- 17. ML服务 - 待办建议结果表 (ml_todo_suggestion_result)
-- ----------------------------
DROP TABLE IF EXISTS `ml_todo_suggestion_result`;
CREATE TABLE `ml_todo_suggestion_result` (
                                             `id` bigint NOT NULL AUTO_INCREMENT COMMENT '结果ID',
                                             `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                             `suggestion` text NOT NULL COMMENT '学习建议内容',
                                             `timestamp` bigint NOT NULL COMMENT '请求时间戳',
                                             `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                             PRIMARY KEY (`id`),
                                             KEY `idx_person_id` (`person_id`),
                                             KEY `idx_create_time` (`create_time`),
                                             CONSTRAINT `fk_ml_todo_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ML待办建议结果表';

-- ----------------------------
-- 18. ML服务 - AI助理回答结果表 (ml_ai_assistant_result)
-- ----------------------------
DROP TABLE IF EXISTS `ml_ai_assistant_result`;
CREATE TABLE `ml_ai_assistant_result` (
                                          `id` bigint NOT NULL AUTO_INCREMENT COMMENT '结果ID',
                                          `request_id` varchar(100) NOT NULL COMMENT '请求ID（UUID）',
                                          `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                          `question` text COMMENT '用户问题（可选，ML结果中通常不返回）',
                                          `answer` text NOT NULL COMMENT 'AI回答内容',
                                          `timestamp` bigint NOT NULL COMMENT '请求时间戳',
                                          `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                          PRIMARY KEY (`id`),
                                          UNIQUE KEY `uk_request_id` (`request_id`),
                                          KEY `idx_person_id` (`person_id`),
                                          KEY `idx_create_time` (`create_time`),
                                          CONSTRAINT `fk_ml_assistant_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ML AI助理回答结果表';

-- ----------------------------
-- 19. ML服务 - 爽约风险打分表 (ml_noshow_prediction)
--     ML 服务实时打分（services/noshow_score_service.py）与批量打分
--     （python -m ml.noshow predict）都会写入本表；缺表会导致
--     打分结果落库失败（1146），风险提醒链路静默降级。
-- ----------------------------
DROP TABLE IF EXISTS `ml_noshow_prediction`;
CREATE TABLE `ml_noshow_prediction` (
                                        `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                        `reservation_id` bigint NOT NULL COMMENT '预约ID',
                                        `person_id` varchar(13) NOT NULL COMMENT '用户ID',
                                        `risk_score` decimal(6,4) NOT NULL COMMENT '爽约风险分（0~1）',
                                        `risk_level` varchar(10) NOT NULL COMMENT '风险等级（高/中/低）',
                                        `model_version` varchar(64) NOT NULL COMMENT '模型版本',
                                        `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                        PRIMARY KEY (`id`),
                                        UNIQUE KEY `uk_reservation` (`reservation_id`),
                                        KEY `idx_person_id` (`person_id`),
                                        CONSTRAINT `fk_ml_noshow_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ML爽约风险打分表';

-- ============================================================
-- 以下为 v2 新增表（学习记录/社交/通知/积分流水/审计日志）
-- ============================================================

-- 2. 学习记录表 (study_record)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `study_record` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `person_id` varchar(13) NOT NULL COMMENT '用户ID（13位学号）',
    `study_date` date NOT NULL COMMENT '学习日期',
    `duration` int NOT NULL DEFAULT 0 COMMENT '当日学习时长（分钟）',
    `completed_pomodoros` int NOT NULL DEFAULT 0 COMMENT '当日完成番茄钟数量',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_person_date` (`person_id`,`study_date`),
    CONSTRAINT `fk_study_record_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习记录表（按日合并）';

-- ----------------------------
-- 3. 社交学习搭子表 (buddy)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `buddy` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '搭子关系ID',
    `person_id` varchar(13) NOT NULL COMMENT '发起方用户ID',
    `buddy_person_id` varchar(13) NOT NULL COMMENT '搭子用户ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_person_buddy` (`person_id`,`buddy_person_id`),
    KEY `idx_buddy_person` (`buddy_person_id`),
    CONSTRAINT `fk_buddy_owner` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE,
    CONSTRAINT `fk_buddy_target` FOREIGN KEY (`buddy_person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社交学习搭子表';

-- ----------------------------
-- 4. 知识分享表 (share)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `share` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分享ID',
    `person_id` varchar(13) NOT NULL COMMENT '作者用户ID',
    `title` varchar(100) NOT NULL COMMENT '分享标题',
    `content` text NOT NULL COMMENT '分享内容',
    `type` varchar(20) DEFAULT 'EXPERIENCE' COMMENT '分享类型：EXPERIENCE/NOTE/QUESTION/RESOURCE',
    `tags` varchar(255) DEFAULT '[]' COMMENT '标签（JSON数组）',
    `like_count` int NOT NULL DEFAULT 0 COMMENT '点赞数',
    `comment_count` int NOT NULL DEFAULT 0 COMMENT '评论数',
    `audit_status` varchar(20) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态：PENDING/APPROVED/REJECTED',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`id`),
    KEY `idx_person_id` (`person_id`),
    KEY `idx_create_time` (`create_time`),
    CONSTRAINT `fk_share_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识分享表';

-- ----------------------------
-- 5. 分享评论表 (share_comment)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `share_comment` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    `share_id` bigint NOT NULL COMMENT '分享ID',
    `person_id` varchar(13) NOT NULL COMMENT '评论人用户ID',
    `content` varchar(500) NOT NULL COMMENT '评论内容',
    `audit_status` varchar(20) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态：PENDING/APPROVED/REJECTED',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
    PRIMARY KEY (`id`),
    KEY `idx_share_id` (`share_id`),
    KEY `idx_person_id` (`person_id`),
    CONSTRAINT `fk_comment_share` FOREIGN KEY (`share_id`) REFERENCES `share` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_comment_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分享评论表';

-- ----------------------------
-- 6. 分享点赞表 (share_like)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `share_like` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '点赞记录ID',
    `share_id` bigint NOT NULL COMMENT '分享ID',
    `person_id` varchar(13) NOT NULL COMMENT '点赞人用户ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_share_person` (`share_id`,`person_id`),
    CONSTRAINT `fk_like_share` FOREIGN KEY (`share_id`) REFERENCES `share` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_like_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分享点赞表（一人一赞）';

-- ----------------------------
-- 7. 学习状态动态表 (study_status)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `study_status` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '状态ID',
    `person_id` varchar(13) NOT NULL COMMENT '发布人用户ID',
    `status` varchar(200) NOT NULL COMMENT '状态内容',
    `study_room` varchar(100) DEFAULT NULL COMMENT '学习地点（自习室名称）',
    `seat_number` varchar(50) DEFAULT NULL COMMENT '座位号',
    `like_count` int NOT NULL DEFAULT 0 COMMENT '点赞数',
    `audit_status` varchar(20) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态：PENDING/APPROVED/REJECTED',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`id`),
    KEY `idx_person_id` (`person_id`),
    KEY `idx_create_time` (`create_time`),
    CONSTRAINT `fk_status_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习状态动态表';

-- ----------------------------
-- 8. 状态点赞表 (status_like)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `status_like` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '点赞记录ID',
    `status_id` bigint NOT NULL COMMENT '状态ID',
    `person_id` varchar(13) NOT NULL COMMENT '点赞人用户ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_status_person` (`status_id`,`person_id`),
    CONSTRAINT `fk_slike_status` FOREIGN KEY (`status_id`) REFERENCES `study_status` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_slike_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='状态点赞表（一人一赞）';

-- ----------------------------
-- 9. 站内通知表 (notification)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `notification` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    `person_id` varchar(13) NOT NULL COMMENT '接收人用户ID',
    `type` varchar(30) NOT NULL COMMENT '通知类型：PARTNER_REQUEST/PARTNER_REMINDER/MEDAL/CREDIT/SYSTEM',
    `title` varchar(100) NOT NULL COMMENT '通知标题',
    `content` varchar(500) NOT NULL COMMENT '通知内容',
    `related_id` bigint DEFAULT NULL COMMENT '关联业务ID',
    `is_read` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否已读：0=未读，1=已读',
    `biz_key` varchar(120) DEFAULT NULL COMMENT '重要通知业务幂等键，普通通知为空',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_notification_biz_key` (`biz_key`),
    KEY `idx_person_read` (`person_id`,`is_read`),
    KEY `idx_create_time` (`create_time`),
    CONSTRAINT `fk_notification_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知表';

-- ----------------------------
-- 10. 积分流水表 (points_ledger)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `points_ledger` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '流水ID',
    `person_id` varchar(13) NOT NULL COMMENT '用户ID',
    `season_name` varchar(50) DEFAULT NULL COMMENT '赛季名称',
    `change_type` varchar(10) NOT NULL COMMENT '变更类型：增加/扣除',
    `change_points` int NOT NULL COMMENT '变更积分（正数增加，负数扣除）',
    `current_points` int NOT NULL DEFAULT 0 COMMENT '变更后当前积分',
    `reason` varchar(200) NOT NULL COMMENT '变更原因',
    `biz_key` varchar(100) DEFAULT NULL COMMENT '积分业务唯一键',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_ledger_biz_key` (`biz_key`),
    KEY `idx_person_time` (`person_id`,`create_time`),
    CONSTRAINT `fk_ledger_user` FOREIGN KEY (`person_id`) REFERENCES `user` (`person_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水表';

-- ----------------------------
-- 11. 后台审计日志表 (admin_audit_log)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `admin_audit_log` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `operator_person_id` varchar(13) NOT NULL COMMENT '操作人学号',
    `operator_name` varchar(20) DEFAULT NULL COMMENT '操作人姓名',
    `action` varchar(50) NOT NULL COMMENT '操作类型：CREDIT_UPDATE/ROOM_CREATE/SEAT_STATUS等',
    `target_type` varchar(30) NOT NULL COMMENT '操作对象类型：USER/ROOM/SEAT/RESERVATION等',
    `target_id` varchar(50) DEFAULT NULL COMMENT '操作对象ID',
    `detail` varchar(1000) DEFAULT NULL COMMENT '操作详情',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_operator` (`operator_person_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台审计日志表';

SET FOREIGN_KEY_CHECKS = 1;
