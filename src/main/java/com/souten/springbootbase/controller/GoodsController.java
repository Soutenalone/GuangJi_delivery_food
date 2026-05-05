package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.GoodsStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.service.GoodsService;
import com.souten.springbootbase.vo.request.GoodsAddVO;
import com.souten.springbootbase.vo.request.GoodsBatchStatusVO;
import com.souten.springbootbase.vo.request.GoodsEditVO;
import com.souten.springbootbase.vo.response.GoodsVO;
import com.souten.springbootbase.vo.response.PageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 商品管理 Controller
 */
@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private static final Logger log = LoggerFactory.getLogger(GoodsController.class);

    @Resource
    private GoodsService goodsService;

    /**
     * 商品列表（分页+筛选）
     * 权限：ADMIN / GOODS_ADMIN
     */
    @GetMapping("/list")
    public Result list(@RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) String goodsName,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Integer status) {
        Page<GoodsVO> page = goodsService.getGoodsList(pageNum, pageSize, goodsName, categoryId, status);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 商品详情
     * 权限：ADMIN / GOODS_ADMIN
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
     * 新增商品
     * 权限：ADMIN / GOODS_ADMIN
     */
    @PostMapping("/add")
    public Result add(@Valid @RequestBody GoodsAddVO vo) {
        goodsService.addGoods(vo);
        log.info("新增商品: name={}", vo.getGoodsName());
        return Result.success();
    }

    /**
     * 编辑商品
     * 权限：ADMIN / GOODS_ADMIN
     */
    @PutMapping("/edit")
    public Result edit(@Valid @RequestBody GoodsEditVO vo) {
        goodsService.editGoods(vo);
        log.info("编辑商品: id={}, name={}", vo.getId(), vo.getGoodsName());
        return Result.success();
    }

    /**
     * 删除商品
     * 权限：ADMIN
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        goodsService.deleteGoods(id);
        log.info("删除商品: id={}", id);
        return Result.success();
    }

    /**
     * 批量更新商品状态
     * 权限：ADMIN / GOODS_ADMIN
     */
    @PostMapping("/batch-status")
    public Result batchStatus(@Valid @RequestBody GoodsBatchStatusVO vo) {
        if (!GoodsStatusEnum.isValid(vo.getStatus())) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        goodsService.batchUpdateStatus(vo.getIds(), vo.getStatus());
        log.info("批量更新商品状态: ids={}, status={}", vo.getIds(), vo.getStatus());
        return Result.success();
    }

    /**
     * 获取分类列表
     * 权限：ADMIN / GOODS_ADMIN
     */
    @GetMapping("/categories")
    public Result categories() {
        return Result.success(goodsService.getCategoryList());
    }
}
