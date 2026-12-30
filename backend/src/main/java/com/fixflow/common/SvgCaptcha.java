package com.fixflow.common;

import java.security.SecureRandom;

/**
 * 轻量 SVG 图形验证码（算术题），返回 SVG 文本供前端以图片展示。
 */
public final class SvgCaptcha {
    private static final SecureRandom RANDOM = new SecureRandom();

    private SvgCaptcha() {
    }

    public static String render(String text) {
        int width = 120;
        int height = 40;
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='").append(width).append("' height='").append(height)
                .append("' viewBox='0 0 ").append(width).append(' ').append(height).append("'>");
        sb.append("<rect width='100%' height='100%' fill='#f2f6fc'/>");
        for (int i = 0; i < 5; i++) {
            int x1 = RANDOM.nextInt(width);
            int y1 = RANDOM.nextInt(height);
            int x2 = RANDOM.nextInt(width);
            int y2 = RANDOM.nextInt(height);
            sb.append("<line x1='").append(x1).append("' y1='").append(y1).append("' x2='").append(x2)
                    .append("' y2='").append(y2).append("' stroke='#c0d3eb' stroke-width='1'/>");
        }
        for (int i = 0; i < 30; i++) {
            int cx = RANDOM.nextInt(width);
            int cy = RANDOM.nextInt(height);
            sb.append("<circle cx='").append(cx).append("' cy='").append(cy).append("' r='1' fill='#b4c7e0'/>");
        }
        sb.append("<text x='50%' y='58%' dominant-baseline='middle' text-anchor='middle' font-size='20' ")
                .append("font-family='Arial, sans-serif' font-weight='bold' fill='#2f5fb3' letter-spacing='2'>")
                .append(escape(text)).append("</text>");
        sb.append("</svg>");
        return sb.toString();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
