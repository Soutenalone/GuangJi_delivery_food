package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.request.GoodsAddVO;
import com.souten.springbootbase.vo.request.GoodsEditVO;
import com.souten.springbootbase.vo.response.CategoryVO;
import com.souten.springbootbase.vo.response.GoodsVO;
import java.util.List;

public interface GoodsService {

    Page<GoodsVO> getGoodsList(Integer pageNum, Integer pageSize, String goodsName, Long categoryId, Integer status, Integer isHot, String sortBy);

    GoodsVO getGoodsById(Long id);

    void addGoods(GoodsAddVO vo);

    void editGoods(GoodsEditVO vo);

    void deleteGoods(Long id);

    void batchUpdateStatus(List<Long> ids, Integer status);

    void batchUpdateHot(List<Long> ids, Integer isHot);

    List<CategoryVO> getCategoryList();
}
