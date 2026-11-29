package com.campus.secondhand.util;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

public class CaptchaUtil {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    // id -> code，5分钟过期
    private static final Map<String, Captcha> STORE = new ConcurrentHashMap<>();

    private record Captcha(String code, long expireAt) {}

    public static Map<String, String> generate() {
        String code = randomCode(4);
        String id = UUID.randomUUID().toString().replace("-", "");
        STORE.put(id, new Captcha(code, System.currentTimeMillis() + 5 * 60 * 1000));

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(245, 245, 245));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        // 干扰线
        for (int i = 0; i < 5; i++) {
            g.setColor(new Color(RANDOM.nextInt(200), RANDOM.nextInt(200), RANDOM.nextInt(200)));
            g.drawLine(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT), RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT));
        }
        // 字符
        for (int i = 0; i < code.length(); i++) {
            g.setFont(new Font("Arial", Font.BOLD, 26 + RANDOM.nextInt(4)));
            g.setColor(new Color(40 + RANDOM.nextInt(120), 40 + RANDOM.nextInt(120), 40 + RANDOM.nextInt(120)));
            g.drawString(String.valueOf(code.charAt(i)), 12 + i * 26, 28 + RANDOM.nextInt(6));
        }
        g.dispose();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            String base64 = Base64.getEncoder().encodeToString(out.toByteArray());
            return Map.of("id", id, "img", "data:image/png;base64," + base64);
        } catch (IOException e) {
            throw new RuntimeException("验证码生成失败", e);
        }
    }

    public static boolean verify(String id, String input) {
        if (id == null || input == null) {
            return false;
        }
        Captcha captcha = STORE.remove(id);
        if (captcha == null || System.currentTimeMillis() > captcha.expireAt()) {
            return false;
        }
        return captcha.code().equalsIgnoreCase(input.trim());
    }

    private static String randomCode(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
