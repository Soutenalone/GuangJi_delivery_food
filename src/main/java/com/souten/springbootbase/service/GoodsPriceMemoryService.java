package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.Category;
import com.souten.springbootbase.entity.Goods;
import com.souten.springbootbase.entity.GoodsPriceCache;
import com.souten.springbootbase.mapper.CategoryMapper;
import com.souten.springbootbase.mapper.GoodsMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * JVM 内存级菜品实时数据服务。
 * 存储已上架、未删除菜品的名称和实时价格。
 * 业务操作（增删改、上下架）必须调用 refresh() 刷新内存。
 */
@Service
@Slf4j
public class GoodsPriceMemoryService {

    private final GoodsMapper goodsMapper;
    private final CategoryMapper categoryMapper;

    /** key = 菜品名称, value = 实时价格缓存 */
    private final Map<String, GoodsPriceCache> priceMap = new ConcurrentHashMap<>();

    public GoodsPriceMemoryService(GoodsMapper goodsMapper, CategoryMapper categoryMapper) {
        this.goodsMapper = goodsMapper;
        this.categoryMapper = categoryMapper;
    }

    /**
     * 项目启动时自动加载全量上架菜品。
     */
    @PostConstruct
    public void init() {
        refresh();
        log.info("[PriceMemory] 初始化完成，加载 {} 条上架菜品", priceMap.size());
    }

    /**
     * 重新从数据库加载全量上架菜品，覆盖内存。
     * 触发时机：菜品新增/修改/删除/上下架操作后。
     */
    public synchronized void refresh() {
        LambdaQueryWrapper<Goods> goodsQuery = new LambdaQueryWrapper<>();
        goodsQuery.eq(Goods::getStatus, 1).eq(Goods::getDeleted, 0);
        List<Goods> goodsList = goodsMapper.selectList(goodsQuery);

        LambdaQueryWrapper<Category> catQuery = new LambdaQueryWrapper<>();
        catQuery.eq(Category::getDeleted, 0);
        List<Category> categories = categoryMapper.selectList(catQuery);
        Map<Long, String> catMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        priceMap.clear();
        for (Goods g : goodsList) {
            GoodsPriceCache cache = new GoodsPriceCache(
                    g.getName(),
                    g.getOriginPrice(),
                    g.getPromotionPrice(),
                    g.getIsHot(),
                    catMap.getOrDefault(g.getCategoryId(), "其他")
            );
            priceMap.put(g.getName(), cache);
        }
        log.info("[PriceMemory] 刷新完成，当前 {} 条上架菜品", priceMap.size());
    }

    /**
     * 获取全量菜品实时数据（不可修改副本）。
     */
    public Map<String, GoodsPriceCache> getAll() {
        return Collections.unmodifiableMap(priceMap);
    }

    /**
     * 格式化为 LLM 提示词文本。
     * 按分类分组，包含名称、原价、促销价、热销标记。
     */
    public String buildPromptText() {
        if (priceMap.isEmpty()) {
            return "（当前菜单为空，暂无菜品数据）\n";
        }

        Map<String, List<GoodsPriceCache>> grouped = priceMap.values().stream()
                .collect(Collectors.groupingBy(GoodsPriceCache::getCategoryName));

        StringBuilder sb = new StringBuilder();
        sb.append("【实时菜单数据】\n");
        int totalCount = 0;
        for (Map.Entry<String, List<GoodsPriceCache>> entry : grouped.entrySet()) {
            sb.append("\n--- ").append(entry.getKey()).append(" ---\n");
            for (GoodsPriceCache c : entry.getValue()) {
                sb.append("· ").append(c.getName());
                if (c.getOriginPrice() != null) {
                    sb.append("：").append(c.getOriginPrice()).append("元");
                }
                if (c.getPromotionPrice() != null) {
                    sb.append("（促销价").append(c.getPromotionPrice()).append("元）");
                }
                if (c.getIsHot() != null && c.getIsHot() == 1) {
                    sb.append("【热销】");
                }
                sb.append("\n");
                totalCount++;
            }
        }
        sb.append("\n共 ").append(totalCount).append(" 道菜品在售。\n");
        return sb.toString();
    }
}
