package com.souten.springbootbase.utils;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public class FileUploadValidator {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final long MIN_FILE_SIZE = 1;

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");

    private static final Pattern SAFE_FILENAME_PATTERN = Pattern.compile("^[^\\r\\n\\\\/:*?\"<>|]+\\.(jpg|jpeg|png|gif|webp)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern DANGEROUS_PATTERN = Pattern.compile("\\.(php|jsp|asp|aspx|cgi|py|pl|sh|bat|cmd|exe|dll|so|js|ts|vbs|wsf|hta|scr|pif|msi|com|reg|inf|cpl|ocx|drv|sys)", Pattern.CASE_INSENSITIVE);

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] GIF_SIGNATURE = {0x47, 0x49, 0x46, 0x38};
    private static final byte[] WEBP_SIGNATURE_RIFF = {0x52, 0x49, 0x46, 0x46};
    private static final byte[] WEBP_SIGNATURE_WEBP = {0x57, 0x45, 0x42, 0x50};

    public static void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        String fileName = file.getOriginalFilename();
        validateFileName(fileName);

        String ext = getFileExtension(fileName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("仅支持 " + String.join(", ", ALLOWED_EXTENSIONS) + " 格式");
        }

        long size = file.getSize();
        if (size < MIN_FILE_SIZE) {
            throw new IllegalArgumentException("文件不能为空");
        }
        if (size > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("文件太大，不能超过 5MB");
        }

        validateMagicBytes(file, ext);
    }

    private static void validateFileName(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")
                || fileName.contains("\u0000") || fileName.contains("\r") || fileName.contains("\n")) {
            throw new IllegalArgumentException("非法文件名");
        }
        if (DANGEROUS_PATTERN.matcher(fileName).find()) {
            throw new IllegalArgumentException("文件名包含危险字符，可能存在安全风险");
        }
        if (!SAFE_FILENAME_PATTERN.matcher(fileName).matches()) {
            throw new IllegalArgumentException("文件名包含非法字符（不允许 \\ / : * ? \" < > | 等），且扩展名必须是 jpg/jpeg/png/gif/webp");
        }
    }

    private static String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf(".");
        if (dotIndex <= 0 || dotIndex >= fileName.length() - 1) {
            throw new IllegalArgumentException("文件缺少扩展名");
        }
        return fileName.substring(dotIndex + 1).toLowerCase();
    }

    private static void validateMagicBytes(MultipartFile file, String ext) {
        try (InputStream is = file.getInputStream()) {
            // 使用 PushbackInputStream：读取 magic bytes 校验后推回，
            // 确保后续业务代码调用 file.getInputStream() 仍能拿到完整数据
            byte[] header = new byte[16];
            int read;
            if (is.markSupported()) {
                is.mark(16);
                read = is.read(header);
                is.reset();
            } else {
                // 不支持 mark 时用 PushbackInputStream 包装
                PushbackInputStream pbis = new PushbackInputStream(is, 16);
                read = pbis.read(header);
                if (read > 0) {
                    pbis.unread(header, 0, read);
                }
                // 注意：此处 pbis 包装了 is，关闭 pbis 会关闭 is（try-with-resources 会处理）
                // 但后续 getInputStream() 会返回全新的流，不受影响
            }
            if (read < 8) {
                throw new IllegalArgumentException("文件数据不足，无法验证格式");
            }

            boolean valid = switch (ext) {
                case "png" -> matches(header, PNG_SIGNATURE);
                case "jpg", "jpeg" -> matches(header, JPG_SIGNATURE);
                case "gif" -> matches(header, GIF_SIGNATURE);
                case "webp" -> validateWebP(header);
                default -> false;
            };

            if (!valid) {
                throw new IllegalArgumentException("文件内容与扩展名不匹配，请检查文件");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("文件读取失败");
        }
    }

    private static boolean matches(byte[] header, byte[] signature) {
        for (int i = 0; i < signature.length; i++) {
            if (header[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean validateWebP(byte[] header) {
        if (!matches(header, WEBP_SIGNATURE_RIFF)) {
            return false;
        }
        if (header.length < 12) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (header[8 + i] != WEBP_SIGNATURE_WEBP[i]) {
                return false;
            }
        }
        return true;
    }
}
