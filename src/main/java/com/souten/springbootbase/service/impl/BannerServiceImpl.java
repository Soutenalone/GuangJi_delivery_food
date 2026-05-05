package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.Banner;
import com.souten.springbootbase.mapper.BannerMapper;
import com.souten.springbootbase.service.BannerService;
import com.souten.springbootbase.vo.response.BannerVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@Service
public class BannerServiceImpl implements BannerService {

    @Resource
    private BannerMapper bannerMapper;

    @Override
    public List<BannerVO> getBannerList() {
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
        return voList;
    }
}
