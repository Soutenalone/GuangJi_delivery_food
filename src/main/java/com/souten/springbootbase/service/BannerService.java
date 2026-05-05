package com.souten.springbootbase.service;

import com.souten.springbootbase.vo.response.BannerVO;

import java.util.List;

public interface BannerService {

    List<BannerVO> getBannerList();
}
