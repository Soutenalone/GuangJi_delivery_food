package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.FileConstant;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.Banner;
import com.souten.springbootbase.mapper.BannerMapper;
import com.souten.springbootbase.service.ImageUploadService;
import com.souten.springbootbase.utils.FileUploadValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/banner")
public class BannerController {

    private static final Logger log = LoggerFactory.getLogger(BannerController.class);

    @Resource
    private BannerMapper bannerMapper;

    @Resource
    private ImageUploadService imageUploadService;

    @GetMapping("/list")
    public Result list() {
        List<Banner> banners = bannerMapper.selectList(null);
        return Result.success(banners);
    }

    @PostMapping("/add")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result add(@RequestBody Banner banner) {
        bannerMapper.insert(banner);
        return Result.success();
    }

    @PutMapping("/edit")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result edit(@RequestBody Banner banner) {
        bannerMapper.updateById(banner);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result delete(@PathVariable Long id) {
        bannerMapper.deleteById(id);
        return Result.success();
    }

    /**
     * Banner 图片上传（Cloudflare R2）
     */
    @PostMapping("/upload")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result uploadBannerImage(@RequestParam("file") MultipartFile file) {
        try {
            FileUploadValidator.validateImage(file);
            String imageUrl = imageUploadService.uploadImage(file);
            log.info("Banner图片上传成功: url={}", imageUrl);
            return Result.success(imageUrl);
        } catch (IllegalArgumentException e) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR.getCode(), e.getMessage());
        } catch (IOException e) {
            log.error("Banner图片上传失败: error={}", e.getMessage(), e);
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
    }
}
