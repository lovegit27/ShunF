package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.entity.Stall;
import com.shunlu.mapper.StallMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stalls")
public class StallController {

    private final StallMapper stallMapper;

    public StallController(StallMapper stallMapper) {
        this.stallMapper = stallMapper;
    }

    @GetMapping
    public Result<List<Stall>> list() {
        return Result.ok(stallMapper.selectList(null));
    }
}
