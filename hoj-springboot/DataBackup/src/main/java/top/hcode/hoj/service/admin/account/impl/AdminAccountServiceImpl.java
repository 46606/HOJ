package top.hcode.hoj.service.admin.account.impl;

import org.springframework.stereotype.Service;
import top.hcode.hoj.common.exception.StatusAccessDeniedException;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.common.result.ResultStatus;
import top.hcode.hoj.manager.admin.account.AdminAccountManager;
import top.hcode.hoj.manager.oj.AdminLoginAlertManager;
import top.hcode.hoj.pojo.vo.UserInfoVO;
import top.hcode.hoj.service.admin.account.AdminAccountService;
import top.hcode.hoj.pojo.dto.LoginDTO;

import javax.annotation.Resource;

/**
 * @Author: Himit_ZH
 * @Date: 2022/3/9 10:22
 * @Description:
 */

@Service
public class AdminAccountServiceImpl implements AdminAccountService {

    @Resource
    private AdminAccountManager adminAccountManager;

    @Resource
    private AdminLoginAlertManager adminLoginAlertManager;

    @Override
    public CommonResult<UserInfoVO> login(LoginDTO loginDto) {
        try {
            UserInfoVO userInfoVo = adminAccountManager.login(loginDto);
            adminLoginAlertManager.fireIfAdmin(loginDto.getUsername(), "后台登录(/api/admin/login)", "密码正确，登录成功！");
            return CommonResult.successResponse(userInfoVo);
        } catch (StatusFailException e) {
            adminLoginAlertManager.fireIfAdmin(loginDto.getUsername(), "后台登录(/api/admin/login)", "已拒绝：" + e.getMessage());
            return CommonResult.errorResponse(e.getMessage());
        } catch (StatusAccessDeniedException e) {
            adminLoginAlertManager.fireIfAdmin(loginDto.getUsername(), "后台登录(/api/admin/login)", "已拒绝：" + e.getMessage());
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.ACCESS_DENIED);
        }
    }

    @Override
    public CommonResult<Void> logout() {
        adminAccountManager.logout();
        return CommonResult.successResponse("退出登录成功！");
    }
}