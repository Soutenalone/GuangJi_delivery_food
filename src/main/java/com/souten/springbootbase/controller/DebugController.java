package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.AiFaq;
import com.souten.springbootbase.mapper.AiFaqMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class DebugController {

    @Resource
    private AiFaqMapper aiFaqMapper;

    @GetMapping("/debug/faq")
    public Map<String, Object> getFaqDebug() {
        Map<String, Object> result = new HashMap<>();
        LambdaQueryWrapper<AiFaq> query = new LambdaQueryWrapper<>();
        query.eq(AiFaq::getDeleted, 0);
        List<AiFaq> faqs = aiFaqMapper.selectList(query);
        result.put("count", faqs.size());
        result.put("data", faqs);
        return result;
    }
}
