package edu.zjut.studyroom.notify.service;

import edu.zjut.studyroom.common.dto.NotifyTemplateBatchReq;
import edu.zjut.studyroom.common.dto.NotifyTemplateReq;
import edu.zjut.studyroom.notify.entity.SysNotifyTemplate;

import java.util.List;

public interface NotifyTemplateService {
    /** 按模板渲染并发送站内信 */
    void sendByTemplate(NotifyTemplateReq req);

    /** 按模板渲染一次，批量发送给多个用户 */
    void sendByTemplateBatch(NotifyTemplateBatchReq req);

    /** 管理：查询全部模板 */
    List<SysNotifyTemplate> listAll();

    /** 管理：新增或修改模板 */
    SysNotifyTemplate save(SysNotifyTemplate template);

    /** 管理：启用/停用模板 */
    void updateStatus(Long id, Integer status);
}
