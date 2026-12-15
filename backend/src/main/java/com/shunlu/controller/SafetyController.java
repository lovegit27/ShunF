package com.shunlu.controller;

import com.shunlu.common.Result;
import com.shunlu.dto.ReportReq;
import com.shunlu.entity.Block;
import com.shunlu.entity.NoShow;
import com.shunlu.entity.Report;
import com.shunlu.service.SafetyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 隐私与安全接口：举报 / 拉黑。
 */
@RestController
@RequestMapping("/api")
public class SafetyController {

    private final SafetyService safetyService;

    public SafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    /** 举报订单另一方（同一单只能举报一次） */
    @PostMapping("/reports")
    public Result<Report> report(@RequestAttribute("uid") Long uid, @Valid @RequestBody ReportReq req) {
        return Result.ok(safetyService.report(uid, req));
    }

    /** 拉黑某人：对方的单不再出现在我的公告板 */
    @PostMapping("/blocks/{userId}")
    public Result<Block> block(@RequestAttribute("uid") Long uid, @PathVariable Long userId) {
        return Result.ok(safetyService.block(uid, userId));
    }

    /** 解除拉黑 */
    @DeleteMapping("/blocks/{userId}")
    public Result<Void> unblock(@RequestAttribute("uid") Long uid, @PathVariable Long userId) {
        safetyService.unblock(uid, userId);
        return Result.ok();
    }

    /** 我拉黑的人 */
    @GetMapping("/blocks/mine")
    public Result<List<Block>> blocks(@RequestAttribute("uid") Long uid) {
        return Result.ok(safetyService.blocks(uid));
    }

    /** 我发出的举报记录 */
    @GetMapping("/reports/mine")
    public Result<List<Report>> myReports(@RequestAttribute("uid") Long uid) {
        return Result.ok(safetyService.myReports(uid));
    }

    /** 我的爽约记录（内部记录，仅本人可见） */
    @GetMapping("/no-shows/mine")
    public Result<List<NoShow>> myNoShows(@RequestAttribute("uid") Long uid) {
        return Result.ok(safetyService.myNoShows(uid));
    }
}
