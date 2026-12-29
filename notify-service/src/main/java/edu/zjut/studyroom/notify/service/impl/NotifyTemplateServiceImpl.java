package edu.zjut.studyroom.notify.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.common.dto.NotifyTemplateBatchReq;
import edu.zjut.studyroom.common.dto.NotifyTemplateReq;
import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.result.ErrorCode;
import edu.zjut.studyroom.notify.entity.SysNotifyTemplate;
import edu.zjut.studyroom.notify.mapper.SysNotifyTemplateMapper;
import edu.zjut.studyroom.notify.service.NotifyService;
import edu.zjut.studyroom.notify.service.NotifyTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotifyTemplateServiceImpl implements NotifyTemplateService {

    /** 占位符格式：{参数名}。注意：模板正文里别放 JSON 等花括号内容，会被当成占位符解析。 */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)\\}");

    @Autowired
    private SysNotifyTemplateMapper templateMapper;

    @Autowired
    private NotifyService notifyService;

    @Override
    public void sendByTemplate(NotifyTemplateReq req) {
        if (req.getTemplateCode() == null || req.getTemplateCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "模板编号不能为空");
        }
        SysNotifyTemplate tpl = templateMapper.selectOne(new LambdaQueryWrapper<SysNotifyTemplate>()
                .eq(SysNotifyTemplate::getCode, req.getTemplateCode()));
        if (tpl == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "模板不存在：" + req.getTemplateCode());
        }
        if (tpl.getStatus() != null && tpl.getStatus() == 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "模板已停用：" + req.getTemplateCode());
        }

        Map<String, String> params = req.getParams();
        String title = render(tpl.getTitle(), params);
        String content = render(tpl.getContent(), params);
        String actionUrl = req.getActionUrl() != null ? req.getActionUrl() : render(tpl.getActionUrl(), params);

        NotifyReq notice = new NotifyReq();
        notice.setUserId(req.getUserId());
        notice.setType(tpl.getType() != null ? tpl.getType() : tpl.getCode());
        notice.setTitle(title);
        notice.setContent(content);
        notice.setPriority(tpl.getPriority());
        notice.setActionUrl(actionUrl);
        notice.setBizKey(req.getBizKey());
        notifyService.send(notice);
    }

    @Override
    public void sendByTemplateBatch(NotifyTemplateBatchReq req) {
        if (req.getTemplateCode() == null || req.getTemplateCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "模板编号不能为空");
        }
        if (req.getUserIds() == null || req.getUserIds().isEmpty()) {
            return;
        }
        SysNotifyTemplate tpl = templateMapper.selectOne(new LambdaQueryWrapper<SysNotifyTemplate>()
                .eq(SysNotifyTemplate::getCode, req.getTemplateCode()));
        if (tpl == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "模板不存在：" + req.getTemplateCode());
        }
        if (tpl.getStatus() != null && tpl.getStatus() == 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "模板已停用：" + req.getTemplateCode());
        }

        Map<String, String> params = req.getParams();
        String title = render(tpl.getTitle(), params);
        String content = render(tpl.getContent(), params);
        String actionUrl = req.getActionUrl() != null ? req.getActionUrl() : render(tpl.getActionUrl(), params);

        for (Long userId : req.getUserIds()) {
            if (userId == null) {
                continue;
            }
            NotifyReq notice = new NotifyReq();
            notice.setUserId(userId);
            notice.setType(tpl.getType() != null ? tpl.getType() : tpl.getCode());
            notice.setTitle(title);
            notice.setContent(content);
            notice.setPriority(tpl.getPriority());
            notice.setActionUrl(actionUrl);
            notice.setBizKey(req.getBizKey() != null && !req.getBizKey().isBlank()
                    ? req.getBizKey() + ":" + userId : null);
            notifyService.send(notice);
        }
    }

    @Override
    public List<SysNotifyTemplate> listAll() {
        return templateMapper.selectList(new LambdaQueryWrapper<SysNotifyTemplate>()
                .orderByAsc(SysNotifyTemplate::getId));
    }

    @Override
    public SysNotifyTemplate save(SysNotifyTemplate template) {
        if (template.getCode() == null || template.getCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "模板编号不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        if (template.getId() == null) {
            Long exists = templateMapper.selectCount(new LambdaQueryWrapper<SysNotifyTemplate>()
                    .eq(SysNotifyTemplate::getCode, template.getCode()));
            if (exists != null && exists > 0) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(), "模板编号已存在：" + template.getCode());
            }
            if (template.getStatus() == null) {
                template.setStatus(1);
            }
            template.setCreatedAt(now);
            template.setUpdatedAt(now);
            templateMapper.insert(template);
        } else {
            Long exists = templateMapper.selectCount(new LambdaQueryWrapper<SysNotifyTemplate>()
                    .eq(SysNotifyTemplate::getCode, template.getCode())
                    .ne(SysNotifyTemplate::getId, template.getId()));
            if (exists != null && exists > 0) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(), "模板编号已存在：" + template.getCode());
            }
            template.setUpdatedAt(now);
            templateMapper.updateById(template);
        }
        return template;
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "状态只能为 0 或 1");
        }
        SysNotifyTemplate tpl = templateMapper.selectById(id);
        if (tpl == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "模板不存在");
        }
        tpl.setStatus(status);
        tpl.setUpdatedAt(LocalDateTime.now());
        templateMapper.updateById(tpl);
    }

    /** 把模板里的 {xxx} 替换成参数值；缺少参数时直接报错 */
    private String render(String template, Map<String, String> params) {
        if (template == null || template.isEmpty()) {
            return template;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = params == null ? null : params.get(key);
            if (value == null) {
                throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "模板缺少参数：" + key);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
