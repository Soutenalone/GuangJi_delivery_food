package com.souten.springbootbase.utils;

import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.URL;
import java.util.UUID;

/**
 * Cloudflare R2 图床上传工具类（Worker 代理版）
 * 通过 Cloudflare Worker 代理上传，绕过国内网络屏蔽
 * 数据库直接存储自定义域名直链
 *
 * 目录规范：
 * - 菜品图片 → images/
 * - 用户头像 → user/<userId>/<uuid>.png（每用户独立目录，先删旧再传新）
 */
@Component
public class R2UploadUtil {

    private static final Logger log = LoggerFactory.getLogger(R2UploadUtil.class);

    @Value("${cloudflare.r2.upload-proxy}")
    private String uploadProxy;

    @Value("${cloudflare.r2.custom-domain}")
    private String customDomain;

    @Value("${cloudflare.r2.dish-folder}")
    private String dishFolder;

    @Value("${cloudflare.r2.avatar-folder}")
    private String avatarFolder;

    /**
     * 通用文件上传方法（通过 Worker 代理 PUT）
     *
     * @param fullPath 完整路径（如 "images/abc.png"）
     * @param inputStream 文件输入流
     * @return 可访问的直链 URL
     */
    public String upload(String fullPath, InputStream inputStream) {
        byte[] bytes;
        try {
            bytes = inputStream.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("读取上传文件失败", e);
        }

        String uploadUrl = uploadProxy + "/" + fullPath;
        String host = extractHost(uploadProxy);

        InetAddress bestAddr = resolveBestAddress(host);
        if (bestAddr == null) {
            throw new RuntimeException("R2 上传失败(Worker): 所有 IP 均不可达 — " + uploadUrl);
        }
        log.info("R2 Worker IP 可用: {}", bestAddr.getHostAddress());

        // 使用可用 IP 建立 Socket，但 SSL 握手时用域名（正确设置 SNI）
        try {
            javax.net.ssl.SSLContext sslContext = javax.net.ssl.SSLContext.getDefault();
            javax.net.ssl.SSLSocketFactory factory = sslContext.getSocketFactory();
            // 连接到可用 IP
            java.net.Socket tcpSocket = new java.net.Socket();
            tcpSocket.connect(new java.net.InetSocketAddress(bestAddr, 443), 5000);
            // 用域名包装 SSL（SNI 会自动使用域名）
            javax.net.ssl.SSLSocket sslSocket = (javax.net.ssl.SSLSocket) factory.createSocket(tcpSocket, host, 443, true);
            sslSocket.startHandshake();

            // 手动构造 HTTP PUT 请求
            String path = "/" + fullPath;
            StringBuilder request = new StringBuilder();
            request.append("PUT ").append(path).append(" HTTP/1.1\r\n");
            request.append("Host: ").append(host).append("\r\n");
            request.append("Content-Type: ").append(guessContentTypeByPath(fullPath)).append("\r\n");
            request.append("Content-Length: ").append(bytes.length).append("\r\n");
            request.append("Connection: close\r\n");
            request.append("\r\n");

            sslSocket.getOutputStream().write(request.toString().getBytes("UTF-8"));
            sslSocket.getOutputStream().write(bytes);
            sslSocket.getOutputStream().flush();

            // 读取响应
            java.io.InputStream is = sslSocket.getInputStream();
            StringBuilder response = new StringBuilder();
            byte[] buf = new byte[4096];
            int len;
            while ((len = is.read(buf)) != -1) {
                response.append(new String(buf, 0, len, "UTF-8"));
            }
            sslSocket.close();

            String responseStr = response.toString();
            // 解析 HTTP 状态码
            int statusEnd = responseStr.indexOf("\r\n");
            String statusLine = responseStr.substring(0, statusEnd);
            int statusCode = Integer.parseInt(statusLine.split(" ")[1]);

            if (statusCode >= 200 && statusCode < 300) {
                String imageUrl = customDomain + "/" + fullPath;
                log.info("图片上传成功(R2/Worker): url={} via {} HTTP {}", imageUrl, bestAddr.getHostAddress(), statusCode);
                return imageUrl;
            }
            throw new RuntimeException("R2 上传失败(Worker): HTTP " + statusCode + " — " + responseStr);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("R2 上传失败(Worker) via " + bestAddr.getHostAddress() + ": " + e.getMessage(), e);
        }
    }

