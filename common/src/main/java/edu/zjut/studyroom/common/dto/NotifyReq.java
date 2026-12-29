package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class NotifyReq {
    private Long userId;
    private String type;
    private String title;
    private String content;
    private String priority;
    private String actionUrl;
    /** 幂等键：业务事件唯一标识（如 reservationId:templateCode），重复发送时直接忽略，可空 */
    private String bizKey;
}