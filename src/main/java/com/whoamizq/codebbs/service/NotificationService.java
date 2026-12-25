package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.dto.NotificationDTO;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.enums.NotificationStatusEnum;
import com.whoamizq.codebbs.enums.NotificationTypeEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.NotificationMapper;
import com.whoamizq.codebbs.model.Notification;
import com.whoamizq.codebbs.model.NotificationExample;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.utils.I18nUtil;
import org.apache.ibatis.session.RowBounds;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;
    private final I18nUtil i18nUtil;

    public NotificationService(NotificationMapper notificationMapper, I18nUtil i18nUtil) {
        this.notificationMapper = notificationMapper;
        this.i18nUtil = i18nUtil;
    }

    public PaginationDTO<NotificationDTO> list(Long userId, Integer page, Integer size) {
        int safeSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        int safePage = (page == null || page < 1) ? 1 : page;

        PaginationDTO<NotificationDTO> paginationDTO = new PaginationDTO<>();
        NotificationExample countExample = new NotificationExample();
        countExample.createCriteria().andReceiverEqualTo(userId);
        Long rawCount = notificationMapper.countByExample(countExample);
        int totalCount = rawCount == null ? 0 : Math.toIntExact(rawCount);
        int totalPage = totalCount == 0 ? 0 : (totalCount + safeSize - 1) / safeSize;

        if (totalPage > 0 && safePage > totalPage) {
            safePage = totalPage;
        }
        paginationDTO.setPagination(totalPage, safePage);
        if (totalPage == 0) {
            paginationDTO.setData(Collections.emptyList());
            return paginationDTO;
        }

        int offset = safeSize * (safePage - 1);
        NotificationExample example = new NotificationExample();
        example.createCriteria().andReceiverEqualTo(userId);
        example.setOrderByClause("gmt_create desc");
        List<Notification> notifications = notificationMapper.selectByExampleWithRowbounds(example, new RowBounds(offset, safeSize));
        if (notifications.isEmpty()) {
            paginationDTO.setData(Collections.emptyList());
            return paginationDTO;
        }

        List<NotificationDTO> notificationDTOS = new ArrayList<>();
        for (Notification notification : notifications) {
            NotificationDTO dto = new NotificationDTO();
            BeanUtils.copyProperties(notification, dto);
            dto.setTypeName(i18nUtil.get(NotificationTypeEnum.messageKeyOfType(notification.getType())));
            notificationDTOS.add(dto);
        }
        paginationDTO.setData(notificationDTOS);
        return paginationDTO;
    }

    public Long unreadCount(Long userId) {
        NotificationExample notificationExample = new NotificationExample();
        notificationExample.createCriteria()
                .andReceiverEqualTo(userId)
                .andStatusEqualTo(NotificationStatusEnum.UNREAD.getStatus());
        return notificationMapper.countByExample(notificationExample);
    }

    public NotificationDTO read(Long id, User user) {
        Notification notification = notificationMapper.selectByPrimaryKey(id);
        if (notification == null) {
            throw new CustomizeException(CustomizeErrorCode.NOTIFICATION_NOT_FOUND);
        }
        if (!Objects.equals(notification.getReceiver(), user.getId())) {
            throw new CustomizeException(CustomizeErrorCode.READ_NOTIFICATION_FAIL);
        }

        notification.setStatus(NotificationStatusEnum.READ.getStatus());
        notificationMapper.updateByPrimaryKey(notification);

        NotificationDTO notificationDTO = new NotificationDTO();
        BeanUtils.copyProperties(notification, notificationDTO);
        notificationDTO.setTypeName(i18nUtil.get(NotificationTypeEnum.messageKeyOfType(notification.getType())));
        return notificationDTO;
    }
}
