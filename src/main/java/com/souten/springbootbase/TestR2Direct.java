package com.souten.springbootbase;

import cn.hutool.http.HttpUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.Method;

public class TestR2Direct {
    public static void main(String[] args) throws Exception {
        String baseUrl = "https://upload.5525594.xyz";
        String testPath = "/images/java-test-" + System.currentTimeMillis() + ".txt";

        System.out.println("=== R2 Upload Direct Test ===\n");

        // 1. PUT
        System.out.println("[1] PUT upload:");
        try {
            byte[] body = "hello-from-java".getBytes();
            HttpResponse resp = HttpUtil.createRequest(Method.PUT, baseUrl + testPath)
                    .setConnectionTimeout(15000)
                    .setReadTimeout(15000)
                    .header("Content-Type", "text/plain")
                    .body(body)
                    .execute();
            System.out.println("    HTTP " + resp.getStatus() + " body: " + resp.body());
        } catch (Exception e) {
            System.out.println("    FAIL: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace(System.out);
        }

        // 2. GET
        System.out.println("\n[2] GET read:");
        try {
            HttpResponse resp = HttpUtil.createRequest(Method.GET, baseUrl + testPath)
                    .setConnectionTimeout(15000)
                    .setReadTimeout(15000)
                    .execute();
            System.out.println("    HTTP " + resp.getStatus() + " body: " + resp.body());
        } catch (Exception e) {
            System.out.println("    FAIL: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }

        // 3. DELETE
        System.out.println("\n[3] DELETE:");
        try {
            HttpResponse resp = HttpUtil.createRequest(Method.DELETE, baseUrl + testPath)
                    .setConnectionTimeout(15000)
                    .setReadTimeout(15000)
                    .execute();
            System.out.println("    HTTP " + resp.getStatus() + " body: " + resp.body());
        } catch (Exception e) {
            System.out.println("    FAIL: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }

        System.out.println("\n=== Done ===");
    }
}
