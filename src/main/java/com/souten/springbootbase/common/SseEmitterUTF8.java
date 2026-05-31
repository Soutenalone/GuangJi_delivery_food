package com.souten.springbootbase.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class SseEmitterUTF8 extends SseEmitter {

    private static final Logger log = LoggerFactory.getLogger(SseEmitterUTF8.class);
    private static final byte[] DATA_PREFIX = "data:".getBytes(StandardCharsets.UTF_8);
    private static final byte[] EVENT_PREFIX = "event:".getBytes(StandardCharsets.UTF_8);
    private static final byte[] NEWLINE = "\n".getBytes(StandardCharsets.UTF_8);
    private static final byte[] DOUBLE_NEWLINE = "\n\n".getBytes(StandardCharsets.UTF_8);

    private OutputStream outputStream;
    private boolean outputStreamInitialized = false;

    public SseEmitterUTF8(Long timeout) {
        super(timeout);
    }

    @Override
    protected void extendResponse(ServerHttpResponse outputMessage) {
        super.extendResponse(outputMessage);
        HttpHeaders headers = outputMessage.getHeaders();
        headers.setContentType(new MediaType("text", "event-stream", StandardCharsets.UTF_8));
        headers.setCacheControl("no-cache, no-store, must-revalidate");
        headers.setPragma("no-cache");
        headers.set("X-Accel-Buffering", "no");
        headers.set("Connection", "keep-alive");
    }

    /**
     * 直接通过 OutputStream 发送 SSE 消息，完全绕过 PrintWriter 的编码问题。
     * 手动将字符串转为 UTF-8 字节写入，确保中文不乱码。
     */
    public void sendUtf8(String eventName, String data) throws IOException {
        if (outputStream == null) {
            log.warn("[SseEmitterUTF8] outputStream 为 null，无法发送");
            return;
        }
        try {
            if (eventName != null && !eventName.isEmpty()) {
                outputStream.write(EVENT_PREFIX);
                outputStream.write(eventName.getBytes(StandardCharsets.UTF_8));
                outputStream.write(NEWLINE);
            }
            // 支持多行 data
            String[] lines = data.split("\n", -1);
            for (String line : lines) {
                outputStream.write(DATA_PREFIX);
                outputStream.write(line.getBytes(StandardCharsets.UTF_8));
                outputStream.write(NEWLINE);
            }
            outputStream.write(NEWLINE);
            outputStream.flush();
        } catch (IOException e) {
            log.warn("[SseEmitterUTF8] sendUtf8 失败: {}", e.getMessage());
            throw e;
        }
    }

    public void sendUtf8Data(String data) throws IOException {
        sendUtf8(null, data);
    }

    public void setOutputStream(OutputStream os) {
        this.outputStream = os;
        this.outputStreamInitialized = true;
        log.info("[SseEmitterUTF8] outputStream 已设置");
    }

    public OutputStream getOutputStream() {
        return outputStream;
    }
}
