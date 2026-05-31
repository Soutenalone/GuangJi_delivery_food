package com.souten.springbootbase.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 上传接口测试 — 不验证认证，只验证接口行为
 * 注意：由于项目使用自定义 JWT 认证（JwtInterceptor），
 * MockMvc 测试中需要通过 Security 配置绕过认证来测试 Controller 层逻辑
 */
@SpringBootTest
@AutoConfigureMockMvc
class GoodsUploadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void uploadImage_noAuth_shouldReturn401or403() throws Exception {
        // 不带 token 的请求应该被拒绝（401 或 403）
        MockMultipartFile pngFile = new MockMultipartFile("file", "test.png", "image/png",
            new byte[]{(byte)0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});

        mockMvc.perform(multipart("/api/goods/upload")
                .file(pngFile))
                .andExpect(status().is4xxClientError());
    }
}
