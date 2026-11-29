package top.hcode.hoj.utils;

import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.IOException;

/**
 * FlareSolverr（headless Chrome）边车客户端。
 * <p>
 * Codeforces 题面页面自 2025 年起对非浏览器客户端强制 Cloudflare Turnstile 人机挑战
 * （响应头 cf-mitigated: challenge，返回 403），原 RCPC cookie 方案已失效。
 * 部署 FlareSolverr 边车后由它用真实浏览器过挑战并取回渲染完成的 HTML。
 * <p>
 * 配置项（nacos hoj-*.yaml）：
 * <pre>
 * codeforces:
 *   flaresolverr:
 *     url: http://127.0.0.1:8191   # 留空或不配置 = 停用，回退原有直连逻辑
 * </pre>
 */
@Slf4j(topic = "hoj")
@Component
public class FlareSolverrClient {

    private static volatile String endpoint = "";

    @Value("${codeforces.flaresolverr.url:}")
    private String configuredUrl;

    @PostConstruct
    public void init() {
        setEndpoint(configuredUrl);
    }

    public static void setEndpoint(String url) {
        String v = url == null ? "" : url.trim();
        while (v.endsWith("/")) {
            v = v.substring(0, v.length() - 1);
        }
        endpoint = v;
        if (!endpoint.isEmpty()) {
            log.info("FlareSolverr 已启用 -> {}（CF 题面抓取将经由边车）", endpoint);
        }
    }

    public static boolean isEnabled() {
        return !endpoint.isEmpty();
    }

    /**
     * 经由 FlareSolverr 抓取页面 HTML（自动通过 Cloudflare 挑战）。
     *
     * @param targetUrl 目标页面完整 URL
     * @return 渲染完成后的响应体
     */
    public static String fetchHtml(String targetUrl) throws Exception {
        JSONObject body = JSONUtil.createObj()
                .set("cmd", "request.get")
                .set("url", targetUrl)
                .set("maxTimeout", 60000);
        String resp;
        try {
            resp = HttpRequest.post(endpoint + "/v1")
                    .header("Content-Type", "application/json")
                    .body(body.toString())
                    .timeout(90000)
                    .execute()
                    .body();
        } catch (Exception e) {
            throw new IOException("无法连接 FlareSolverr 边车（" + endpoint + "）: " + e.getMessage(), e);
        }
        JSONObject json;
        try {
            json = JSONUtil.parseObj(resp);
        } catch (Exception e) {
            throw new IOException("FlareSolverr 返回内容无法解析: " + cn.hutool.core.util.StrUtil.brief(resp, 200), e);
        }
        if (!"ok".equalsIgnoreCase(json.getStr("status"))) {
            throw new IOException("FlareSolverr 求解失败: " + json.getStr("message"));
        }
        JSONObject solution = json.getJSONObject("solution");
        int code = solution == null ? 0 : solution.getInt("status", 0);
        String html = solution == null ? "" : solution.getStr("response", "");
        if (code != 200 || html.isEmpty()) {
            throw new IOException("FlareSolverr 抓取失败, 目标页 HTTP " + code + ", 目标: " + targetUrl);
        }
        if (html.contains("Just a moment") || html.contains("cf_chl_opt")) {
            throw new IOException("FlareSolverr 未能通过 Cloudflare 挑战（可能需要人工干预或稍后重试）: " + targetUrl);
        }
        return html;
    }
}
