package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.Captcha;
import com.souten.springbootbase.mapper.CaptchaMapper;
import com.souten.springbootbase.utils.RedisUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.imageio.ImageIO;
import java.util.concurrent.TimeUnit;

@Service
public class CaptchaService {

    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int CODE_LENGTH = 4;
    private static final long EXPIRE_SECONDS = 120;
    private static final String REDIS_KEY_PREFIX = "captcha:";

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private CaptchaMapper captchaMapper;

    /**
     * 生成验证码，存两份：MySQL + Redis
     */
    public Map<String, String> generateCaptcha() {
        Map<String, String> result = new HashMap<>();
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        String code = randomCode(CODE_LENGTH);

        // 生成图片
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        Random rand = new Random();

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(new Color(200, 200, 200));
        for (int i = 0; i < 5; i++) {
            g.drawLine(rand.nextInt(WIDTH), rand.nextInt(HEIGHT), rand.nextInt(WIDTH), rand.nextInt(HEIGHT));
        }

        g.setFont(new Font("Arial", Font.BOLD, 22));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (int i = 0; i < code.length(); i++) {
            g.setColor(new Color(20 + rand.nextInt(100), 20 + rand.nextInt(100), 20 + rand.nextInt(100)));
            int x = 18 + i * 24 + rand.nextInt(6) - 3;
            int y = 28 + rand.nextInt(6) - 3;
            double angle = (rand.nextDouble() - 0.5) * 0.4;
            g.rotate(angle, x, y);
            g.drawString(String.valueOf(code.charAt(i)), x, y);
            g.rotate(-angle, x, y);
        }

        for (int i = 0; i < 30; i++) {
            g.setColor(new Color(150 + rand.nextInt(100), 150 + rand.nextInt(100), 150 + rand.nextInt(100)));
            g.fillOval(rand.nextInt(WIDTH), rand.nextInt(HEIGHT), 2, 2);
        }
        g.dispose();

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            String base64 = "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
            result.put("captchaId", captchaId);
            result.put("captchaImg", base64);

            // 存 PostgreSQL
            Captcha captcha = new Captcha();
            captcha.setCaptchaId(captchaId);
            captcha.setCode(code.toLowerCase());
            captcha.setExpireTime(LocalDateTime.now().plusSeconds(EXPIRE_SECONDS));
            captcha.setStatus(1);
            try {
                captchaMapper.insert(captcha);
            } catch (Exception e) {
                log.error("验证码存入数据库失败: captchaId={}", captchaId, e);
            }

            // 存 Redis
            redisUtil.set(REDIS_KEY_PREFIX + captchaId, code.toLowerCase(), EXPIRE_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("验证码生成失败", e);
        }

        return result;
    }

    /**
     * 校验验证码：先查 Redis，Redis 没有再查 MySQL
     */
    public boolean validate(String captchaId, String code) {
        if (captchaId == null || code == null || code.trim().isEmpty()) return false;
        try {
            String inputCode = code.trim().toLowerCase();

            // 1. 先查 Redis
            Object redisVal = redisUtil.get(REDIS_KEY_PREFIX + captchaId);
            if (redisVal != null) {
                redisUtil.delete(REDIS_KEY_PREFIX + captchaId);
                boolean match = redisVal.toString().equalsIgnoreCase(inputCode);
                if (match) {
                    captchaMapper.delete(new LambdaQueryWrapper<Captcha>().eq(Captcha::getCaptchaId, captchaId));
                    return true;
                }
                return false;
            }

            // 2. Redis 没有，查 PostgreSQL
            Captcha captcha = captchaMapper.selectOne(
                    new LambdaQueryWrapper<Captcha>()
                            .eq(Captcha::getCaptchaId, captchaId)
                            .eq(Captcha::getStatus, 1)
                            .gt(Captcha::getExpireTime, LocalDateTime.now())
            );
            if (captcha == null) {
                return false;
            }

            boolean match = captcha.getCode().equalsIgnoreCase(inputCode);
            captchaMapper.deleteById(captcha.getId());
            return match;
        } catch (Exception e) {
            log.error("验证码校验异常: captchaId={}", captchaId, e);
            return false;
        }
    }

    private String randomCode(int length) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(r.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
