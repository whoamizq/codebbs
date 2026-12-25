package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.dto.CommentDTO;
import com.whoamizq.codebbs.enums.CommentTypeEnum;
import com.whoamizq.codebbs.enums.NotificationStatusEnum;
import com.whoamizq.codebbs.enums.NotificationTypeEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.CommentExtMapper;
import com.whoamizq.codebbs.mapper.CommentMapper;
import com.whoamizq.codebbs.mapper.NotificationMapper;
import com.whoamizq.codebbs.mapper.QuestionExtMapper;
import com.whoamizq.codebbs.mapper.QuestionMapper;
import com.whoamizq.codebbs.mapper.UserExtMapper;
import com.whoamizq.codebbs.model.Comment;
import com.whoamizq.codebbs.model.CommentExample;
import com.whoamizq.codebbs.model.Notification;
import com.whoamizq.codebbs.model.Question;
import com.whoamizq.codebbs.model.User;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final QuestionMapper questionMapper;
    private final QuestionExtMapper questionExtMapper;
    private final UserExtMapper userExtMapper;
    private final CommentExtMapper commentExtMapper;
    private final NotificationMapper notificationMapper;
    private final EmailService emailService;

    public CommentService(CommentMapper commentMapper,
                          QuestionMapper questionMapper,
                          QuestionExtMapper questionExtMapper,
                          UserExtMapper userExtMapper,
                          CommentExtMapper commentExtMapper,
                          NotificationMapper notificationMapper) {
        this(commentMapper, questionMapper, questionExtMapper, userExtMapper, commentExtMapper, notificationMapper, null);
    }

    @Autowired
    public CommentService(CommentMapper commentMapper,
                          QuestionMapper questionMapper,
                          QuestionExtMapper questionExtMapper,
                          UserExtMapper userExtMapper,
                          CommentExtMapper commentExtMapper,
                          NotificationMapper notificationMapper,
                          EmailService emailService) {
        this.commentMapper = commentMapper;
        this.questionMapper = questionMapper;
        this.questionExtMapper = questionExtMapper;
        this.userExtMapper = userExtMapper;
        this.commentExtMapper = commentExtMapper;
        this.notificationMapper = notificationMapper;
        this.emailService = emailService;
    }

    @Transactional
    public void insert(Comment comment, User commentator) {
        if (comment.getParentId() == null || comment.getParentId() == 0) {
            throw new CustomizeException(CustomizeErrorCode.TARGET_PARAM_NOT_FOUND);
        }
        if (comment.getType() == null || !CommentTypeEnum.isExist(comment.getType())) {
            throw new CustomizeException(CustomizeErrorCode.TYPE_PARAM_WRONG);
        }
        if (comment.getType().equals(CommentTypeEnum.COMMENT.getType())) {
            Comment dbComment = commentMapper.selectByPrimaryKey(comment.getParentId());
            if (dbComment == null) {
                throw new CustomizeException(CustomizeErrorCode.COMMENT_NOT_FOUND);
            }

            Question question = questionMapper.selectByPrimaryKey(dbComment.getParentId());
            if (question == null) {
                throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
            }

            comment.setCommentCount(0);
            commentMapper.insert(comment);

            Comment parentComment = new Comment();
            parentComment.setId(comment.getParentId());
            parentComment.setCommentCount(1);
            commentExtMapper.incCommentCount(parentComment);

            createNotify(comment, dbComment.getCommentator(), commentator.getName(),
                    question.getTitle(), NotificationTypeEnum.REPLY_COMMENT, question.getId());
        } else {
            Question question = questionMapper.selectByPrimaryKey(comment.getParentId());
            if (question == null) {
                throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
            }
            comment.setCommentCount(0);
            commentMapper.insert(comment);
            question.setCommentCount(1);
            questionExtMapper.incCommentCount(question);

            createNotify(comment, question.getCreator(), commentator.getName(),
                    question.getTitle(), NotificationTypeEnum.REPLY_QUESTION, question.getId());
        }
    }

    @Transactional
    public void deleteComment(Long commentId, User operator) {
        if (operator == null) {
            throw new CustomizeException(CustomizeErrorCode.NO_LOGIN);
        }
        Comment comment = commentMapper.selectByPrimaryKey(commentId);
        if (comment == null) {
            throw new CustomizeException(CustomizeErrorCode.COMMENT_NOT_FOUND);
        }
        if (!Objects.equals(comment.getCommentator(), operator.getId()) && !operator.isAdmin()) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
        }

        if (CommentTypeEnum.QUESTION.getType().equals(comment.getType())) {
            commentExtMapper.deleteSubCommentsByParentId(commentId);
            commentMapper.deleteByPrimaryKey(commentId);
            questionExtMapper.decCommentCount(comment.getParentId());
        } else {
            commentMapper.deleteByPrimaryKey(commentId);
            commentExtMapper.decCommentCount(comment.getParentId());
        }
    }

    private void createNotify(Comment comment, Long receiver, String notifierName,
                              String outerTitle, NotificationTypeEnum notificationType, Long outerId) {
        if (receiver.equals(comment.getCommentator())) {
            return;
        }
        Notification notification = new Notification();
        notification.setGmtCreate(System.currentTimeMillis());
        notification.setType(notificationType.getType());
        notification.setOuterid(outerId);
        notification.setNotifier(comment.getCommentator());
        notification.setStatus(NotificationStatusEnum.UNREAD.getStatus());
        notification.setReceiver(receiver);
        notification.setNotifierName(notifierName);
        notification.setOuterTitle(outerTitle);
        notificationMapper.insert(notification);

        if (emailService != null && emailService.isEnabled()) {
            User receiverUser = userExtMapper.selectByIdFull(receiver);
            emailService.sendReplyNotificationEmail(receiverUser, notifierName, outerTitle, outerId);
        }
    }

    public List<CommentDTO> listByTargetId(Long id, CommentTypeEnum typeEnum) {
        CommentExample commentExample = new CommentExample();
        commentExample.createCriteria()
                .andParentIdEqualTo(id)
                .andTypeEqualTo(typeEnum.getType());
        commentExample.setOrderByClause("gmt_create desc");
        List<Comment> comments = commentMapper.selectByExample(commentExample);
        if (comments.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> commentators = comments.stream()
                .map(Comment::getCommentator)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<Long> userIds = new ArrayList<>(commentators);

        Map<Long, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userExtMapper.selectByIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        return comments.stream().map(comment -> {
            CommentDTO commentDTO = new CommentDTO();
            BeanUtils.copyProperties(comment, commentDTO);
            commentDTO.setUser(userMap.get(comment.getCommentator()));
            return commentDTO;
        }).collect(Collectors.toList());
    }
}
