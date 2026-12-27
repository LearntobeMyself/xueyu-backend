package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.userhome.*;
import org.example.xueyu.model.dto.response.userhome.*;
import org.example.xueyu.service.UserHomeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "用户相关接口", description = "用户信息管理功能")
public class UserHomeController {

    @Autowired
    private UserHomeService userHomeService;

    /**
     * 3.0 首页
     */
    @GetMapping("/home")
    @Operation(summary = "首页", description = "普通用户权限，需要携带Token")
    public ApiResult<HomeResponse> getHome() {
        HomeResponse response = userHomeService.getHome();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 3.1 获取用户个人信息
     */
    @GetMapping("/user/info")
    @Operation(summary = "获取用户个人信息", description = "普通用户/管理员权限，需要携带Token")
    public ApiResult<UserInfoResponse> getUserInfo() {
        UserInfoResponse response = userHomeService.getUserInfo();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 3.2 修改用户个人信息
     */
    @PatchMapping("/user/info/update")
    @Operation(summary = "修改用户个人信息", description = "普通用户/管理员权限，需要携带Token")
    public ApiResult<String> updateUserInfo(@Valid @RequestBody UserInfoUpdateRequest request) {
        userHomeService.updateUserInfo(request);
        return ApiResult.success(MessageConstant.INFO_UPDATE_SUCCESS);
    }

    /**
     * 3.3 修改登录密码
     */
    @PostMapping("/user/password/update")
    @Operation(summary = "修改登录密码", description = "普通用户/管理员权限，需要携带Token")
    public ApiResult<String> updatePassword(@Valid @RequestBody UserPasswordUpdateRequest request) {
        userHomeService.updatePassword(request);
        return ApiResult.success(MessageConstant.PASSWORD_UPDATE_SUCCESS);
    }

    /**
     * 3.4 查询信用分明细
     */
    @GetMapping("/user/credit")
    @Operation(summary = "查询信用分明细", description = "普通用户权限，需要携带Token")
    public ApiResult<PageResult<UserCreditResponse>> getCreditList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<UserCreditResponse> response = userHomeService.getCreditList(pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 3.5 设置预约偏好
     */
    @PatchMapping("/user/preference")
    @Operation(summary = "设置预约偏好", description = "普通用户权限，需要携带Token")
    public ApiResult<String> updatePreference(@Valid @RequestBody UserPreferenceRequest request) {
        userHomeService.updatePreference(request);
        return ApiResult.success(MessageConstant.PREFERENCE_UPDATE_SUCCESS);
    }

    /**
     * 3.6 上传头像
     */
    @PostMapping("/user/avatar")
    @Operation(summary = "上传头像", description = "普通用户/管理员权限，multipart/form-data 上传图片文件")
    public ApiResult<java.util.Map<String, String>> updateAvatar(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        String avatarUrl = userHomeService.updateAvatar(file);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, java.util.Map.of("avatarUrl", avatarUrl));
    }
}
