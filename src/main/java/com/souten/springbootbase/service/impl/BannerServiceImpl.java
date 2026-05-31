package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.Banner;
import com.souten.springbootbase.mapper.BannerMapper;
import com.souten.springbootbase.service.BannerService;
import com.souten.springbootbase.utils.RedisUtil;
import com.souten.springbootbase.vo.response.BannerVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class BannerServiceImpl implements BannerService {

    private static final Logger log = LoggerFactory.getLogger(BannerServiceImpl.class);

    @Resource
    private BannerMapper bannerMapper;

    @Resource
    private RedisUtil redisUtil;

    private static final String CACHE_KEY_BANNER_LIST = "banner:list";
    private static final long CACHE_EXPIRE_HOURS = 2;

    @Override
    public List<BannerVO> getBannerList() {
        // 先查Redis
        try {
            @SuppressWarnings("unchecked")
            List<BannerVO> cached = (List<BannerVO>) redisUtil.get(CACHE_KEY_BANNER_LIST);
            if (cached != null && !cached.isEmpty()) {
                log.debug("Banner列表缓存命中");
                return cached;
            }
        } catch (Exception e) {
            log.warn("Redis 查询Banner列表失败，降级查数据库", e);
        }

        // 查数据库
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Banner::getStatus, 1);
        wrapper.orderByAsc(Banner::getSortOrder);
        List<Banner> banners = bannerMapper.selectList(wrapper);

        List<BannerVO> voList = new ArrayList<>();
        for (Banner banner : banners) {
            BannerVO vo = new BannerVO();
            BeanUtils.copyProperties(banner, vo);
            voList.add(vo);
        }

        // 回写Redis
        if (!voList.isEmpty()) {
            try {
                redisUtil.set(CACHE_KEY_BANNER_LIST, voList, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
                log.debug("Banner列表缓存写入成功");
            } catch (Exception e) {
                log.warn("Redis 写入Banner列表缓存失败", e);
            }
        }

        return voList;
    }
}
