package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Resource
    private DashboardService dashboardService;

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result getStats() {
        return Result.success(dashboardService.getStats());
    }

    @GetMapping("/sales-trend")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result getSalesTrend() {
        return Result.success(dashboardService.getSalesTrend());
    }

    @GetMapping("/sales-rank")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result getSalesRank() {
        return Result.success(dashboardService.getSalesRank());
    }

    @GetMapping("/recent-orders")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public Result getRecentOrders() {
        return Result.success(dashboardService.getRecentOrders());
    }
}
