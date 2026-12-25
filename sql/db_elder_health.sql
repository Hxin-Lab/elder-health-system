/*
 Navicat Premium Data Transfer

 Source Server         : MySQL5.7(本机)
 Source Server Type    : MySQL
 Source Server Version : 50717
 Source Host           : localhost:3306
 Source Schema         : db_elder_health

 Target Server Type    : MySQL
 Target Server Version : 50717
 File Encoding         : 65001

 Date: 14/09/2026 23:50:50
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for activity
-- ----------------------------
DROP TABLE IF EXISTS `activity`;
CREATE TABLE `activity`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '活动ID',
  `community_id` bigint(20) NOT NULL COMMENT '所属社区ID',
  `activity_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '活动类型(FREE_CLINIC义诊 LECTURE讲座 SPORTS运动 ENTERTAINMENT文娱OTHER其他)',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '活动标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '活动描述',
  `cover_image` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '封面图片',
  `location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '活动地点',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `max_participants` int(11) NULL DEFAULT 0 COMMENT '最大参与人数(0不限)',
  `current_count` int(11) NULL DEFAULT 0 COMMENT '当前报名人数',
  `registration_deadline` datetime NULL DEFAULT NULL COMMENT '报名截止时间',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'UPCOMING' COMMENT '状态(UPCOMING即将开始 ONGOING进行中 FINISHED已结束 CANCELLED已取消)',
  `publisher_id` bigint(20) NULL DEFAULT NULL COMMENT '发布人ID',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '纬度(签到定位)',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '经度(签到定位)',
  `checkin_code` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '签到验证码',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_community_id`(`community_id`) USING BTREE COMMENT '社区索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引',
  INDEX `idx_start_time`(`start_time`) USING BTREE COMMENT '开始时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 16 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '社区活动表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of activity
-- ----------------------------















-- ----------------------------
-- Table structure for activity_checkin
-- ----------------------------
DROP TABLE IF EXISTS `activity_checkin`;
CREATE TABLE `activity_checkin`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '签到ID',
  `registration_id` bigint(20) NOT NULL COMMENT '报名ID',
  `activity_id` bigint(20) NOT NULL COMMENT '活动ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `checkin_method` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'QR_CODE' COMMENT '签到方式(QR_CODE扫码 MANUAL手动)',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '签到纬度',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '签到经度',
  `checkin_at` datetime NOT NULL COMMENT '签到时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_registration`(`registration_id`) USING BTREE COMMENT '报名唯一索引',
  INDEX `idx_activity_id`(`activity_id`) USING BTREE COMMENT '活动索引'
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '活动签到表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of activity_checkin
-- ----------------------------


-- ----------------------------
-- Table structure for activity_registration
-- ----------------------------
DROP TABLE IF EXISTS `activity_registration`;
CREATE TABLE `activity_registration`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '报名ID',
  `activity_id` bigint(20) NOT NULL COMMENT '活动ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `registrant_id` bigint(20) NOT NULL COMMENT '报名人ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'REGISTERED' COMMENT '状态(REGISTERED已报名 CANCELLED已取消)',
  `cancelled_at` datetime NULL DEFAULT NULL COMMENT '取消时间',
  `cancel_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '取消原因',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_activity_elder`(`activity_id`, `elder_id`) USING BTREE COMMENT '活动长者唯一索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引'
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '活动报名表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of activity_registration
-- ----------------------------







-- ----------------------------
-- Table structure for alert_record
-- ----------------------------
DROP TABLE IF EXISTS `alert_record`;
CREATE TABLE `alert_record`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '预警ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `alert_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '预警类型(VITAL_SIGN体征异常 MEDICATION漏服 ACTIVITY活动异常 SOS求助)',
  `alert_level` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '预警级别(INFO一般 WARNING警告 CRITICAL严重)',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '预警标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '预警内容',
  `source` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'SYSTEM' COMMENT '预警来源(SYSTEM AI自动 MANUAL人工)',
  `related_id` bigint(20) NULL DEFAULT NULL COMMENT '关联业务ID',
  `related_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '关联业务类型',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'UNREAD' COMMENT '状态(UNREAD未读 READ已读 PROCESSING处理中 RESOLVED已解决)',
  `handler_id` bigint(20) NULL DEFAULT NULL COMMENT '处理人ID',
  `handled_at` datetime NULL DEFAULT NULL COMMENT '处理时间',
  `handle_result` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '处理结果',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_alert_type`(`alert_type`) USING BTREE COMMENT '预警类型索引',
  INDEX `idx_alert_level`(`alert_level`) USING BTREE COMMENT '预警级别索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引',
  INDEX `idx_created_at`(`created_at`) USING BTREE COMMENT '创建时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '预警记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of alert_record
-- ----------------------------








-- ----------------------------
-- Table structure for announcement
-- ----------------------------
DROP TABLE IF EXISTS `announcement`;
CREATE TABLE `announcement`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `community_id` bigint(20) NOT NULL COMMENT '社区ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告内容(HTML)',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '封面图片',
  `push_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'ALL' COMMENT '推送范围(ALL全部 ELDER仅长者 FAMILY仅家属VOLUNTEER志愿者)',
  `is_top` tinyint(4) NULL DEFAULT 0 COMMENT '是否置顶(0否 1是)',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'PUBLISHED' COMMENT '状态(DRAFT草稿 PUBLISHED已发布 OFFLINE已下线)',
  `publisher_id` bigint(20) NULL DEFAULT NULL COMMENT '发布人ID',
  `published_at` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `offline_at` datetime NULL DEFAULT NULL COMMENT '下线时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_community_id`(`community_id`) USING BTREE COMMENT '社区索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引',
  INDEX `idx_published_at`(`published_at`) USING BTREE COMMENT '发布时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 21 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '公告表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of announcement
-- ----------------------------




















-- ----------------------------
-- Table structure for announcement_read_record
-- ----------------------------
DROP TABLE IF EXISTS `announcement_read_record`;
CREATE TABLE `announcement_read_record`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '阅读记录ID',
  `announcement_id` bigint(20) NOT NULL COMMENT '公告ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `read_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_ann_user`(`announcement_id`, `user_id`) USING BTREE COMMENT '公告用户唯一索引',
  INDEX `idx_user_id`(`user_id`) USING BTREE COMMENT '用户索引'
) ENGINE = InnoDB AUTO_INCREMENT = 15 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '公告阅读记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of announcement_read_record
-- ----------------------------









-- ----------------------------
-- Table structure for audit_log
-- ----------------------------
DROP TABLE IF EXISTS `audit_log`;
CREATE TABLE `audit_log`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint(20) NULL DEFAULT NULL COMMENT '操作用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '操作用户名',
  `user_role` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '用户角色',
  `action` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '操作动作',
  `target_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '操作目标类型',
  `target_id` bigint(20) NULL DEFAULT NULL COMMENT '操作目标ID',
  `detail` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '操作详情(JSON)',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '操作IP',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '用户代理',
  `result` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'SUCCESS' COMMENT '操作结果(SUCCESS成功 FAIL失败)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_user_id`(`user_id`) USING BTREE COMMENT '用户索引',
  INDEX `idx_action`(`action`) USING BTREE COMMENT '操作索引',
  INDEX `idx_target`(`target_type`, `target_id`) USING BTREE COMMENT '目标类型ID复合索引',
  INDEX `idx_created_at`(`created_at`) USING BTREE COMMENT '创建时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '操作审计日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of audit_log
-- ----------------------------


-- ----------------------------
-- Table structure for chat_message
-- ----------------------------
DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `sender_id` bigint(20) NOT NULL COMMENT '发送者ID',
  `receiver_id` bigint(20) NOT NULL COMMENT '接收者ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '消息内容',
  `msg_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'TEXT' COMMENT '消息类型(TEXT文本 IMAGE图片 VOICE语音 FILE文件)',
  `file_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '文件URL',
  `is_read` tinyint(4) NULL DEFAULT 0 COMMENT '是否已读(0未读 1已读)',
  `read_at` datetime NULL DEFAULT NULL COMMENT '阅读时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_sender_id`(`sender_id`) USING BTREE COMMENT '发送者索引',
  INDEX `idx_receiver_id`(`receiver_id`) USING BTREE COMMENT '接收者索引',
  INDEX `idx_created_at`(`created_at`) USING BTREE COMMENT '创建时间索引',
  INDEX `idx_sender_receiver`(`sender_id`, `receiver_id`) USING BTREE COMMENT '收发双方复合索引'
) ENGINE = InnoDB AUTO_INCREMENT = 29 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '聊天消息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of chat_message
-- ----------------------------




























-- ----------------------------
-- Table structure for community_admin
-- ----------------------------
DROP TABLE IF EXISTS `community_admin`;
CREATE TABLE `community_admin`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `community_id` bigint(20) NOT NULL COMMENT '社区ID',
  `admin_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ADMIN' COMMENT '管理员类型(ADMIN管理员 STAFF员工)',
  `position` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '职务',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_user_community`(`user_id`, `community_id`) USING BTREE COMMENT '用户社区唯一索引',
  INDEX `idx_community_id`(`community_id`) USING BTREE COMMENT '社区索引'
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '社区管理员表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of community_admin
-- ----------------------------



-- ----------------------------
-- Table structure for elder_info
-- ----------------------------
DROP TABLE IF EXISTS `elder_info`;
CREATE TABLE `elder_info`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '长者ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `id_card` VARCHAR(18) DEFAULT NULL COMMENT '身份证号',
  `emergency_contact` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '紧急联系电话',
  `emergency_relation` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '紧急联系人与长者关系',
  `disease_tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '疾病标签(逗号分隔)',
  `allergy_info` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '过敏信息',
  `medication_tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '常用药品标签',
  `blood_type` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '血型',
  `height` decimal(5, 1) NULL DEFAULT NULL COMMENT '身高(cm)',
  `weight` decimal(5, 1) NULL DEFAULT NULL COMMENT '体重(kg)',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '居住地址',
  `living_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'ALONE' COMMENT '居住状况(ALONE独居 WITH_FAMILY与家人同住 INSTITUTION养老机构)',
  `emergency_info` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '紧急情况备注',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_user_id`(`user_id`) USING BTREE COMMENT '用户唯一索引'
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '长者信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of elder_info
-- ----------------------------







-- ----------------------------
-- Table structure for elder_risk_layer
-- ----------------------------
DROP TABLE IF EXISTS `elder_risk_layer`;
CREATE TABLE `elder_risk_layer`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '风险记录ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `risk_level` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '风险等级(RED红 YELLOW黄 BLUE蓝 GREEN绿)',
  `risk_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '风险分值',
  `assessment_basis` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '评估依据',
  `assessed_at` datetime NOT NULL COMMENT '评估时间',
  `next_follow_at` datetime NULL DEFAULT NULL COMMENT '下次随访时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_risk_level`(`risk_level`) USING BTREE COMMENT '风险等级索引',
  INDEX `idx_assessed_at`(`assessed_at`) USING BTREE COMMENT '评估时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '长者风险分层表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of elder_risk_layer
-- ----------------------------






-- ----------------------------
-- Table structure for emergency_event
-- ----------------------------
DROP TABLE IF EXISTS `emergency_event`;
CREATE TABLE `emergency_event`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '事件ID',
  `event_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '事件类型(SOS求助 ILLNESS突发疾病 ACCIDENT意外 FIRE火灾 OTHER其他)',
  `elder_id` bigint(20) NULL DEFAULT NULL COMMENT '涉事长者ID',
  `trigger_id` bigint(20) NULL DEFAULT NULL COMMENT '触发人ID',
  `trigger_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '触发人类型(ELDER长者 FAMILY家属 VOLUNTEER志愿者)',
  `location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '事发地点',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '纬度',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '经度',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '事件描述',
  `severity` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'MEDIUM' COMMENT '严重程度(LOW低 MEDIUM中 HIGH高)',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'PENDING' COMMENT '状态(PENDING待处理 PROCESSING处理中 RESOLVED已解决)',
  `dispatcher_id` bigint(20) NULL DEFAULT NULL COMMENT '调度人ID',
  `assigned_volunteer_id` bigint(20) NULL DEFAULT NULL COMMENT '指派志愿者ID',
  `notified_family` tinyint(4) NULL DEFAULT 0 COMMENT '是否已通知家属(0否 1是)',
  `notified_community` tinyint(4) NULL DEFAULT 1 COMMENT '是否已通知社区(0否 1是)',
  `resolved_at` datetime NULL DEFAULT NULL COMMENT '解决时间',
  `result_desc` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '处理结果说明',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '应急事件表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of emergency_event
-- ----------------------------


-- ----------------------------
-- Table structure for family_binding
-- ----------------------------
DROP TABLE IF EXISTS `family_binding`;
CREATE TABLE `family_binding`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
  `family_user_id` bigint(20) NOT NULL COMMENT '家属用户ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `relation` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '与长者关系',
  `audit_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '审核状态(PENDING待审 APPROVED通过 REJECTED拒绝UNBOUND已解绑)',
  `audit_comment` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '审核意见',
  `auditor_id` bigint(20) NULL DEFAULT NULL COMMENT '审核人ID',
  `audited_at` datetime NULL DEFAULT NULL COMMENT '审核时间',
  `unbound_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '解绑原因',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_family_elder`(`family_user_id`, `elder_id`) USING BTREE COMMENT '家属长者唯一索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_audit_status`(`audit_status`) USING BTREE COMMENT '审核状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '亲属绑定关系表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of family_binding
-- ----------------------------




-- ----------------------------
-- Table structure for feedback
-- ----------------------------
DROP TABLE IF EXISTS `feedback`;
CREATE TABLE `feedback`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '反馈ID',
  `user_id` bigint(20) NOT NULL COMMENT '反馈用户ID',
  `user_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户类型(ELDER长者 FAMILY家属 VOLUNTEER志愿者)',
  `feedback_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '反馈类型(COMPLAINT投诉 SUGGESTION建议 OTHER其他)',
  `elder_id` bigint(20) NULL DEFAULT NULL COMMENT '关联长者ID',
  `task_id` bigint(20) NULL DEFAULT NULL COMMENT '关联任务ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '反馈标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '反馈内容',
  `images` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '反馈图片(JSON数组)',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'PENDING' COMMENT '状态(PENDING待处理 PROCESSING处理中 RESOLVED已解决 CLOSED已关闭)',
  `handler_id` bigint(20) NULL DEFAULT NULL COMMENT '处理人ID',
  `handle_result` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '处理结果',
  `handled_at` datetime NULL DEFAULT NULL COMMENT '处理时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_user_id`(`user_id`) USING BTREE COMMENT '用户索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '投诉反馈表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of feedback
-- ----------------------------


-- ----------------------------
-- Table structure for health_activity
-- ----------------------------
DROP TABLE IF EXISTS `health_activity`;
CREATE TABLE `health_activity`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '活动记录ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `activity_date` date NOT NULL COMMENT '活动日期',
  `activity_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '活动类型(WALK散步 TAICHI太极 DANCE广场舞 OTHER其他)',
  `duration_minutes` int(11) NOT NULL COMMENT '运动时长(分钟)',
  `steps` int(11) NULL DEFAULT 0 COMMENT '步数',
  `calories` decimal(6, 1) NULL DEFAULT 0.0 COMMENT '消耗卡路里(kcal)',
  `target_met` tinyint(4) NULL DEFAULT 0 COMMENT '是否达标(0未达标 1达标)',
  `source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'SELF' COMMENT '数据来源',
  `operator_id` bigint(20) NULL DEFAULT NULL COMMENT '操作人ID',
  `recorded_at` datetime NOT NULL COMMENT '记录时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_activity_date`(`activity_date`) USING BTREE COMMENT '活动日期索引'
) ENGINE = InnoDB AUTO_INCREMENT = 25 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '活动运动记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of health_activity
-- ----------------------------
























-- ----------------------------
-- Table structure for health_medication
-- ----------------------------
DROP TABLE IF EXISTS `health_medication`;
CREATE TABLE `health_medication`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '药品ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `medication_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '药品名称',
  `dosage` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '每次用量',
  `frequency` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用药频率(每日1次/每日2次/每周1次等)',
  `time_slot` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用药时段(08:00,20:00)',
  `start_date` date NULL DEFAULT NULL COMMENT '开始日期',
  `end_date` date NULL DEFAULT NULL COMMENT '结束日期',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态(0停用 1启用)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '药品信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of health_medication
-- ----------------------------







-- ----------------------------
-- Table structure for health_medication_record
-- ----------------------------
DROP TABLE IF EXISTS `health_medication_record`;
CREATE TABLE `health_medication_record`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '打卡记录ID',
  `medication_id` bigint(20) NOT NULL COMMENT '药品ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `scheduled_time` datetime NOT NULL COMMENT '计划用药时间',
  `taken_time` datetime NULL DEFAULT NULL COMMENT '实际用药时间',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态(PENDING待服药 TAKEN已服 MISSED漏服)',
  `source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'SELF' COMMENT '记录来源',
  `operator_id` bigint(20) NULL DEFAULT NULL COMMENT '操作人ID',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_medication_id`(`medication_id`) USING BTREE COMMENT '药品索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_scheduled_time`(`scheduled_time`) USING BTREE COMMENT '计划时间索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 28 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用药打卡记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of health_medication_record
-- ----------------------------



























-- ----------------------------
-- Table structure for health_sleep
-- ----------------------------
DROP TABLE IF EXISTS `health_sleep`;
CREATE TABLE `health_sleep`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '睡眠记录ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `sleep_date` date NOT NULL COMMENT '睡眠日期',
  `total_minutes` int(11) NOT NULL COMMENT '总睡眠时长(分钟)',
  `deep_minutes` int(11) NULL DEFAULT 0 COMMENT '深睡时长(分钟)',
  `light_minutes` int(11) NULL DEFAULT 0 COMMENT '浅睡时长(分钟)',
  `quality` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '睡眠质量(EXCELLENT优 GOOD良 FAIR中 POOR差)',
  `source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'SELF' COMMENT '数据来源',
  `operator_id` bigint(20) NULL DEFAULT NULL COMMENT '操作人ID',
  `recorded_at` datetime NOT NULL COMMENT '记录时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_elder_date`(`elder_id`, `sleep_date`) USING BTREE COMMENT '长者日期唯一索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_sleep_date`(`sleep_date`) USING BTREE COMMENT '睡眠日期索引'
) ENGINE = InnoDB AUTO_INCREMENT = 21 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '睡眠记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of health_sleep
-- ----------------------------



















-- ----------------------------
-- Table structure for health_vital_signs
-- ----------------------------
DROP TABLE IF EXISTS `health_vital_signs`;
CREATE TABLE `health_vital_signs`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '体征记录ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '体征类型(BP血压 GLU血糖 HR心率 SPO2血氧 TEMP体温)',
  `value` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '体征值',
  `unit` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '单位',
  `systolic` int(11) NULL DEFAULT NULL COMMENT '收缩压(mmHg)',
  `diastolic` int(11) NULL DEFAULT NULL COMMENT '舒张压(mmHg)',
  `blood_sugar` decimal(4, 1) NULL DEFAULT NULL COMMENT '血糖值(mmol/L)',
  `heart_rate` int(11) NULL DEFAULT NULL COMMENT '心率(次/分)',
  `evaluation` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '评估结果(NORMAL正常 HIGH偏高 LOW偏低)',
  `source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'SELF' COMMENT '数据来源(SELF自测 VOLUNTEER志愿者 DEVICE设备)',
  `operator_id` bigint(20) NULL DEFAULT NULL COMMENT '操作人ID',
  `recorded_at` datetime NOT NULL COMMENT '测量时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_type`(`type`) USING BTREE COMMENT '体征类型索引',
  INDEX `idx_recorded_at`(`recorded_at`) USING BTREE COMMENT '测量时间索引',
  INDEX `idx_elder_type_time`(`elder_id`, `type`, `recorded_at`) USING BTREE COMMENT '长者类型时间复合索引'
) ENGINE = InnoDB AUTO_INCREMENT = 69 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '体征数据表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of health_vital_signs
-- ----------------------------




































































-- ----------------------------
-- Table structure for notification
-- ----------------------------
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `user_id` bigint(20) NOT NULL COMMENT '接收用户ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '通知标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '通知内容',
  `notify_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '通知类型(ACTIVITY活动 ALERT预警 TASK任务 SYSTEM系统)',
  `related_id` bigint(20) NULL DEFAULT NULL COMMENT '关联业务ID',
  `related_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '关联业务类型',
  `priority` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'NORMAL' COMMENT '优先级(NORMAL普通 IMPORTANT重要 URGENT紧急)',
  `is_read` tinyint(4) NULL DEFAULT 0 COMMENT '是否已读(0未读 1已读)',
  `read_at` datetime NULL DEFAULT NULL COMMENT '阅读时间',
  `sender_id` bigint(20) NULL DEFAULT NULL COMMENT '发送人ID',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_user_id`(`user_id`) USING BTREE COMMENT '用户索引',
  INDEX `idx_notify_type`(`notify_type`) USING BTREE COMMENT '通知类型索引',
  INDEX `idx_is_read`(`is_read`) USING BTREE COMMENT '已读状态索引',
  INDEX `idx_created_at`(`created_at`) USING BTREE COMMENT '创建时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统通知表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of notification
-- ----------------------------




-- ----------------------------
-- Table structure for service_evaluation
-- ----------------------------
DROP TABLE IF EXISTS `service_evaluation`;
CREATE TABLE `service_evaluation`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  `task_id` bigint(20) NOT NULL COMMENT '任务ID',
  `assignment_id` bigint(20) NULL DEFAULT NULL COMMENT '指派ID',
  `elder_id` bigint(20) NULL DEFAULT NULL COMMENT '长者ID',
  `evaluator_id` bigint(20) NOT NULL COMMENT '评价人ID',
  `evaluator_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '评价人类型(ELDER长者 FAMILY家属)',
  `rating` tinyint(4) NOT NULL COMMENT '评分(1-5星)',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '评价内容',
  `images` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '评价图片(JSON数组)',
  `is_anonymous` tinyint(4) NULL DEFAULT 0 COMMENT '是否匿名(0否 1是)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_task_id`(`task_id`) USING BTREE COMMENT '任务索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_evaluator_id`(`evaluator_id`) USING BTREE COMMENT '评价人索引'
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '服务评价表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of service_evaluation
-- ----------------------------





-- ----------------------------
-- Table structure for service_task
-- ----------------------------
DROP TABLE IF EXISTS `service_task`;
CREATE TABLE `service_task`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `community_id` bigint(20) NOT NULL COMMENT '所属社区ID',
  `task_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务类型(PUBLIC_WELFARE公益志愿 CHARGE有偿服务)',
  `service_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '服务类型(VISIT探访 COMPANION陪伴 CLEAN清洁 ERRAND代买 ACCOMPANY陪诊 REPAIR维修)',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '任务描述',
  `elder_id` bigint(20) NULL DEFAULT NULL COMMENT '服务对象长者ID',
  `requester_id` bigint(20) NULL DEFAULT NULL COMMENT '需求方ID',
  `requester_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '需求方类型(COMMUNITY社区 FAMILY家属 ELDER本人)',
  `required_start` datetime NULL DEFAULT NULL COMMENT '期望开始时间',
  `required_end` datetime NULL DEFAULT NULL COMMENT '期望结束时间',
  `estimated_hours` decimal(4, 1) NULL DEFAULT NULL COMMENT '预估时长(小时)',
  `actual_hours` decimal(4, 1) NULL DEFAULT NULL COMMENT '实际服务时长',
  `volunteer_num` int(11) NULL DEFAULT 1 COMMENT '需要志愿者人数',
  `location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '服务地点',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '位置纬度',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '位置经度',
  `fee` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '服务费用(有偿服务)',
  `payment_method` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '支付方式',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态(PENDING待接单 IN_PROGRESS进行中 COMPLETED已完成 CANCELLED已取消)',
  `cancel_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '取消原因',
  `audit_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'PASS' COMMENT '审核状态(PASS通过 REJECT拒绝)',
  `task_source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'PUBLIC' COMMENT '任务来源(PUBLIC公开发布 ASSIGNED指派)',
  `emergency_level` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'NORMAL' COMMENT '紧急程度(NORMAL普通 URGENT紧急 EMERGENCY危急)',
  `publisher_id` bigint(20) NULL DEFAULT NULL COMMENT '发布人ID',
  `published_at` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `completed_at` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `payer_id` bigint(20) NULL DEFAULT NULL COMMENT '付款人用户ID',
  `paid_at` datetime NULL DEFAULT NULL COMMENT '付款时间',
  `settled_at` datetime NULL DEFAULT NULL COMMENT '到账确认时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_community_id`(`community_id`) USING BTREE COMMENT '社区索引',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引',
  INDEX `idx_task_type`(`task_type`) USING BTREE COMMENT '任务类型索引',
  INDEX `idx_required_start`(`required_start`) USING BTREE COMMENT '期望开始时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '服务任务表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of service_task
-- ----------------------------

















-- ----------------------------
-- Table structure for sos_record
-- ----------------------------
DROP TABLE IF EXISTS `sos_record`;
CREATE TABLE `sos_record`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '求助ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID(实际操作人)',
  `location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '事发位置描述',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '纬度',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '经度',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '求助描述',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态(PENDING待处理 PROCESSING处理中 RESOLVED已解决)',
  `dispatcher_id` bigint(20) NULL DEFAULT NULL COMMENT '调度人ID',
  `responded_at` datetime NULL DEFAULT NULL COMMENT '响应时间',
  `resolved_at` datetime NULL DEFAULT NULL COMMENT '解决时间',
  `result_desc` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '处理结果说明',
  `anomaly_flag` tinyint(4) NULL DEFAULT 0 COMMENT '异常标记(0正常 1异常)',
  `anomaly_desc` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '异常描述',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引',
  INDEX `idx_created_at`(`created_at`) USING BTREE COMMENT '创建时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'SOS紧急求助表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sos_record
-- ----------------------------










-- ----------------------------
-- Table structure for sys_community
-- ----------------------------
DROP TABLE IF EXISTS `sys_community`;
CREATE TABLE `sys_community`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '社区ID',
  `community_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '社区名称',
  `region_id` bigint(20) NOT NULL COMMENT '所属区域ID',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '详细地址',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '联系电话',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_region_id`(`region_id`) USING BTREE COMMENT '区域索引'
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '社区信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_community
-- ----------------------------






-- ----------------------------
-- Table structure for sys_region
-- ----------------------------
DROP TABLE IF EXISTS `sys_region`;
CREATE TABLE `sys_region`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '区域ID',
  `region_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '区域名称',
  `region_code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '行政区划代码',
  `parent_id` bigint(20) NULL DEFAULT 0 COMMENT '父级区域ID',
  `level` tinyint(4) NOT NULL COMMENT '层级(1省 2市 3区县)',
  `sort_order` int(11) NULL DEFAULT 0 COMMENT '排序号',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_parent_id`(`parent_id`) USING BTREE COMMENT '父级区域索引',
  INDEX `idx_level`(`level`) USING BTREE COMMENT '层级索引',
  INDEX `idx_region_code`(`region_code`) USING BTREE COMMENT '行政区划代码索引'
) ENGINE = InnoDB AUTO_INCREMENT = 410 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '行政区域表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_region
-- ----------------------------
INSERT INTO `sys_region` VALUES (1, '北京市', '110000', 0, 1, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (2, '天津市', '120000', 0, 1, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (3, '河北省', '130000', 0, 1, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (4, '山西省', '140000', 0, 1, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (5, '内蒙古自治区', '150000', 0, 1, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (6, '辽宁省', '210000', 0, 1, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (7, '吉林省', '220000', 0, 1, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (8, '黑龙江省', '230000', 0, 1, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (9, '上海市', '310000', 0, 1, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (10, '江苏省', '320000', 0, 1, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (11, '浙江省', '330000', 0, 1, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (12, '安徽省', '340000', 0, 1, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (13, '福建省', '350000', 0, 1, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (14, '江西省', '360000', 0, 1, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (15, '山东省', '370000', 0, 1, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (16, '河南省', '410000', 0, 1, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (17, '湖北省', '420000', 0, 1, 17, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (18, '湖南省', '430000', 0, 1, 18, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (19, '广东省', '440000', 0, 1, 19, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (20, '广西壮族自治区', '450000', 0, 1, 20, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (21, '海南省', '460000', 0, 1, 21, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (22, '重庆市', '500000', 0, 1, 22, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (23, '四川省', '510000', 0, 1, 23, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (24, '贵州省', '520000', 0, 1, 24, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (25, '云南省', '530000', 0, 1, 25, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (26, '西藏自治区', '540000', 0, 1, 26, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (27, '陕西省', '610000', 0, 1, 27, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (28, '甘肃省', '620000', 0, 1, 28, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (29, '青海省', '630000', 0, 1, 29, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (30, '宁夏回族自治区', '640000', 0, 1, 30, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (31, '新疆维吾尔自治区', '650000', 0, 1, 31, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (32, '台湾省', '710000', 0, 1, 32, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (33, '香港特别行政区', '810000', 0, 1, 33, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (34, '澳门特别行政区', '820000', 0, 1, 34, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (35, '东城区', '110101', 1, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (36, '西城区', '110102', 1, 3, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (37, '朝阳区', '110105', 1, 3, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (38, '海淀区', '110108', 1, 3, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (39, '丰台区', '110106', 1, 3, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (40, '石景山区', '110107', 1, 3, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (41, '通州区', '110112', 1, 3, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (42, '大兴区', '110115', 1, 3, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (43, '和平区', '120101', 2, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (44, '河东区', '120102', 2, 3, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (45, '河西区', '120103', 2, 3, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (46, '南开区', '120104', 2, 3, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (47, '河北区', '120105', 2, 3, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (48, '红桥区', '120106', 2, 3, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (49, '滨海新区', '120116', 2, 3, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (50, '石家庄市', '130100', 3, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (51, '唐山市', '130200', 3, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (52, '秦皇岛市', '130300', 3, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (53, '邯郸市', '130400', 3, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (54, '邢台市', '130500', 3, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (55, '保定市', '130600', 3, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (56, '张家口市', '130700', 3, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (57, '承德市', '130800', 3, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (58, '沧州市', '130900', 3, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (59, '廊坊市', '131000', 3, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (60, '衡水市', '131100', 3, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (61, '太原市', '140100', 4, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (62, '大同市', '140200', 4, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (63, '阳泉市', '140300', 4, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (64, '长治市', '140400', 4, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (65, '晋城市', '140500', 4, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (66, '朔州市', '140600', 4, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (67, '晋中市', '140700', 4, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (68, '运城市', '140800', 4, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (69, '忻州市', '140900', 4, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (70, '临汾市', '141000', 4, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (71, '吕梁市', '141100', 4, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (72, '呼和浩特市', '150100', 5, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (73, '包头市', '150200', 5, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (74, '乌海市', '150300', 5, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (75, '赤峰市', '150400', 5, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (76, '通辽市', '150500', 5, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (77, '鄂尔多斯市', '150600', 5, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (78, '呼伦贝尔市', '150700', 5, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (79, '巴彦淖尔市', '150800', 5, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (80, '乌兰察布市', '150900', 5, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (81, '沈阳市', '210100', 6, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (82, '大连市', '210200', 6, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (83, '鞍山市', '210300', 6, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (84, '抚顺市', '210400', 6, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (85, '本溪市', '210500', 6, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (86, '丹东市', '210600', 6, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (87, '锦州市', '210700', 6, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (88, '营口市', '210800', 6, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (89, '阜新市', '210900', 6, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (90, '辽阳市', '211000', 6, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (91, '盘锦市', '211100', 6, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (92, '铁岭市', '211200', 6, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (93, '朝阳市', '211300', 6, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (94, '葫芦岛市', '211400', 6, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (95, '长春市', '220100', 7, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (96, '吉林市', '220200', 7, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (97, '四平市', '220300', 7, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (98, '辽源市', '220400', 7, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (99, '通化市', '220500', 7, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (100, '白山市', '220600', 7, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (101, '松原市', '220700', 7, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (102, '白城市', '220800', 7, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (103, '哈尔滨市', '230100', 8, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (104, '齐齐哈尔市', '230200', 8, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (105, '鸡西市', '230300', 8, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (106, '鹤岗市', '230400', 8, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (107, '双鸭山市', '230500', 8, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (108, '大庆市', '230600', 8, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (109, '伊春市', '230700', 8, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (110, '佳木斯市', '230800', 8, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (111, '七台河市', '230900', 8, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (112, '牡丹江市', '231000', 8, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (113, '黑河市', '231100', 8, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (114, '绥化市', '231200', 8, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (115, '黄浦区', '310101', 9, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (116, '徐汇区', '310104', 9, 3, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (117, '长宁区', '310105', 9, 3, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (118, '静安区', '310106', 9, 3, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (119, '普陀区', '310107', 9, 3, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (120, '虹口区', '310109', 9, 3, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (121, '杨浦区', '310110', 9, 3, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (122, '浦东新区', '310115', 9, 3, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (123, '闵行区', '310112', 9, 3, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (124, '南京市', '320100', 10, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (125, '无锡市', '320200', 10, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (126, '徐州市', '320300', 10, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (127, '常州市', '320400', 10, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (128, '苏州市', '320500', 10, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (129, '南通市', '320600', 10, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (130, '连云港市', '320700', 10, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (131, '淮安市', '320800', 10, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (132, '盐城市', '320900', 10, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (133, '扬州市', '321000', 10, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (134, '镇江市', '321100', 10, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (135, '泰州市', '321200', 10, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (136, '宿迁市', '321300', 10, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (137, '杭州市', '330100', 11, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (138, '宁波市', '330200', 11, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (139, '温州市', '330300', 11, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (140, '嘉兴市', '330400', 11, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (141, '湖州市', '330500', 11, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (142, '绍兴市', '330600', 11, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (143, '金华市', '330700', 11, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (144, '衢州市', '330800', 11, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (145, '舟山市', '330900', 11, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (146, '台州市', '331000', 11, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (147, '丽水市', '331100', 11, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (148, '合肥市', '340100', 12, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (149, '芜湖市', '340200', 12, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (150, '蚌埠市', '340300', 12, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (151, '淮南市', '340400', 12, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (152, '马鞍山市', '340500', 12, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (153, '淮北市', '340600', 12, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (154, '铜陵市', '340700', 12, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (155, '安庆市', '340800', 12, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (156, '黄山市', '341000', 12, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (157, '滁州市', '341100', 12, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (158, '阜阳市', '341200', 12, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (159, '宿州市', '341300', 12, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (160, '六安市', '341500', 12, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (161, '亳州市', '341600', 12, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (162, '池州市', '341700', 12, 2, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (163, '宣城市', '341800', 12, 2, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (164, '福州市', '350100', 13, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (165, '厦门市', '350200', 13, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (166, '莆田市', '350300', 13, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (167, '三明市', '350400', 13, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (168, '泉州市', '350500', 13, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (169, '漳州市', '350600', 13, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (170, '南平市', '350700', 13, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (171, '龙岩市', '350800', 13, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (172, '宁德市', '350900', 13, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (173, '南昌市', '360100', 14, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (174, '景德镇市', '360200', 14, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (175, '萍乡市', '360300', 14, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (176, '九江市', '360400', 14, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (177, '新余市', '360500', 14, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (178, '鹰潭市', '360600', 14, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (179, '赣州市', '360700', 14, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (180, '吉安市', '360800', 14, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (181, '宜春市', '360900', 14, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (182, '抚州市', '361000', 14, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (183, '上饶市', '361100', 14, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (184, '济南市', '370100', 15, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (185, '青岛市', '370200', 15, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (186, '淄博市', '370300', 15, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (187, '枣庄市', '370400', 15, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (188, '东营市', '370500', 15, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (189, '烟台市', '370600', 15, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (190, '潍坊市', '370700', 15, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (191, '济宁市', '370800', 15, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (192, '泰安市', '370900', 15, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (193, '威海市', '371000', 15, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (194, '日照市', '371100', 15, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (195, '临沂市', '371300', 15, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (196, '德州市', '371400', 15, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (197, '聊城市', '371500', 15, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (198, '滨州市', '371600', 15, 2, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (199, '菏泽市', '371700', 15, 2, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (200, '郑州市', '410100', 16, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (201, '开封市', '410200', 16, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (202, '洛阳市', '410300', 16, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (203, '平顶山市', '410400', 16, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (204, '安阳市', '410500', 16, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (205, '鹤壁市', '410600', 16, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (206, '新乡市', '410700', 16, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (207, '焦作市', '410800', 16, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (208, '濮阳市', '410900', 16, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (209, '许昌市', '411000', 16, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (210, '漯河市', '411100', 16, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (211, '三门峡市', '411200', 16, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (212, '南阳市', '411300', 16, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (213, '商丘市', '411400', 16, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (214, '信阳市', '411500', 16, 2, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (215, '周口市', '411600', 16, 2, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (216, '驻马店市', '411700', 16, 2, 17, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (217, '武汉市', '420100', 17, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (218, '黄石市', '420200', 17, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (219, '十堰市', '420300', 17, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (220, '宜昌市', '420500', 17, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (221, '襄阳市', '420600', 17, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (222, '鄂州市', '420700', 17, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (223, '荆门市', '420800', 17, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (224, '孝感市', '420900', 17, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (225, '荆州市', '421000', 17, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (226, '黄冈市', '421100', 17, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (227, '咸宁市', '421200', 17, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (228, '随州市', '421300', 17, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (229, '恩施土家族苗族自治州', '422800', 17, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (230, '长沙市', '430100', 18, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (231, '株洲市', '430200', 18, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (232, '湘潭市', '430300', 18, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (233, '衡阳市', '430400', 18, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (234, '邵阳市', '430500', 18, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (235, '岳阳市', '430600', 18, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (236, '常德市', '430700', 18, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (237, '张家界市', '430800', 18, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (238, '益阳市', '430900', 18, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (239, '郴州市', '431000', 18, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (240, '永州市', '431100', 18, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (241, '怀化市', '431200', 18, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (242, '娄底市', '431300', 18, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (243, '湘西土家族苗族自治州', '433100', 18, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (244, '广州市', '440100', 19, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (245, '韶关市', '440200', 19, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (246, '深圳市', '440300', 19, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (247, '珠海市', '440400', 19, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (248, '汕头市', '440500', 19, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (249, '佛山市', '440600', 19, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (250, '江门市', '440700', 19, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (251, '湛江市', '440800', 19, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (252, '茂名市', '440900', 19, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (253, '肇庆市', '441200', 19, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (254, '惠州市', '441300', 19, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (255, '梅州市', '441400', 19, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (256, '汕尾市', '441500', 19, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (257, '河源市', '441600', 19, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (258, '阳江市', '441700', 19, 2, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (259, '清远市', '441800', 19, 2, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (260, '东莞市', '441900', 19, 2, 17, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (261, '中山市', '442000', 19, 2, 18, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (262, '潮州市', '445100', 19, 2, 19, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (263, '揭阳市', '445200', 19, 2, 20, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (264, '云浮市', '445300', 19, 2, 21, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (265, '南宁市', '450100', 20, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (266, '柳州市', '450200', 20, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (267, '桂林市', '450300', 20, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (268, '梧州市', '450400', 20, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (269, '北海市', '450500', 20, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (270, '防城港市', '450600', 20, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (271, '钦州市', '450700', 20, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (272, '贵港市', '450800', 20, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (273, '玉林市', '450900', 20, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (274, '百色市', '451000', 20, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (275, '贺州市', '451100', 20, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (276, '河池市', '451200', 20, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (277, '来宾市', '451300', 20, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (278, '崇左市', '451400', 20, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (279, '海口市', '460100', 21, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (280, '三亚市', '460200', 21, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (281, '三沙市', '460300', 21, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (282, '儋州市', '460400', 21, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (283, '渝中区', '500103', 22, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (284, '江北区', '500105', 22, 3, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (285, '沙坪坝区', '500106', 22, 3, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (286, '九龙坡区', '500107', 22, 3, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (287, '南岸区', '500108', 22, 3, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (288, '北碚区', '500109', 22, 3, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (289, '渝北区', '500112', 22, 3, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (290, '巴南区', '500113', 22, 3, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (291, '成都市', '510100', 23, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (292, '自贡市', '510300', 23, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (293, '攀枝花市', '510400', 23, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (294, '泸州市', '510500', 23, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (295, '德阳市', '510600', 23, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (296, '绵阳市', '510700', 23, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (297, '广元市', '510800', 23, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (298, '遂宁市', '510900', 23, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (299, '内江市', '511000', 23, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (300, '乐山市', '511100', 23, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (301, '南充市', '511300', 23, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (302, '眉山市', '511400', 23, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (303, '宜宾市', '511500', 23, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (304, '广安市', '511600', 23, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (305, '达州市', '511700', 23, 2, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (306, '雅安市', '511800', 23, 2, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (307, '巴中市', '511900', 23, 2, 17, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (308, '资阳市', '512000', 23, 2, 18, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (309, '阿坝藏族羌族自治州', '513200', 23, 2, 19, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (310, '甘孜藏族自治州', '513300', 23, 2, 20, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (311, '凉山彝族自治州', '513400', 23, 2, 21, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (312, '贵阳市', '520100', 24, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (313, '六盘水市', '520200', 24, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (314, '遵义市', '520300', 24, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (315, '安顺市', '520400', 24, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (316, '毕节市', '520500', 24, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (317, '铜仁市', '520600', 24, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (318, '黔西南布依族苗族自治州', '522300', 24, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (319, '黔东南苗族侗族自治州', '522600', 24, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (320, '黔南布依族苗族自治州', '522700', 24, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (321, '昆明市', '530100', 25, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (322, '曲靖市', '530300', 25, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (323, '玉溪市', '530400', 25, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (324, '保山市', '530500', 25, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (325, '昭通市', '530600', 25, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (326, '丽江市', '530700', 25, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (327, '普洱市', '530800', 25, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (328, '临沧市', '530900', 25, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (329, '楚雄彝族自治州', '532300', 25, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (330, '红河哈尼族彝族自治州', '532500', 25, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (331, '文山壮族苗族自治州', '532600', 25, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (332, '西双版纳傣族自治州', '532800', 25, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (333, '大理白族自治州', '532900', 25, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (334, '德宏傣族景颇族自治州', '533100', 25, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (335, '怒江傈僳族自治州', '533300', 25, 2, 15, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (336, '迪庆藏族自治州', '533400', 25, 2, 16, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (337, '拉萨市', '540100', 26, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (338, '日喀则市', '540200', 26, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (339, '昌都市', '540300', 26, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (340, '林芝市', '540400', 26, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (341, '山南市', '540500', 26, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (342, '那曲市', '540600', 26, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (343, '西安市', '610100', 27, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (344, '铜川市', '610200', 27, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (345, '宝鸡市', '610300', 27, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (346, '咸阳市', '610400', 27, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (347, '渭南市', '610500', 27, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (348, '延安市', '610600', 27, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (349, '汉中市', '610700', 27, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (350, '榆林市', '610800', 27, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (351, '安康市', '610900', 27, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (352, '商洛市', '611000', 27, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (353, '兰州市', '620100', 28, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (354, '嘉峪关市', '620200', 28, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (355, '金昌市', '620300', 28, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (356, '白银市', '620400', 28, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (357, '天水市', '620500', 28, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (358, '武威市', '620600', 28, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (359, '张掖市', '620700', 28, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (360, '平凉市', '620800', 28, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (361, '酒泉市', '620900', 28, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (362, '庆阳市', '621000', 28, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (363, '定西市', '621100', 28, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (364, '陇南市', '621200', 28, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (365, '临夏回族自治州', '622900', 28, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (366, '甘南藏族自治州', '623000', 28, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (367, '西宁市', '630100', 29, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (368, '海东市', '630200', 29, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (369, '海北藏族自治州', '632200', 29, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (370, '黄南藏族自治州', '632300', 29, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (371, '海南藏族自治州', '632500', 29, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (372, '果洛藏族自治州', '632600', 29, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (373, '玉树藏族自治州', '632700', 29, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (374, '海西蒙古族藏族自治州', '632800', 29, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (375, '银川市', '640100', 30, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (376, '石嘴山市', '640200', 30, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (377, '吴忠市', '640300', 30, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (378, '固原市', '640400', 30, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (379, '中卫市', '640500', 30, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (380, '乌鲁木齐市', '650100', 31, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (381, '克拉玛依市', '650200', 31, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (382, '吐鲁番市', '650400', 31, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (383, '哈密市', '650500', 31, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (384, '昌吉回族自治州', '652300', 31, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (385, '博尔塔拉蒙古自治州', '652700', 31, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (386, '巴音郭楞蒙古自治州', '652800', 31, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (387, '阿克苏地区', '652900', 31, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (388, '克孜勒苏柯尔克孜自治州', '653000', 31, 2, 9, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (389, '喀什地区', '653100', 31, 2, 10, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (390, '和田地区', '653200', 31, 2, 11, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (391, '伊犁哈萨克自治州', '654000', 31, 2, 12, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (392, '塔城地区', '654200', 31, 2, 13, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (393, '阿勒泰地区', '654300', 31, 2, 14, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (394, '台北市', '710100', 32, 2, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (395, '高雄市', '710200', 32, 2, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (396, '台中市', '710300', 32, 2, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (397, '台南市', '710400', 32, 2, 4, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (398, '新北市', '710500', 32, 2, 5, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (399, '基隆市', '710600', 32, 2, 6, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (400, '新竹市', '710700', 32, 2, 7, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (401, '嘉义市', '710800', 32, 2, 8, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (402, '香港岛', '810001', 33, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (403, '九龙', '810002', 33, 3, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (404, '新界', '810003', 33, 3, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (405, '澳门半岛', '820001', 34, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (406, '氹仔岛', '820002', 34, 3, 2, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (407, '路环岛', '820003', 34, 3, 3, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (408, '天河区', '440106', 244, 3, 1, '2026-07-11 14:49:09');
INSERT INTO `sys_region` VALUES (409, '南山区', '440305', 246, 3, 2, '2026-07-11 14:49:09');

-- ----------------------------
-- Table structure for sys_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色名称',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_role_code`(`role_code`) USING BTREE COMMENT '角色编码唯一索引'
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '角色表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_role
-- ----------------------------
INSERT INTO `sys_role` VALUES (1, 'SUPER_ADMIN', '超级管理员', '2026-07-11 14:49:09');
INSERT INTO `sys_role` VALUES (2, 'COMMUNITY_ADMIN', '社区管理员', '2026-07-11 14:49:09');
INSERT INTO `sys_role` VALUES (3, 'ELDER', '长者', '2026-07-11 14:49:09');
INSERT INTO `sys_role` VALUES (4, 'FAMILY', '家属', '2026-07-11 14:49:09');
INSERT INTO `sys_role` VALUES (5, 'VOLUNTEER', '志愿者', '2026-07-11 14:49:09');

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '手机号',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '密码摘要',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '真实姓名',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '头像URL',
  `gender` tinyint(4) NULL DEFAULT 0 COMMENT '性别(0未知 1男 2女)',
  `birthday` date NULL DEFAULT NULL COMMENT '出生日期',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '电子邮箱',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
  `community_id` bigint(20) NULL DEFAULT NULL COMMENT '所属社区ID',
  `new_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '新手机号(换绑用)',
  `phone_audit_status` tinyint(4) NULL DEFAULT 0 COMMENT '换绑审核状态(0无 1待审 2通过 3拒绝)',
  `last_login_at` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_phone`(`phone`) USING BTREE COMMENT '手机号唯一索引',
  INDEX `idx_community_id`(`community_id`) USING BTREE COMMENT '社区索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_user
-- ----------------------------

















-- ----------------------------
-- Table structure for sys_user_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_user_role`(`user_id`, `role_id`) USING BTREE COMMENT '用户角色唯一索引',
  INDEX `idx_role_id`(`role_id`) USING BTREE COMMENT '角色索引'
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户角色关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_user_role
-- ----------------------------

















-- ----------------------------
-- Table structure for task_assignment
-- ----------------------------
DROP TABLE IF EXISTS `task_assignment`;
CREATE TABLE `task_assignment`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '指派ID',
  `task_id` bigint(20) NOT NULL COMMENT '任务ID',
  `volunteer_id` bigint(20) NOT NULL COMMENT '志愿者ID',
  `assign_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '指派方式(GRAB抢单 ASSIGN指派)',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ASSIGNED' COMMENT '状态(ASSIGNED待接 ACCEPTED已接 REJECTED已拒)',
  `reject_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '拒绝原因',
  `accepted_at` datetime NULL DEFAULT NULL COMMENT '接单时间',
  `rejected_at` datetime NULL DEFAULT NULL COMMENT '拒绝时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_task_id`(`task_id`) USING BTREE COMMENT '任务索引',
  INDEX `idx_volunteer_id`(`volunteer_id`) USING BTREE COMMENT '志愿者索引',
  INDEX `idx_status`(`status`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '任务指派表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of task_assignment
-- ----------------------------








-- ----------------------------
-- Table structure for task_service_record
-- ----------------------------
DROP TABLE IF EXISTS `task_service_record`;
CREATE TABLE `task_service_record`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '服务记录ID',
  `assignment_id` bigint(20) NOT NULL COMMENT '指派ID',
  `task_id` bigint(20) NOT NULL COMMENT '任务ID',
  `volunteer_id` bigint(20) NOT NULL COMMENT '志愿者ID',
  `checkin_time` datetime NULL DEFAULT NULL COMMENT '签到时间',
  `checkin_photo` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '签到照片(JSON数组)',
  `checkout_time` datetime NULL DEFAULT NULL COMMENT '签退时间',
  `checkout_photo` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '签退照片(JSON数组)',
  `service_duration` int(11) NULL DEFAULT 0 COMMENT '服务时长(分钟)',
  `anomaly_flag` tinyint(4) NULL DEFAULT 0 COMMENT '异常标记(0正常 1异常)',
  `anomaly_desc` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '异常描述',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_assignment_id`(`assignment_id`) USING BTREE COMMENT '指派索引',
  INDEX `idx_task_id`(`task_id`) USING BTREE COMMENT '任务索引',
  INDEX `idx_volunteer_id`(`volunteer_id`) USING BTREE COMMENT '志愿者索引'
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '上门服务记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of task_service_record
-- ----------------------------






-- ----------------------------
-- Table structure for volunteer_certification
-- ----------------------------
DROP TABLE IF EXISTS `volunteer_certification`;
CREATE TABLE `volunteer_certification`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '证书ID',
  `volunteer_id` bigint(20) NOT NULL COMMENT '志愿者ID',
  `cert_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '证书名称',
  `cert_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '证书图片URL',
  `issue_date` date NULL DEFAULT NULL COMMENT '发证日期',
  `expire_date` date NULL DEFAULT NULL COMMENT '到期日期',
  `status` tinyint(4) NULL DEFAULT 1 COMMENT '状态(0无效 1有效)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_volunteer_id`(`volunteer_id`) USING BTREE COMMENT '志愿者索引'
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '志愿者资质证书表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of volunteer_certification
-- ----------------------------




-- ----------------------------
-- Table structure for volunteer_info
-- ----------------------------
DROP TABLE IF EXISTS `volunteer_info`;
CREATE TABLE `volunteer_info`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '志愿者ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `community_id` bigint(20) NOT NULL COMMENT '所属社区ID',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '真实姓名',
  `id_card` varchar(18) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '身份证号',
  `emergency_contact` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '紧急联系电话',
  `skill_tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '技能标签',
  `payment_qrcode` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '收款码图片URL',
  `payment_qrcode_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '收款码类型(WECHAT/ALIPAY)',
  `auth_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'UNVERIFIED' COMMENT '认证状态(PENDING待审 APPROVED通过 REJECTED拒绝)',
  `auth_comment` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '认证审核意见',
  `total_hours` decimal(8, 1) NULL DEFAULT 0.0 COMMENT '累计服务时长',
  `total_tasks` int(11) NULL DEFAULT 0 COMMENT '累计服务次数',
  `rating` decimal(2, 1) NULL DEFAULT 0.0 COMMENT '综合评分',
  `level` int(11) NULL DEFAULT 1 COMMENT '志愿者等级',
  `auditor_id` bigint(20) NULL DEFAULT NULL COMMENT '审核人ID',
  `audited_at` datetime NULL DEFAULT NULL COMMENT '审核时间',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  UNIQUE INDEX `uk_user_id`(`user_id`) USING BTREE COMMENT '用户唯一索引',
  INDEX `idx_community_id`(`community_id`) USING BTREE COMMENT '社区索引',
  INDEX `idx_auth_status`(`auth_status`) USING BTREE COMMENT '认证状态索引'
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '志愿者信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of volunteer_info
-- ----------------------------




-- ----------------------------
-- Table structure for volunteer_service_hours
-- ----------------------------
DROP TABLE IF EXISTS `volunteer_service_hours`;
CREATE TABLE `volunteer_service_hours`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `volunteer_id` bigint(20) NOT NULL COMMENT '志愿者ID',
  `task_id` bigint(20) NULL DEFAULT NULL COMMENT '关联任务ID',
  `hours` decimal(5, 1) NOT NULL COMMENT '服务时长(小时)',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '时长类型(SERVICE服务 TRAINING培训 OTHER其他)',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注说明',
  `record_date` date NOT NULL COMMENT '记录日期',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_volunteer_id`(`volunteer_id`) USING BTREE COMMENT '志愿者索引',
  INDEX `idx_record_date`(`record_date`) USING BTREE COMMENT '记录日期索引'
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '志愿时长记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of volunteer_service_hours
-- ----------------------------








SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------
-- Table structure for medical_record
-- ----------------------------
DROP TABLE IF EXISTS `medical_record`;
CREATE TABLE `medical_record`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `elder_id` bigint(20) NOT NULL COMMENT '长者ID',
  `user_id` bigint(20) NULL DEFAULT NULL COMMENT '上传人用户ID',
  `record_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'MEDICAL' COMMENT '类型(MEDICAL病历 EXAMINE体检报告 OTHER其他)',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '档案名称',
  `file_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '文件访问路径',
  `original_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '原始文件名',
  `file_size` bigint(20) NULL DEFAULT NULL COMMENT '文件大小(字节)',
  `ocr_status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'NONE' COMMENT 'AI识别状态(NONE未识别 PENDING识别中 DONE已识别)',
  `ocr_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT 'OCR识别文本(AI待接入)',
  `abnormal_items` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '识别异常指标(AI待接入)',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE COMMENT '主键',
  INDEX `idx_elder_id`(`elder_id`) USING BTREE COMMENT '长者索引',
  INDEX `idx_created_at`(`created_at`) USING BTREE COMMENT '创建时间索引'
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '长者病历/体检报告档案表' ROW_FORMAT = Dynamic;
