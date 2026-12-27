package org.example.xueyu.common.constant;

/**
 * 系统消息常量类
 * 定义所有业务操作的成功提示消息
 */
public class MessageConstant {

    // ==================== 认证相关 ====================
    public static final String REGISTER_SUCCESS = "注册成功";
    public static final String LOGIN_SUCCESS = "登录成功";
    public static final String LOGOUT_SUCCESS = "登出成功";

    // ==================== 通用操作 ====================
    public static final String OPERATION_SUCCESS = "操作成功";

    // ==================== 用户信息 ====================
    public static final String INFO_UPDATE_SUCCESS = "信息修改成功";
    public static final String PASSWORD_UPDATE_SUCCESS = "密码修改成功";
    public static final String PREFERENCE_UPDATE_SUCCESS = "偏好设置更新成功";

    // ==================== 预约相关 ====================
    public static final String RESERVATION_SUCCESS = "预约成功";
    public static final String RESERVATION_CANCELLED = "预约已取消";
    public static final String CHECK_IN_SUCCESS = "签到成功";
    public static final String CHECK_OUT_SUCCESS = "签退成功";

    // ==================== 待办任务 ====================
    public static final String TODO_CREATE_SUCCESS = "待办任务创建成功";
    public static final String TODO_STATUS_UPDATE_SUCCESS = "任务状态更新成功";
    public static final String TODO_DELETE_SUCCESS = "待办任务删除成功";

    // ==================== 伙伴相关 ====================
    public static final String REQUEST_SENT = "请求已发送";
    public static final String REQUEST_ACCEPTED = "请求已同意";
    public static final String REQUEST_REJECTED = "请求已拒绝";
    public static final String PARTNER_DELETED = "伙伴关系已删除";
    public static final String REMINDER_SENT = "学习提醒已发送";

    // ==================== 番茄钟 ====================
    public static final String POMODORO_SET_SUCCESS = "番茄钟设置成功";
    public static final String POMODORO_CLOSED = "番茄钟已关闭";

    // ==================== 信用分 ====================
    public static final String CREDIT_UPDATE_SUCCESS = "信用分修改成功";

    // ==================== 公告管理 ====================
    public static final String ANNOUNCEMENT_PUBLISH_SUCCESS = "公告发布成功";

    // ==================== 赛季管理 ====================
    public static final String SEASON_UPDATE_SUCCESS = "赛季主题更新成功，用户积分已清空";

    // ==================== 勋章管理 ====================
    public static final String MEDAL_PUBLISH_SUCCESS = "勋章发布成功";

    // 私有构造方法，防止实例化
    private MessageConstant() {
        throw new UnsupportedOperationException("常量类不能实例化");
    }
}