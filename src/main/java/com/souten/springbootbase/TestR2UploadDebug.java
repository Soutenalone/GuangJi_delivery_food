package com.souten.springbootbase;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * R2 上传调试测试 — 模拟后端 ImageUploadService 的完整上传链路
 * 运行方式: mvn spring-boot:run 后调用此类的 main 方法
 * 或直接运行 main 方法（不依赖 Spring 容器）
 */
public class TestR2UploadDebug {

    // 与 application.yaml 中相同的配置
    static final String UPLOAD_PROXY = "https://upload.5525594.xyz";
    static final String CUSTOM_DOMAIN = "https://img.5525594.xyz";

    public static void main(String[] args) throws Exception {
        System.out.println("=== R2 上传链路调试 ===\n");

        // 1. 构造一个与 FileUploadValidator 校验后完全相同的场景
        // 模拟 MultipartFile 的字节内容（最小有效 PNG）
        byte[] pngBytes = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x02, 0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE,
            0x00, 0x00, 0x00, 0x0C, 0x49, 0x44, 0x41, 0x54,
            0x08, (byte) 0xD7, 0x63, (byte) 0xF8, (byte) 0xCF, (byte) 0xC0, 0x00, 0x00, 0x00, 0x02, 0x00, 0x01, (byte) 0xE2, 0x21, (byte) 0xBC, 0x33,
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, (byte) 0xAE, 0x42, 0x60, (byte) 0x82
        };
        System.out.println("[1] 原始 PNG 字节数: " + pngBytes.length);

        // 2. 模拟 FileUploadValidator.validateMagicBytes 的读取行为
        // 它读取 16 字节做校验，然后关闭流
        byte[] header = new byte[16];
        int read;
        try (InputStream is = new ByteArrayInputStream(pngBytes)) {
            read = is.read(header);
            System.out.println("[2] validateMagicBytes 读取字节数: " + read);
            System.out.println("    header 内容: " + bytesToHex(header, read));
            // 流关闭（try-with-resources）
        }

        // 3. 模拟 ImageUploadService.uploadImage 中再次调用 file.getInputStream()
        // 如果是 ByteArrayInputStream，reset() 后可以重新读取
        // 如果是磁盘上的 FileInputStream，会得到新流
        System.out.println("\n[3] 模拟 ImageUploadService 再次获取流并上传...");

        // 场景 A: 流在内存中（ByteArrayInputStream 支持 reset）
        ByteArrayInputStream bais = new ByteArrayInputStream(pngBytes);
        bais.mark(0); // 标记起始位置
        bais.read(new byte[16]); // 模拟 validator 读取
        bais.reset(); // 重置到开头
        byte[] bytesFromMemory = bais.readAllBytes();
        System.out.println("    场景A (ByteArrayInputStream+reset): 读取到 " + bytesFromMemory.length + " 字节");

        // 场景 B: 流不在内存中（模拟文件被写到磁盘，FileInputStream 不支持 reset）
        // 这种情况下每次 getInputStream() 返回新流
        java.io.File tempFile = java.io.File.createTempFile("upload-test", ".png");
        tempFile.deleteOnExit();
        java.io.FileOutputStream fos = new java.io.FileOutputStream(tempFile);
        fos.write(pngBytes);
        fos.close();

        // 模拟 validator 读取后关闭
        java.io.FileInputStream fis1 = new java.io.FileInputStream(tempFile);
        fis1.read(new byte[16]);
        fis1.close(); // validator 关闭流

        // 模拟 uploadImage 再次获取流
        java.io.FileInputStream fis2 = new java.io.FileInputStream(tempFile);
        byte[] bytesFromDisk = fis2.readAllBytes();
        fis2.close();
        System.out.println("    场景B (FileInputStream 重新打开): 读取到 " + bytesFromDisk.length + " 字节");

        // 4. 实际用 R2UploadUtil 的方式上传（通过 hutool）
        System.out.println("\n[4] 用 hutool PUT 上传测试...");
        String fullPath = "images/java-debug-" + System.currentTimeMillis() + ".png";
        String uploadUrl = UPLOAD_PROXY + "/" + fullPath;
        System.out.println("    uploadUrl: " + uploadUrl);

        // 直接用 hutool 发送（与 R2UploadUtil.upload 完全相同的逻辑）
        cn.hutool.http.HttpResponse response = cn.hutool.http.HttpUtil.createRequest(
                cn.hutool.http.Method.PUT, uploadUrl)
            .header("Content-Type", "image/png")
            .header("Content-Length", String.valueOf(pngBytes.length))
            .body(pngBytes)
            .execute();

        System.out.println("    HTTP 状态: " + response.getStatus());
        System.out.println("    响应体: " + response.body());

        if (response.isOk()) {
            String imageUrl = CUSTOM_DOMAIN + "/" + fullPath;
            System.out.println("\n[5] 上传成功！访问地址: " + imageUrl);

            // 5. GET 验证
            cn.hutool.http.HttpResponse getResp = cn.hutool.http.HttpUtil.createGet(imageUrl)
                .setConnectionTimeout(15000)
                .setReadTimeout(15000)
                .execute();
            System.out.println("    GET 验证: HTTP " + getResp.getStatus() + ", 大小=" + getResp.bodyBytes().length + " 字节");
        } else {
            System.out.println("\n[5] 上传失败！");
        }
    }

    static String bytesToHex(byte[] bytes, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len && i < bytes.length; i++) {
            sb.append(String.format("%02X ", bytes[i]));
        }
        return sb.toString().trim();
    }
}
