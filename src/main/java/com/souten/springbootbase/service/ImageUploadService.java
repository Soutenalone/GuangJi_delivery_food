package com.souten.springbootbase.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.souten.springbootbase.utils.R2UploadUtil;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.util.UUID;

/**
 * 统一图片上传服务
 * 使用 Cloudflare Worker 代理上传 R2，数据库直接存储自定义域名直链
 *
 * 路径规范：
 * - 菜品/Banner 图片 → images/（UUID 随机命名）
 * - 用户头像 → user/<userId>/<uuid>.png（每用户独立目录，先删旧再传新）
 */
@Service
public class ImageUploadService {

    private static final Logger log = LoggerFactory.getLogger(ImageUploadService.class);

    @Resource
    private R2UploadUtil r2UploadUtil;

    /**
     * 上传用户头像（路径 user/<userId>/<uuid>.png）
     * 先删旧头像再传新头像，删除失败静默跳过
     *
     * @param userId 用户 ID
     * @param oldAvatarUrl 旧头像 URL（可为 null）
     * @param file 头像文件
     * @return 头像 URL（https://img.5525594.xyz/user/<userId>/<uuid>.png）
     */
    public String uploadAvatar(Long userId, String oldAvatarUrl, MultipartFile file) throws IOException {
        String avatarUrl = r2UploadUtil.uploadUserAvatar(userId, oldAvatarUrl, file.getInputStream());
        log.info("头像上传成功: url={}", avatarUrl);
        return avatarUrl;
    }

    /**
     * 上传菜品/Banner 图片（路径：images/UUIDxxx.png）
     */
    public String uploadImage(MultipartFile file) throws IOException {
        String ext = extractExtension(file.getOriginalFilename());
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
        String imageUrl = r2UploadUtil.uploadDishImage(fileName, file.getInputStream());
        log.info("图片上传成功: url={}", imageUrl);
        return imageUrl;
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename != null && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        }
        return ".png";
    }
}
