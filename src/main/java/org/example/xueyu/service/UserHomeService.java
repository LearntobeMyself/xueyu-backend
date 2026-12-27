package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.userhome.*;
import org.example.xueyu.model.dto.response.userhome.*;
import org.springframework.web.multipart.MultipartFile;

public interface UserHomeService {

    /**
     * 3.0 首页
     */
    HomeResponse getHome();

    /**
     * 3.1 获取用户个人信息
     */
    UserInfoResponse getUserInfo();

    /**
     * 3.2 修改用户个人信息
     */
    void updateUserInfo(UserInfoUpdateRequest request);

    /**
     * 3.6 上传头像
     */
    String updateAvatar(MultipartFile file);

    /**
     * 3.3 修改登录密码
     */
    void updatePassword(UserPasswordUpdateRequest request);

    /**
     * 3.4 查询信用分明细
     */
    PageResult<UserCreditResponse> getCreditList(Integer pageNum, Integer pageSize);

    /**
     * 3.5 设置预约偏好
     */
    void updatePreference(UserPreferenceRequest request);
}
