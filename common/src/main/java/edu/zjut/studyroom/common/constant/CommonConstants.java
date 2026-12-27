package edu.zjut.studyroom.common.constant;

/**
 * 各服务共用的常量。
 * 集中管理网关透传的用户身份请求头名称，避免各处写死字符串。
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    /** 网关校验 JWT 后透传的用户 ID 请求头 */
    public static final String HEADER_USER_ID = "X-User-Id";

    /** 网关校验 JWT 后透传的用户角色请求头 */
    public static final String HEADER_USER_ROLE = "X-User-Role";
}
