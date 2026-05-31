package com.souten.springbootbase.utils;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 上传链路集成测试 — 模拟 Controller 的完整调用链
 * 验证 FileUploadValidator → ImageUploadService → R2UploadUtil 每一步的数据流
 */
class UploadChainIntegrationTest {

    /**
     * 核心测试：模拟完整上传链路
     * Controller 调用: validateImage(file) → uploadImage(file) → uploadDishImage(fileName, file.getInputStream())
     */
    @Test
    void fullUploadChain_validatorThenUpload_imageDataIntact() throws IOException {
        // 构造一个合法的 PNG（比 magic bytes 大得多，确保能检测到差异）
        byte[] originalPng = createTestPng();
        System.out.println("原始 PNG 大小: " + originalPng.length + " 字节");

        MultipartFile file = new MockMultipartFile("file", "test.png", "image/png", originalPng);

        // Step 1: FileUploadValidator.validateImage（会读取 magic bytes）
        FileUploadValidator.validateImage(file);
        System.out.println("validateImage 通过");

        // Step 2: 模拟 ImageUploadService.uploadImage 中再次 getInputStream()
        // 重点：这里拿到的流必须包含完整数据
        byte[] bytesForUpload;
        try (InputStream is = file.getInputStream()) {
            bytesForUpload = is.readAllBytes();
        }
        System.out.println("uploadImage 获取到的流大小: " + bytesForUpload.length + " 字节");

        // 关键断言：流数据必须完整
        assertEquals(originalPng.length, bytesForUpload.length,
            "validateImage 之后，uploadImage 获取到的流大小必须与原始文件一致");
        assertArrayEquals(originalPng, bytesForUpload,
            "validateImage 之后，uploadImage 获取到的流内容必须与原始文件一致");
    }

    /**
     * 模拟文件被写到磁盘的场景（file-size-threshold=0 时的行为）
     * 此时 getInputStream() 返回的是磁盘文件的新 FileInputStream
     */
    @Test
    void diskBufferedUpload_validatorThenUpload_imageDataIntact() throws IOException {
        byte[] originalPng = createTestPng();

        // 模拟 Spring 将文件写到磁盘的行为
        java.io.File tempFile = java.io.File.createTempFile("upload-sim", ".png");
        tempFile.deleteOnExit();
        java.io.FileOutputStream fos = new java.io.FileOutputStream(tempFile);
        fos.write(originalPng);
        fos.close();

        // 模拟 validator 从磁盘读取 magic bytes
        try (java.io.FileInputStream fis = new java.io.FileInputStream(tempFile)) {
            byte[] header = new byte[16];
            int read = fis.read(header);
            // 校验 magic bytes（简化）
            assertEquals((byte) 0x89, header[0]);
            assertEquals(0x50, header[1] & 0xFF);
            System.out.println("磁盘模式 validator 读取 " + read + " 字节 magic bytes");
        }

        // 模拟 uploadImage 再次从磁盘读取完整文件
        byte[] bytesForUpload;
        try (java.io.FileInputStream fis = new java.io.FileInputStream(tempFile)) {
            bytesForUpload = fis.readAllBytes();
        }
        System.out.println("磁盘模式 uploadImage 读取 " + bytesForUpload.length + " 字节");

        assertEquals(originalPng.length, bytesForUpload.length,
            "磁盘模式下 uploadImage 应该能读取完整文件");
        assertArrayEquals(originalPng, bytesForUpload,
            "磁盘模式下 uploadImage 内容应该完整");
    }

    /**
     * 测试 R2UploadUtil.upload() 的核心逻辑
     * 验证 inputStream.readAllBytes() 能正确读取
     */
    @Test
    void r2UploadUtil_logic_simulation() throws IOException {
        byte[] originalPng = createTestPng();

        // 模拟 file.getInputStream() 返回 ByteArrayInputStream
        InputStream inputStream = new ByteArrayInputStream(originalPng);

        // 模拟 R2UploadUtil.upload() 的逻辑
        byte[] bytes;
        try {
            bytes = inputStream.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("读取上传文件失败", e);
        }

        System.out.println("R2UploadUtil 逻辑: 读取到 " + bytes.length + " 字节");
        assertEquals(originalPng.length, bytes.length,
            "R2UploadUtil 应该读取到完整数据");
    }

    /**
     * 构造一个真实的测试 PNG 文件（1x1 红色像素）
     */
    private byte[] createTestPng() {
        return new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,  // PNG signature
            0x00, 0x00, 0x00, 0x0D,  // IHDR length
            0x49, 0x48, 0x44, 0x52,  // IHDR
            0x00, 0x00, 0x00, 0x01,  // width: 1
            0x00, 0x00, 0x00, 0x01,  // height: 1
            0x08, 0x02,              // bit depth: 8, color type: 2 (RGB)
            0x00, 0x00, 0x00,        // compression, filter, interlace
            (byte) 0x90, 0x77, 0x53, (byte) 0xDE,  // IHDR CRC
            0x00, 0x00, 0x00, 0x0C,  // IDAT length
            0x49, 0x44, 0x41, 0x54,  // IDAT
            0x08, (byte) 0xD7, 0x63, (byte) 0xF8, (byte) 0xCF, (byte) 0xC0, 0x00, 0x00, 0x00, 0x02, 0x00, 0x01, (byte) 0xE2, 0x21, (byte) 0xBC, 0x33,
            0x00, 0x00, 0x00, 0x00,  // IEND length
            0x49, 0x45, 0x4E, 0x44,  // IEND
            (byte) 0xAE, 0x42, 0x60, (byte) 0x82  // IEND CRC
        };
    }
}
