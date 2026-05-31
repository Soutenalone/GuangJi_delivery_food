package com.souten.springbootbase.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Component
public class EmailCodeSender {

    private static final Logger log = LoggerFactory.getLogger(EmailCodeSender.class);

    @Resource
    private RestTemplate restTemplate;

    private static final String NODE_SEND_URL = "http://103.217.186.170:3000/api/email/send-code";
    private static final String NODE_VERIFY_URL = "http://103.217.186.170:3000/api/email/verify-code";

    public boolean sendCode(String email) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> params = new HashMap<>();
            params.put("email", email);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(params, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(NODE_SEND_URL, request, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object code = response.getBody().get("code");
                if (code != null && code.toString().equals("200")) {
                    log.info("邮箱验证码发送成功: {}", email);
                    return true;
                }
            }
            log.warn("邮箱验证码发送失败: {}", email);
            return false;
        } catch (Exception e) {
            log.error("邮箱验证码发送异常: {}", email, e);
            return false;
        }
    }

    public boolean verifyCode(String email, String code) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> params = new HashMap<>();
            params.put("email", email);
            params.put("code", code);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(params, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(NODE_VERIFY_URL, request, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object respCode = response.getBody().get("code");
                if (respCode != null && respCode.toString().equals("200")) {
                    log.info("邮箱验证码校验成功: {}", email);
                    return true;
                }
            }
            log.warn("邮箱验证码校验失败: {}, code: {}", email, code);
            return false;
        } catch (Exception e) {
            log.error("邮箱验证码校验异常: {}", email, e);
            return false;
        }
    }
}
