package com.souten.springbootbase;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@DisplayName("AI 客服流式对话接口测试")
class AiChatStreamTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiI0LVNVUEVSX0FETUlOLWRhc2hib2FyZDp2aWV3LGdvb2RzOmxpc3QsZ29vZHM6YWRkLGdvb2RzOmVkaXQsZ29vZHM6ZGVsZXRlLG9yZGVyOmxpc3Qsb3JkZXI6ZGV0YWlsLG9yZGVyOmFjY2VwdCxvcmRlcjpjYW5jZWwsb3JkZXI6c3RhdHVzLHVzZXI6bGlzdCx1c2VyOmVkaXQsdXNlcjpkZWxldGUscmV2aWV3Omxpc3QscmV2aWV3OnJlcGx5LHJldmlldzpkZWxldGUsc3lzdGVtOmxpc3Qsc3lzdGVtOmFkZCxzeXN0ZW06ZWRpdCxzeXN0ZW06ZGVsZXRlLHN5c3RlbTp0cmVlLG9yZGVyOmVkaXQsYWk6bGlzdCxhaTphZGQsYWk6ZWRpdCxhaTpkZWxldGUiLCJleHAiOjE3ODA0NTA0NjV9.IrXufV1QCFAXhW_INDyGReScApv7euzLntcYk_P-M8g";

    @Test
    @DisplayName("测试 SSE 流式对话 - 优惠活动")
    void testStreamChat() throws Exception {
        mockMvc.perform(get("/api/ai/chat/stream")
                        .param("message", "优惠活动")
                        .header("Token", TOKEN)
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM));
    }

    @Test
    @DisplayName("测试 SSE 流式对话 - 菜品价格查询")
    void testStreamChatPriceQuery() throws Exception {
        mockMvc.perform(get("/api/ai/chat/stream")
                        .param("message", "梅菜扣肉多少钱")
                        .header("Token", TOKEN)
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试 SSE 流式对话 - 退换货")
    void testStreamChatReturnPolicy() throws Exception {
        mockMvc.perform(get("/api/ai/chat/stream")
                        .param("message", "退换货")
                        .header("Token", TOKEN)
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk());
    }
}
