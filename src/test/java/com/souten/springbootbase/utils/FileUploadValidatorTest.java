package com.souten.springbootbase.utils;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FileUploadValidator 测试 — 验证校验后流仍然可读
 */
class FileUploadValidatorTest {

    /**
     * 核心测试：validateImage 之后，MultipartFile.getInputStream() 必须仍然能读到完整数据
     * 这是上传链路的关键：validator 不能消耗流
     */
    @Test
    void validateImage_thenGetInputStream_shouldStillContainFullData() throws IOException {
        // 构造一个合法的 PNG 文件（最小有效 PNG：1x1 像素）
        byte[] pngBytes = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x02, 0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE,
            0x00, 0x00, 0x00, 0x0C, 0x49, 0x44, 0x41, 0x54,
            0x08, (byte) 0xD7, 0x63, (byte) 0xF8, (byte) 0xCF, (byte) 0xC0, 0x00, 0x00, 0x00, 0x02, 0x00, 0x01, (byte) 0xE2, 0x21, (byte) 0xBC, 0x33,
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, (byte) 0xAE, 0x42, 0x60, (byte) 0x82
        };

        MultipartFile file = new MockMultipartFile("file", "test.png", "image/png", pngBytes);

        // 先执行校验（这会读取 magic bytes）
        assertDoesNotThrow(() -> FileUploadValidator.validateImage(file));

        // 校验后，getInputStream() 必须仍然能读到完整数据
        try (InputStream is = file.getInputStream()) {
            byte[] remaining = is.readAllBytes();
            assertEquals(pngBytes.length, remaining.length,
                "validateImage 之后流应该仍然包含完整数据，但长度不匹配");
            // 验证内容一致
            for (int i = 0; i < pngBytes.length; i++) {
                assertEquals(pngBytes[i], remaining[i], "第 " + i + " 个字节不一致");
            }
        }
    }

    @Test
    void validateImage_validJpg_thenStreamReadable() throws IOException {
        // 构造一个合法的 JPEG 头
        byte[] jpgBytes = new byte[1000];
        jpgBytes[0] = (byte) 0xFF;
        jpgBytes[1] = (byte) 0xD8;
        jpgBytes[2] = (byte) 0xFF;
        jpgBytes[3] = (byte) 0xE0;
        // 填充其余数据
        for (int i = 4; i < 1000; i++) {
            jpgBytes[i] = (byte) (i % 256);
        }

        MultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", jpgBytes);

        assertDoesNotThrow(() -> FileUploadValidator.validateImage(file));

        try (InputStream is = file.getInputStream()) {
            byte[] remaining = is.readAllBytes();
            assertEquals(jpgBytes.length, remaining.length,
                "validateImage 后 JPEG 流应该完整可读");
        }
    }

    @Test
    void validateImage_validGif_thenStreamReadable() throws IOException {
        byte[] gifBytes = new byte[500];
        gifBytes[0] = 0x47; // G
        gifBytes[1] = 0x49; // I
        gifBytes[2] = 0x46; // F
        gifBytes[3] = 0x38; // 8

        MultipartFile file = new MockMultipartFile("file", "anim.gif", "image/gif", gifBytes);

        assertDoesNotThrow(() -> FileUploadValidator.validateImage(file));

        try (InputStream is = file.getInputStream()) {
            byte[] remaining = is.readAllBytes();
            assertEquals(gifBytes.length, remaining.length,
                "validateImage 后 GIF 流应该完整可读");
        }
    }

    @Test
    void validateImage_validWebp_thenStreamReadable() throws IOException {
        byte[] webpBytes = new byte[500];
        // RIFF
        webpBytes[0] = 0x52;
        webpBytes[1] = 0x49;
        webpBytes[2] = 0x46;
        webpBytes[3] = 0x46;
        // file size at 4-7 (skip)
        // WEBP at 8-11
        webpBytes[8] = 0x57;
        webpBytes[9] = 0x45;
        webpBytes[10] = 0x42;
        webpBytes[11] = 0x50;

        MultipartFile file = new MockMultipartFile("file", "img.webp", "image/webp", webpBytes);

        assertDoesNotThrow(() -> FileUploadValidator.validateImage(file));

        try (InputStream is = file.getInputStream()) {
            byte[] remaining = is.readAllBytes();
            assertEquals(webpBytes.length, remaining.length,
                "validateImage 后 WebP 流应该完整可读");
        }
    }

    // ===== 以下为原有校验逻辑的正确性测试 =====

    @Test
    void validateImage_nullFile_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> FileUploadValidator.validateImage(null));
    }

    @Test
    void validateImage_emptyFile_shouldThrow() {
        MultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> FileUploadValidator.validateImage(file));
    }

    @Test
    void validateImage_invalidExtension_shouldThrow() {
        byte[] data = {0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08};
        MultipartFile file = new MockMultipartFile("file", "test.bmp", "image/bmp", data);
        // bmp 不在 SAFE_FILENAME_PATTERN 允许的扩展名中，会报文件名非法
        assertThrows(IllegalArgumentException.class,
            () -> FileUploadValidator.validateImage(file));
    }

    @Test
    void validateImage_fakePngExtension_shouldThrow() {
        // 扩展名是 png，但实际是 JPEG 头（至少 8 字节才能走到 magic bytes 校验）
        byte[] fakePng = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46,
            0x49, 0x46, 0x00, 0x01, 0x01, 0x00, 0x00, 0x01
        };
        MultipartFile file = new MockMultipartFile("file", "fake.png", "image/png", fakePng);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> FileUploadValidator.validateImage(file));
        assertTrue(ex.getMessage().contains("不匹配"),
            "应该报文件内容与扩展名不匹配，实际消息: " + ex.getMessage());
    }

    @Test
    void validateImage_oversized_shouldThrow() {
        // 构造超过 5MB 的 "PNG"
        byte[] oversize = new byte[6 * 1024 * 1024]; // 6MB
        oversize[0] = (byte) 0x89;
        oversize[1] = 0x50;
        oversize[2] = 0x4E;
        oversize[3] = 0x47;
        MultipartFile file = new MockMultipartFile("file", "big.png", "image/png", oversize);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> FileUploadValidator.validateImage(file));
        assertTrue(ex.getMessage().contains("不能超过 5MB"));
    }
}