    private String extractHost(String url) {
        try {
            return new URL(url).getHost();
        } catch (Exception e) {
            throw new RuntimeException("解析上传代理 URL 失败: " + url, e);
        }
    }

    /**
     * 菜品图片专用上传，自动归类 images/ 目录
     */
    public String uploadDishImage(String fileName, InputStream inputStream) {
        String fullPath = dishFolder + "/" + fileName;
        return upload(fullPath, inputStream);
    }

    /**
     * 删除 R2 存储文件，失败静默处理（不抛异常、不阻塞业务流程）
     */
    public void deleteFile(String fullPath) {
        try {
            String delUrl = uploadProxy + "/" + fullPath;
            String host = extractHost(uploadProxy);
            InetAddress bestAddr = resolveBestAddress(host);
            if (bestAddr == null) {
                log.warn("R2 删除跳过: 无可用 IP — {}", host);
                return;
            }
            String ipUrl = delUrl.replace(host, bestAddr.getHostAddress());
            HttpResponse response = HttpUtil.createRequest(Method.DELETE, ipUrl)
                    .header("Host", host)
                    .setConnectionTimeout(5000)
                    .setReadTimeout(15000)
                    .execute();
            if (response.isOk()) {
                log.info("R2 图片删除成功: key={}", fullPath);
            } else {
                log.warn("R2 图片删除失败: key={}, status={}", fullPath, response.getStatus());
            }
        } catch (Exception e) {
            log.warn("R2 图片删除失败(静默跳过): key={}, error={}", fullPath, e.getMessage());
        }
    }

    /**
     * 解析域名所有 IP，返回第一个 TCP 可达的地址
     */
    private InetAddress resolveBestAddress(String host) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress addr : addresses) {
                try (java.net.Socket s = new java.net.Socket()) {
                    s.connect(new java.net.InetSocketAddress(addr, 443), 3000);
                    s.close();
                    return addr;
                } catch (Exception e) {
                    log.warn("IP 不可达: {} — {}", addr.getHostAddress(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("DNS 解析失败: {}", host);
        }
        return null;
    }

    /**
     * 用户头像专属上传：先传新头像，成功后再删旧头像
     * 头像路径：user/<userId>/<uuid>.png，每个用户独立目录，避免冲突
     *
     * @param userId 用户 ID
     * @param oldAvatarUrl 旧头像完整 URL（如 https://img.5525594.xyz/user/1/xxx.png），可为 null
     * @param inputStream 新头像文件流
     * @return 新头像 URL
     */
    public String uploadUserAvatar(Long userId, String oldAvatarUrl, InputStream inputStream) {
        String avatarPath = avatarFolder + "/" + userId + "/" + UUID.randomUUID().toString().replace("-", "") + ".png";
        // 先上传新头像，成功后再删除旧头像，避免上传失败导致旧头像丢失
        String newUrl = upload(avatarPath, inputStream);
        if (oldAvatarUrl != null && !oldAvatarUrl.isEmpty()) {
            String oldPath = extractPathFromUrl(oldAvatarUrl);
            if (oldPath != null && !oldPath.isEmpty()) {
                deleteFile(oldPath);
            }
        }
        return newUrl;
    }

    /**
     * 从完整 URL 中提取路径部分（如 https://img.5525594.xyz/user/1/xxx.png → user/1/xxx.png）
     * 使用 URL 解析而非字符串 replace，避免域名变更或双斜杠等问题
     */
    private String extractPathFromUrl(String urlStr) {
        try {
            URL url = new URL(urlStr);
            String path = url.getPath();
            if (path.startsWith("/")) {
                path = path.substring(1);
            }
            return path;
        } catch (Exception e) {
            log.warn("解析旧头像 URL 失败: url={}", urlStr);
            return null;
        }
    }

    private String guessContentTypeByPath(String path) {
        if (path == null) return "application/octet-stream";
        String lower = path.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }
}
