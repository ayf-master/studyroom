package edu.zjut.studyroom.notify.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.notify.dto.NoticeVO;
import edu.zjut.studyroom.notify.dto.PageResult;
import edu.zjut.studyroom.notify.service.NotifyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notify")
public class NotifyController {

    @Autowired
    private NotifyService notifyService;

    @GetMapping("/messages")
    public Result<PageResult<NoticeVO>> messages(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer read,
            @RequestParam(required = false) Boolean top) {
        return Result.ok(notifyService.pageList(userId, page, size, read, top));
    }

    @GetMapping("/messages/unread-count")
    public Result<Integer> unreadCount(@RequestHeader("X-User-Id") Long userId) {
        return Result.ok(notifyService.unreadCount(userId));
    }

    @PostMapping("/messages/{id}/read")
    public Result<Void> read(@RequestHeader("X-User-Id") Long userId, @PathVariable("id") Long id) {
        notifyService.markRead(userId, id);
        return Result.ok();
    }

    @PostMapping("/messages/read-all")
    public Result<Void> readAll(@RequestHeader("X-User-Id") Long userId) {
        notifyService.markAllRead(userId);
        return Result.ok();
    }

    @GetMapping("/strong-remind")
    public Result<List<NoticeVO>> strongRemind(@RequestHeader("X-User-Id") Long userId) {
        return Result.ok(notifyService.listStrongRemind(userId));
    }
}
