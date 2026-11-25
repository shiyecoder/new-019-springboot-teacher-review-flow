package com.review.controller;

import com.review.common.R;
import com.review.entity.SysDict;
import com.review.service.SystemService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 字典：职称级别、材料类别、评审状态等前端下拉项。
 */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    private final SystemService systemService;

    public DictController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/{type}")
    public R<List<SysDict>> dict(@PathVariable String type) {
        return R.ok(systemService.dict(type));
    }
}
