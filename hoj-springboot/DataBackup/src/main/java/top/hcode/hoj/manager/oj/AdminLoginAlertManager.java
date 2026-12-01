package top.hcode.hoj.manager.oj;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import top.hcode.hoj.manager.email.EmailManager;
import top.hcode.hoj.utils.IpUtils;
import top.hcode.hoj.utils.RedisUtils;

import javax.servlet.http.HttpServletRequest;
import java.util.UUID;

/**
 * admin 账号登录尝试告警：
 * 任意针对用户名为 admin 的登录尝试（无论成功失败、来自哪个登录端点），
 * 向 SMTP 配置邮箱发送一封告警邮件；Redis SETNX 保证 24 小时窗口内至多一封。
 * 本组件内一切异常均被吞掉，绝不影响登录主流程。
 */
@Component
@Slf4j(topic = "hoj")
public class AdminLoginAlertManager {

    /** 24h 告警去重锁的 key（EmailManager 发送失败时按 rid 比对后释放，允许下次重试） */
    public static final String ALERT_LOCK_KEY = "hoj:alert:adminLoginOncePerDay";

    /** 去重窗口（秒） */
    public static final int ALERT_WINDOW_SECONDS = 86400;

    /** 触发告警的账号名（不区分大小写） */
    private static final String TARGET_USERNAME = "admin";

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private EmailManager emailManager;

    /**
     * 在请求线程上同步调用：判断是否 admin 尝试 -> SETNX 抢占当日额度 -> 交给异步邮件。
     *
     * @param username 本次登录尝试的用户名
     * @param source   登录入口描述，如 "后台登录端点(/api/admin/login)"
     * @param result   本次尝试结果，如 "已拒绝：用户名或密码错误！" / "密码正确，登录成功"
     */
    public void fireIfAdmin(String username, String source, String result) {
        try {
            if (username == null || !TARGET_USERNAME.equalsIgnoreCase(username.trim())) {
                return;
            }
            String ip = "unknown";
            String ua = "unknown";
            RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
            if (requestAttributes instanceof ServletRequestAttributes) {
                HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
                ip = IpUtils.getUserIpAddr(request);
                if (request.getHeader("User-Agent") != null) {
                    ua = request.getHeader("User-Agent");
                }
            }
            String requestId = UUID.randomUUID().toString();
            // 抢到 SETNX 才告警；Redis 异常时 getLock 返回 false = 宁缺毋滥
            if (!redisUtils.getLock(ALERT_LOCK_KEY, ALERT_WINDOW_SECONDS, requestId)) {
                return;
            }
            emailManager.sendAdminLoginAlert(source, ip, ua, result, requestId);
        } catch (Exception e) {
            log.warn("admin登录告警触发失败(已忽略，不影响登录) --> {}", e.getMessage());
        }
    }
}
