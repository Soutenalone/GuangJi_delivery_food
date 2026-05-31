package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.service.VectorSyncService;
import com.souten.springbootbase.service.GoodsPriceMemoryService;
import com.souten.springbootbase.vo.request.AiFaqAddVO;
import com.souten.springbootbase.vo.request.AiFaqEditVO;
import com.souten.springbootbase.vo.response.AiFaqVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/faq")
public class AiFaqManageController {

    @Resource
    private AiChatService aiChatService;

    @Resource
    private VectorSyncService vectorSyncService;

    @Resource
    private GoodsPriceMemoryService goodsPriceMemoryService;

    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'GUEST_ADMIN')")
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String category) {
        Page<AiFaqVO> page = aiChatService.getFaqList(pageNum, pageSize, category);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());
        result.put("total", page.getTotal());
        return Result.success(result);
    }

    @PostMapping("/add")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> add(@RequestBody AiFaqAddVO vo) {
        aiChatService.addFaq(vo);
        return Result.success();
    }

    @PutMapping("/edit")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> edit(@RequestBody AiFaqEditVO vo) {
        aiChatService.editFaq(vo);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        aiChatService.deleteFaq(id);
        return Result.success();
    }

    /**
     * 手动同步 goods + category 表的向量。
     * 仅 SUPER_ADMIN 可用。
     * 增量同步：已有向量的记录跳过，仅补充新增/变更的记录。
     */
    @PostMapping("/knowledge/sync-goods")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<String> syncGoodsVector() {
        try {
            vectorSyncService.syncGoodsAndCategory();
            return Result.success("goods + category 向量同步完成");
        } catch (Exception e) {
            return Result.error(500, "向量同步失败: " + e.getMessage());
        }
    }

    /**
     * 手动同步 FAQ 表的向量。
     * 仅 SUPER_ADMIN 可用。
     * 增量同步：已有向量的记录跳过，仅补充新增/变更的记录。
     */
    @PostMapping("/knowledge/sync-faq")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<String> syncFaqVector() {
        try {
            vectorSyncService.syncFaq();
            return Result.success("FAQ 向量同步完成");
        } catch (Exception e) {
            return Result.error(500, "向量同步失败: " + e.getMessage());
        }
    }

    /**
     * 刷新 JVM 内存中的菜品实时数据（价格/上下架状态）。
     * 仅 SUPER_ADMIN 可用。
     */
    @PostMapping("/knowledge/refresh-memory")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<String> refreshMemory() {
        goodsPriceMemoryService.refresh();
        return Result.success("JVM 内存数据已刷新，当前 " + goodsPriceMemoryService.getAll().size() + " 条在售菜品");
    }
}
