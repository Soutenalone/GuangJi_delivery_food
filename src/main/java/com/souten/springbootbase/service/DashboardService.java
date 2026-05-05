package com.souten.springbootbase.service;

import com.souten.springbootbase.vo.response.DashboardStatsVO;
import com.souten.springbootbase.vo.response.OrderVO;
import com.souten.springbootbase.vo.response.SalesRankVO;
import com.souten.springbootbase.vo.response.SalesTrendVO;
import java.util.List;

public interface DashboardService {

    DashboardStatsVO getStats();

    List<SalesTrendVO> getSalesTrend();

    List<SalesRankVO> getSalesRank();

    List<OrderVO> getRecentOrders();
}
