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
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.service.GoodsService;
import com.souten.springbootbase.utils.RedisUtil;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class GoodsServiceImpl implements GoodsService {

    private static final Logger log = LoggerFactory.getLogger(GoodsServiceImpl.class);

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private CategoryMapper categoryMapper;

    @Resource
    private RedisUtil redisUtil;

    @Resource
    private AiChatService aiChatService;

    // 缓存Key定义
    private static final String CACHE_KEY_CATEGORY_LIST = "goods:category:list";
    private static final String CACHE_KEY_GOODS_DETAIL = "goods:detail:";
    private static final long CACHE_EXPIRE_HOURS = 2;
    private static final long NULL_CACHE_EXPIRE_MINUTES = 5;

    @Override
    public Page<GoodsVO> getGoodsList(Integer pageNum, Integer pageSize, String goodsName, Long categoryId, Integer status, Integer isHot, String sortBy) {
        LambdaQueryWrapper<Goods> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(goodsName)) {
            queryWrapper.like(Goods::getName, goodsName);
        }
        if (categoryId != null) {
            queryWrapper.eq(Goods::getCategoryId, categoryId);
        }
        if (status != null) {
            queryWrapper.eq(Goods::getStatus, status);
        }
        if (isHot != null) {
            queryWrapper.eq(Goods::getIsHot, isHot);
        }

        if ("sales".equals(sortBy)) {
            queryWrapper.orderByDesc(Goods::getSalesCount);
        } else if ("priceAsc".equals(sortBy)) {
            queryWrapper.orderByAsc(Goods::getOriginPrice);
        } else if ("priceDesc".equals(sortBy)) {
            queryWrapper.orderByDesc(Goods::getOriginPrice);
        } else {
            queryWrapper.orderByDesc(Goods::getCreateTime).orderByDesc(Goods::getId);
        }

        Page<Goods> goodsPage = goodsMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Category> categories = categoryMapper.selectList(null);
        Map<Long, String> categoryNameMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        List<GoodsVO> voList = new ArrayList<>();
        for (Goods goods : goodsPage.getRecords()) {
            GoodsVO vo = new GoodsVO();
            BeanUtils.copyProperties(goods, vo);

            vo.setGoodsName(goods.getName());
            vo.setDescription(goods.getDetail());
            vo.setPrice(goods.getOriginPrice());
            vo.setImageUrl(goods.getImage());

            vo.setMonthlySales(goods.getSalesCount());
            vo.setCategoryName(categoryNameMap.getOrDefault(goods.getCategoryId(), ""));
            voList.add(vo);
        }

        Page<GoodsVO> resultPage = new Page<>(pageNum, pageSize, goodsPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public GoodsVO getGoodsById(Long id) {
        String cacheKey = CACHE_KEY_GOODS_DETAIL + id;
        
        // 先查Redis
        try {
            GoodsVO cached = redisUtil.get(cacheKey, GoodsVO.class);
            if (cached != null) {
                log.debug("商品详情缓存命中: id={}", id);
                return cached;
            }
        } catch (Exception e) {
            log.warn("Redis 查询商品详情失败，降级查数据库: id={}", id, e);
        }

        // 查数据库
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            return null;
        }

        GoodsVO vo = new GoodsVO();
        BeanUtils.copyProperties(goods, vo);
        vo.setGoodsName(goods.getName());
        vo.setDescription(goods.getDetail());
        vo.setPrice(goods.getOriginPrice());
        vo.setOriginalPrice(goods.getOriginPrice());
        vo.setImageUrl(goods.getImage());
        vo.setMonthlySales(goods.getSalesCount());

        Category category = categoryMapper.selectById(goods.getCategoryId());
        if (category != null) {
            vo.setCategoryName(category.getName());
        }

        // 回写Redis
        try {
            redisUtil.set(cacheKey, vo, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
            log.debug("商品详情缓存写入成功: id={}", id);
        } catch (Exception e) {
            log.warn("Redis 写入商品详情缓存失败: id={}", id, e);
        }

        return vo;
    }

    @Override
    public void addGoods(GoodsAddVO vo) {
        Goods goods = new Goods();
        goods.setName(vo.getGoodsName());
        goods.setDetail(vo.getDescription());
        goods.setCategoryId(vo.getCategoryId());
        goods.setOriginPrice(vo.getPrice());
        goods.setStock(vo.getStock());
        goods.setImage(vo.getImageUrl());
        goods.setSalesCount(0);
        goods.setStatus(1);
        goods.setSortOrder(0);
        goods.setDeleted(0);
        goods.setVersion(1);
        goods.setHasPromotion(0);
        goods.setMinPurchase(1);

        try {
            goodsMapper.insert(goods);
            log.info("新增商品成功: name={}, id={}", vo.getGoodsName(), goods.getId());
            // 清除分类缓存
            try { redisUtil.delete(CACHE_KEY_CATEGORY_LIST); } catch (Exception ignored) {}
                // 注意：向量库不参与商品操作实时同步，需管理端手动点击「更新向量数据库」按钮
        } catch (Exception e) {
            log.error("新增商品失败: name={}, error={}", vo.getGoodsName(), e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public void editGoods(GoodsEditVO vo) {
        LambdaUpdateWrapper<Goods> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Goods::getId, vo.getId());
        if (vo.getVersion() != null) {
            updateWrapper.eq(Goods::getVersion, vo.getVersion());
        }
        updateWrapper.set(Goods::getName, vo.getGoodsName());
        updateWrapper.set(Goods::getCategoryId, vo.getCategoryId());
        updateWrapper.set(Goods::getOriginPrice, vo.getPrice());
        updateWrapper.set(Goods::getStock, vo.getStock());
        updateWrapper.set(Goods::getUpdateTime, LocalDateTime.now());

        if (vo.getDescription() != null) {
            updateWrapper.set(Goods::getDetail, vo.getDescription());
        }
        if (vo.getImageUrl() != null) {
            updateWrapper.set(Goods::getImage, vo.getImageUrl());
        }
        if (vo.getSortOrder() != null) {
            updateWrapper.set(Goods::getSortOrder, vo.getSortOrder());
        }
        if (vo.getVersion() != null) {
            updateWrapper.set(Goods::getVersion, vo.getVersion() + 1);
        }

        int rows = goodsMapper.update(null, updateWrapper);
        if (rows == 0) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        // 清除相关缓存
        try {
            redisUtil.delete(CACHE_KEY_GOODS_DETAIL + vo.getId());
            redisUtil.delete(CACHE_KEY_CATEGORY_LIST);
        } catch (Exception ignored) {}
        // 注意：向量库不参与商品操作实时同步，需管理端手动点击「更新向量数据库」按钮
        log.info("编辑商品: id={}", vo.getId());
    }

    @Override
    public void deleteGoods(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        goodsMapper.deleteById(id);
        // 清除相关缓存
        try {
            redisUtil.delete(CACHE_KEY_GOODS_DETAIL + id);
            redisUtil.delete(CACHE_KEY_CATEGORY_LIST);
        } catch (Exception ignored) {}
        log.info("删除商品: id={}, name={}", id, goods.getName());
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
        // 清除相关缓存（所有涉及的商品详情+分类列表）
        try {
            for (Long id : ids) {
                redisUtil.delete(CACHE_KEY_GOODS_DETAIL + id);
            }
            redisUtil.delete(CACHE_KEY_CATEGORY_LIST);
        } catch (Exception ignored) {}
        log.info("批量更新商品状态: ids={}, status={}", ids, status);
    }

    @Override
    public void batchUpdateHot(List<Long> ids, Integer isHot) {
        LambdaUpdateWrapper<Goods> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(Goods::getId, ids);
        updateWrapper.set(Goods::getIsHot, isHot);
        updateWrapper.set(Goods::getUpdateTime, LocalDateTime.now());

        goodsMapper.update(null, updateWrapper);
        // 清除相关缓存
        try {
            for (Long id : ids) {
                redisUtil.delete(CACHE_KEY_GOODS_DETAIL + id);
            }
            redisUtil.delete(CACHE_KEY_CATEGORY_LIST);
        } catch (Exception ignored) {}
        log.info("批量设置热门: ids={}, isHot={}", ids, isHot);
    }

    @Override
    public List<CategoryVO> getCategoryList() {
        // 先查Redis
        try {
            @SuppressWarnings("unchecked")
            List<CategoryVO> cached = (List<CategoryVO>) redisUtil.get(CACHE_KEY_CATEGORY_LIST);
            if (cached != null && !cached.isEmpty()) {
                log.debug("分类列表缓存命中");
                return cached;
            }
        } catch (Exception e) {
            log.warn("Redis 查询分类列表失败，降级查数据库", e);
        }

        // 查数据库
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByAsc(Category::getSort);

        List<Category> categories = categoryMapper.selectList(queryWrapper);

        List<CategoryVO> voList = new ArrayList<>();
        for (Category category : categories) {
            CategoryVO vo = new CategoryVO();
            BeanUtils.copyProperties(category, vo);
            vo.setCategoryName(category.getName());
            vo.setIcon(category.getIcon());
            vo.setSortOrder(category.getSort());
            voList.add(vo);
        }

        // 回写Redis
        if (!voList.isEmpty()) {
            try {
                redisUtil.set(CACHE_KEY_CATEGORY_LIST, voList, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
                log.debug("分类列表缓存写入成功");
            } catch (Exception e) {
                log.warn("Redis 写入分类列表缓存失败", e);
            }
        }

        return voList;
    }

}
