package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.FileConstant;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.GoodsStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.service.GoodsService;
import com.souten.springbootbase.service.GoodsPriceMemoryService;
import com.souten.springbootbase.service.ImageUploadService;
import com.souten.springbootbase.service.ReviewService;
import com.souten.springbootbase.utils.FileUploadValidator;
import com.souten.springbootbase.vo.request.GoodsAddVO;
import com.souten.springbootbase.vo.request.GoodsBatchStatusVO;
import com.souten.springbootbase.vo.request.GoodsEditVO;
import com.souten.springbootbase.vo.response.GoodsVO;
import com.souten.springbootbase.vo.response.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.Map;

/**
 * 商品管理 Controller
 */
@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private static final Logger log = LoggerFactory.getLogger(GoodsController.class);

    @Resource
    private GoodsService goodsService;

    @Resource
    private ImageUploadService imageUploadService;

    @Resource
    private ReviewService reviewService;

    @Resource
    private GoodsPriceMemoryService goodsPriceMemoryService;

    /**
     * 商品列表（分页+筛选）
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('goods:list')")
    public Result list(@RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) String goodsName,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Integer status,
                       @RequestParam(required = false) Integer isHot) {
        Page<GoodsVO> page = goodsService.getGoodsList(pageNum, pageSize, goodsName, categoryId, status, isHot, null);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 商品列表（简化版，用户端可用）
     */
    @GetMapping("/list")
    public Result listSimple(@RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "10") Integer pageSize,
                             @RequestParam(required = false) String goodsName,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) Integer status,
                             @RequestParam(required = false) Integer isHot) {
        Page<GoodsVO> page = goodsService.getGoodsList(pageNum, pageSize, goodsName, categoryId, status, isHot, null);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 商品详情（公开）
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        GoodsVO vo = goodsService.getGoodsById(id);
        if (vo == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        return Result.success(vo);
    }

    /**
     * 热门商品列表（公开）
     */
    @GetMapping("/popular")
    public Result popular(@RequestParam(defaultValue = "10") Integer limit) {
        Page<GoodsVO> page = goodsService.getGoodsList(1, limit, null, null, 1, 1, null);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 新增商品
     */
    @PostMapping("/add")
    @PreAuthorize("hasAuthority('goods:add')")
    public Result add(@Valid @RequestBody GoodsAddVO vo) {
        goodsService.addGoods(vo);
        goodsPriceMemoryService.refresh();
        log.info("新增商品: name={}", vo.getGoodsName());
        return Result.success();
    }

    /**
     * 编辑商品
     */
    @PutMapping("/edit")
    @PreAuthorize("hasAuthority('goods:edit')")
    public Result edit(@Valid @RequestBody GoodsEditVO vo) {
        goodsService.editGoods(vo);
        goodsPriceMemoryService.refresh();
        log.info("编辑商品: id={}, name={}", vo.getId(), vo.getGoodsName());
        return Result.success();
    }

    /**
     * 删除商品
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('goods:delete')")
    public Result delete(@PathVariable Long id) {
        goodsService.deleteGoods(id);
        goodsPriceMemoryService.refresh();
        log.info("删除商品: id={}", id);
        return Result.success();
    }

    /**
     * 批量更新商品状态
     */
    @PostMapping("/batch-status")
    @PreAuthorize("hasAuthority('goods:edit')")
    public Result batchStatus(@Valid @RequestBody GoodsBatchStatusVO vo) {
        if (!GoodsStatusEnum.isValid(vo.getStatus())) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        goodsService.batchUpdateStatus(vo.getIds(), vo.getStatus());
        goodsPriceMemoryService.refresh();
        log.info("批量更新商品状态: ids={}, status={}", vo.getIds(), vo.getStatus());
        return Result.success();
    }

    /**
     * 批量设置热门商品
     */
    @PostMapping("/batch-hot")
    @PreAuthorize("hasAuthority('goods:edit')")
    public Result batchHot(@Valid @RequestBody GoodsBatchStatusVO vo) {
        goodsService.batchUpdateHot(vo.getIds(), vo.getStatus());
        goodsPriceMemoryService.refresh();
        log.info("批量设置热门: ids={}, isHot={}", vo.getIds(), vo.getStatus());
        return Result.success();
    }

    /**
     * 单个设置热门商品
     */
    @PostMapping("/hot")
    @PreAuthorize("hasAuthority('goods:edit')")
    public Result updateHot(@RequestBody Map<String, Object> params) {
        Long id = ((Number) params.get("id")).longValue();
        Integer isHot = (Integer) params.get("isHot");
        goodsService.batchUpdateHot(java.util.List.of(id), isHot);
        log.info("设置热门: id={}, isHot={}", id, isHot);
        return Result.success();
    }

    /**
     * 图片上传（Cloudflare R2）
     */
    @PostMapping("/upload")
    @PreAuthorize("hasAuthority('goods:add')")
    public Result uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            FileUploadValidator.validateImage(file);
            String imageUrl = imageUploadService.uploadImage(file);
            log.info("图片上传成功: url={}", imageUrl);
            return Result.success(imageUrl);
        } catch (IllegalArgumentException e) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR.getCode(), e.getMessage());
        } catch (IOException e) {
            log.error("图片上传失败: error={}", e.getMessage(), e);
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        } catch (RuntimeException e) {
            log.error("图片上传失败(RuntimeException): error={}", e.getMessage(), e);
            throw new CustomException(ResultCodeEnum.SYSTEM_ERROR.getCode(), "图片上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取分类列表
     */
    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('goods:list')")
    public Result categories() {
        return Result.success(goodsService.getCategoryList());
    }

    /**
     * 获取商品评价列表（用户端可用）
     */
    @GetMapping("/{id}/reviews")
    public Result getGoodsReviews(@PathVariable Long id,
                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<com.souten.springbootbase.vo.response.ReviewVO> page = reviewService.getReviewListByGoodsId(id, pageNum, pageSize);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 获取商品评价统计（用户端可用）
     */
    @GetMapping("/{id}/review-stats")
    public Result getGoodsReviewStats(@PathVariable Long id) {
        Double avgRating = reviewService.getAvgRatingByGoodsId(id);
        Integer reviewCount = reviewService.getReviewCountByGoodsId(id);
        return Result.success(java.util.Map.of(
                "avgRating", avgRating != null ? avgRating : 0,
                "reviewCount", reviewCount != null ? reviewCount : 0
        ));
    }
}
