package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.enums.GoodsStatusEnum;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.Category;
import com.souten.springbootbase.entity.Goods;
import com.souten.springbootbase.mapper.CategoryMapper;
import com.souten.springbootbase.mapper.GoodsMapper;
import com.souten.springbootbase.service.GoodsService;
import com.souten.springbootbase.vo.request.GoodsAddVO;
import com.souten.springbootbase.vo.request.GoodsEditVO;
import com.souten.springbootbase.vo.response.CategoryVO;
import com.souten.springbootbase.vo.response.GoodsVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商品 Service 实现
 * 优化：使用数据库最大编码+1 避免并发竞争，添加逻辑删除过滤
 */
@Service
public class GoodsServiceImpl implements GoodsService {

    private static final Logger log = LoggerFactory.getLogger(GoodsServiceImpl.class);

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private CategoryMapper categoryMapper;

    @Override
    public Page<GoodsVO> getGoodsList(Integer pageNum, Integer pageSize, String goodsName, Long categoryId, Integer status) {
        LambdaQueryWrapper<Goods> queryWrapper = new LambdaQueryWrapper<>();
        
        if (StringUtils.hasText(goodsName)) {
            queryWrapper.like(Goods::getGoodsName, goodsName);
        }
        if (categoryId != null) {
            queryWrapper.eq(Goods::getCategoryId, categoryId);
        }
        if (status != null) {
            queryWrapper.eq(Goods::getStatus, status);
        }

        queryWrapper.orderByDesc(Goods::getCreateTime);

        Page<Goods> goodsPage = goodsMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Category> categories = categoryMapper.selectList(null);
        Map<Long, String> categoryNameMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Category::getCategoryName));

        List<GoodsVO> voList = new ArrayList<>();
        for (Goods goods : goodsPage.getRecords()) {
            GoodsVO vo = new GoodsVO();
            BeanUtils.copyProperties(goods, vo);
            vo.setCategoryName(categoryNameMap.getOrDefault(goods.getCategoryId(), ""));
            voList.add(vo);
        }

        Page<GoodsVO> resultPage = new Page<>(pageNum, pageSize, goodsPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public GoodsVO getGoodsById(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            return null;
        }

        GoodsVO vo = new GoodsVO();
        BeanUtils.copyProperties(goods, vo);

        Category category = categoryMapper.selectById(goods.getCategoryId());
        if (category != null) {
            vo.setCategoryName(category.getCategoryName());
        }

        return vo;
    }

    @Override
    public void addGoods(GoodsAddVO vo) {
        Goods goods = new Goods();
        goods.setGoodsName(vo.getGoodsName());
        goods.setDescription(vo.getDescription());
        goods.setCategoryId(vo.getCategoryId());
        goods.setPrice(vo.getPrice());
        goods.setStock(vo.getStock());
        goods.setImageUrl(vo.getImageUrl());
        goods.setMonthlySales(0);
        goods.setStatus(1);

        goodsMapper.insert(goods);
        log.info("新增商品: name={}, id={}", vo.getGoodsName(), goods.getId());
    }

    @Override
    public void editGoods(GoodsEditVO vo) {
        LambdaUpdateWrapper<Goods> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Goods::getId, vo.getId());
        updateWrapper.set(Goods::getGoodsName, vo.getGoodsName());
        updateWrapper.set(Goods::getCategoryId, vo.getCategoryId());
        updateWrapper.set(Goods::getPrice, vo.getPrice());
        updateWrapper.set(Goods::getStock, vo.getStock());
        updateWrapper.set(Goods::getUpdateTime, LocalDateTime.now());

        if (vo.getDescription() != null) {
            updateWrapper.set(Goods::getDescription, vo.getDescription());
        }
        if (vo.getImageUrl() != null) {
            updateWrapper.set(Goods::getImageUrl, vo.getImageUrl());
        }
        // sortOrder 字段在 Goods 实体中不存在，暂不处理

        int rows = goodsMapper.update(null, updateWrapper);
        if (rows == 0) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
    }

    @Override
    public void deleteGoods(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        goodsMapper.deleteById(id);
        log.info("删除商品: id={}, name={}", id, goods.getGoodsName());
    }

    @Override
    public void batchUpdateStatus(List<Long> ids, Integer status) {
        if (!GoodsStatusEnum.isValid(status)) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        LambdaUpdateWrapper<Goods> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(Goods::getId, ids);
        updateWrapper.set(Goods::getStatus, status);
        updateWrapper.set(Goods::getUpdateTime, LocalDateTime.now());

        goodsMapper.update(null, updateWrapper);
        log.info("批量更新商品状态: ids={}, status={}", ids, status);
    }

    @Override
    public List<CategoryVO> getCategoryList() {
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByAsc(Category::getSortOrder);

        List<Category> categories = categoryMapper.selectList(queryWrapper);

        List<CategoryVO> voList = new ArrayList<>();
        for (Category category : categories) {
            CategoryVO vo = new CategoryVO();
            BeanUtils.copyProperties(category, vo);
            voList.add(vo);
        }

        return voList;
    }

}
