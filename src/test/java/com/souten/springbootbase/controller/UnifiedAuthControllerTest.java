package com.souten.springbootbase.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.souten.springbootbase.vo.request.UnifiedLoginVO;
import com.souten.springbootbase.vo.request.UnifiedRegisterVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UnifiedAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unifiedRegister_emptyEmail() throws Exception {
        UnifiedRegisterVO vo = new UnifiedRegisterVO();
        vo.setPassword("123456");
        vo.setEmailCode("123456");

        mockMvc.perform(post("/api/unified/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void unifiedRegister_invalidEmail() throws Exception {
        UnifiedRegisterVO vo = new UnifiedRegisterVO();
        vo.setEmail("invalid-email");
        vo.setPassword("123456");
        vo.setEmailCode("123456");

        mockMvc.perform(post("/api/unified/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void unifiedRegister_emptyPassword() throws Exception {
        UnifiedRegisterVO vo = new UnifiedRegisterVO();
        vo.setEmail("test@example.com");
        vo.setEmailCode("123456");

        mockMvc.perform(post("/api/unified/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void unifiedRegister_emptyEmailCode() throws Exception {
        UnifiedRegisterVO vo = new UnifiedRegisterVO();
        vo.setEmail("test@example.com");
        vo.setPassword("123456");

        mockMvc.perform(post("/api/unified/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void unifiedLogin_emptyEmail() throws Exception {
        UnifiedLoginVO vo = new UnifiedLoginVO();
        vo.setPassword("123456");
        vo.setCaptcha("1234");
        vo.setCaptchaId("test-id");

        mockMvc.perform(post("/api/unified/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void unifiedLogin_emptyPassword() throws Exception {
        UnifiedLoginVO vo = new UnifiedLoginVO();
        vo.setEmail("test@example.com");
        vo.setCaptcha("1234");
        vo.setCaptchaId("test-id");

        mockMvc.perform(post("/api/unified/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }
}
