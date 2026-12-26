package edu.zjut.studyroom.notify.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.notify.entity.SysNotifyTemplate;
import edu.zjut.studyroom.notify.service.NotifyTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 模板管理接口：列表、新增/修改、启用/停用。
 */
@RestController
@RequestMapping("/notify/template")
public class NotifyTemplateController {

    @Autowired
    private NotifyTemplateService notifyTemplateService;

    @GetMapping("/list")
    public Result<List<SysNotifyTemplate>> list() {
        return Result.ok(notifyTemplateService.listAll());
    }

    @PostMapping("/save")
    public Result<SysNotifyTemplate> save(@RequestBody SysNotifyTemplate template) {
        return Result.ok(notifyTemplateService.save(template));
    }

    @PostMapping("/{id}/status")
    public Result<Void> status(@PathVariable("id") Long id, @RequestParam("status") Integer status) {
        notifyTemplateService.updateStatus(id, status);
        return Result.ok();
    }
}
