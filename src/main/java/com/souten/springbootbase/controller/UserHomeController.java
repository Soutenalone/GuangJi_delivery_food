package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.BannerService;
import com.souten.springbootbase.service.GoodsService;
import com.souten.springbootbase.vo.response.BannerVO;
import com.souten.springbootbase.vo.response.CategoryVO;
import com.souten.springbootbase.vo.response.GoodsVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户端首页接口
 */
@RestController
@RequestMapping("/api/user/public")
public class UserHomeController {

    private static final Logger log = LoggerFactory.getLogger(UserHomeController.class);

    @Resource
    private GoodsService goodsService;

    @Resource
    private BannerService bannerService;

    /**
     * 获取轮播图列表
     */
    @GetMapping("/banners")
    public Result banners() {
        List<BannerVO> list = bannerService.getBannerList();
        return Result.success(list);
    }

    /**
     * 获取轮播图列表（路径兼容：/api/user/banner/list）
     */
    @GetMapping("/banner/list")
    public Result bannersAlias() {
        return banners();
    }

    /**
     * 获取分类列表（用户端）
     */
    @GetMapping("/categories")
    public Result categories() {
        List<CategoryVO> list = goodsService.getCategoryList();
        return Result.success(list);
    }

    /**
     * 获取分类列表（路径兼容：/api/user/category/list）
     */
    @GetMapping("/category/list")
    public Result categoriesAlias() {
        return categories();
    }

    /**
     * 获取热门菜品
     */
    @GetMapping("/goods/popular")
    public Result popular(@RequestParam(defaultValue = "1") Integer pageNum,
                          @RequestParam(defaultValue = "6") Integer pageSize) {
        Page<GoodsVO> page = goodsService.getGoodsList(pageNum, pageSize, null, null, 1, 1, null);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());
        result.put("total", page.getTotal());
        return Result.success(result);
    }

    /**
     * 获取菜品列表（分类页）
     */
    @GetMapping("/goods/list")
    public Result goodsList(@RequestParam(defaultValue = "1") Integer pageNum,
                            @RequestParam(defaultValue = "10") Integer pageSize,
                            @RequestParam(required = false) Long categoryId,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String sortBy) {
        Page<GoodsVO> page = goodsService.getGoodsList(pageNum, pageSize, keyword, categoryId, 1, null, sortBy);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());
        result.put("total", page.getTotal());
        return Result.success(result);
    }

    @GetMapping("/goods/{id}")
    public Result goodsDetail(@PathVariable Long id) {
        GoodsVO vo = goodsService.getGoodsById(id);
        return Result.success(vo);
    }
}
