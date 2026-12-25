package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.dto.CommunityStatsDTO;
import com.whoamizq.codebbs.dto.ContributorDTO;
import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.dto.QuestionQueryDTO;
import com.whoamizq.codebbs.dto.UserProfileStatsDTO;
import com.whoamizq.codebbs.enums.CategoryEnum;
import com.whoamizq.codebbs.enums.SortEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.CommentExtMapper;
import com.whoamizq.codebbs.mapper.QuestionExtMapper;
import com.whoamizq.codebbs.mapper.QuestionMapper;
import com.whoamizq.codebbs.mapper.QuestionReactionMapper;
import com.whoamizq.codebbs.mapper.UserExtMapper;
import com.whoamizq.codebbs.model.Question;
import com.whoamizq.codebbs.model.QuestionExample;
import com.whoamizq.codebbs.model.QuestionReaction;
import com.whoamizq.codebbs.model.User;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QuestionService {

    private final QuestionMapper questionMapper;
    private final UserExtMapper userExtMapper;
    private final QuestionExtMapper questionExtMapper;
    private final QuestionReactionMapper questionReactionMapper;
    private final CommentExtMapper commentExtMapper;

    public QuestionService(QuestionMapper questionMapper,
                           UserExtMapper userExtMapper,
                           QuestionExtMapper questionExtMapper,
                           QuestionReactionMapper questionReactionMapper) {
        this(questionMapper, userExtMapper, questionExtMapper, questionReactionMapper, null);
    }

    @Autowired
    public QuestionService(QuestionMapper questionMapper,
                           UserExtMapper userExtMapper,
                           QuestionExtMapper questionExtMapper,
                           QuestionReactionMapper questionReactionMapper,
                           CommentExtMapper commentExtMapper) {
        this.questionMapper = questionMapper;
        this.userExtMapper = userExtMapper;
        this.questionExtMapper = questionExtMapper;
        this.questionReactionMapper = questionReactionMapper;
        this.commentExtMapper = commentExtMapper;
    }

    public PaginationDTO<QuestionDTO> list(Integer page, Integer size, String search, String tag, String category, String sort) {
        int safeSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        int safePage = (page == null || page < 1) ? 1 : page;

        String sanitizedSearch = sanitizeRegexpQuery(search, " ");
        QuestionQueryDTO queryDTO = new QuestionQueryDTO();
        queryDTO.setSearch(sanitizedSearch);
        if (StringUtils.isNotBlank(tag)) {
            queryDTO.setTag(sanitizeRegexpToken(tag));
        }
        if (CategoryEnum.isValid(category)) {
            queryDTO.setCategory(category.trim().toLowerCase());
        }

        if ("featured".equalsIgnoreCase(sort)) {
            queryDTO.setSort("featured");
        } else {
            for (SortEnum sortEnum : SortEnum.values()) {
                if (sortEnum.name().equalsIgnoreCase(sort)) {
                    queryDTO.setSort(sortEnum.name().toLowerCase());
                    if (sortEnum == SortEnum.HOT7) {
                        queryDTO.setTime(System.currentTimeMillis() - 1000L * 60 * 60 * 24 * 7);
                    } else if (sortEnum == SortEnum.HOT30) {
                        queryDTO.setTime(System.currentTimeMillis() - 1000L * 60 * 60 * 24 * 30);
                    }
                    break;
                }
            }
        }

        PaginationDTO<QuestionDTO> paginationDTO = new PaginationDTO<>();
        Integer totalCount = questionExtMapper.countBySearch(queryDTO);
        int count = totalCount == null ? 0 : totalCount;
        int totalPage = count == 0 ? 0 : (count + safeSize - 1) / safeSize;

        if (totalPage > 0 && safePage > totalPage) {
            safePage = totalPage;
        }
        paginationDTO.setPagination(totalPage, safePage);
        if (totalPage == 0) {
            paginationDTO.setData(Collections.emptyList());
            return paginationDTO;
        }

        int offset = safeSize * (safePage - 1);
        queryDTO.setSize(safeSize);
        queryDTO.setPage(offset);
        List<Question> questions = questionExtMapper.selectBySearch(queryDTO);
        paginationDTO.setData(toQuestionDTOs(questions));
        return paginationDTO;
    }

    public PaginationDTO<QuestionDTO> list(Long userId, Integer page, Integer size) {
        int safeSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        int safePage = (page == null || page < 1) ? 1 : page;

        PaginationDTO<QuestionDTO> paginationDTO = new PaginationDTO<>();
        QuestionExample countExample = new QuestionExample();
        countExample.createCriteria().andCreatorEqualTo(userId);
        int totalCount = (int) questionMapper.countByExample(countExample);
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
        List<Question> questions = questionExtMapper.selectByCreator(userId, offset, safeSize);
        paginationDTO.setData(toQuestionDTOs(questions));
        return paginationDTO;
    }

    public PaginationDTO<QuestionDTO> listBookmarks(Long userId, Integer page, Integer size) {
        int safeSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        int safePage = (page == null || page < 1) ? 1 : page;

        PaginationDTO<QuestionDTO> paginationDTO = new PaginationDTO<>();
        int totalCount = (int) questionReactionMapper.countBookmarkedQuestions(userId);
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
        List<Long> ids = questionReactionMapper.selectBookmarkedQuestionIds(userId, offset, safeSize);
        if (ids.isEmpty()) {
            paginationDTO.setData(Collections.emptyList());
            return paginationDTO;
        }
        List<Question> fetched = questionExtMapper.selectByIds(ids);
        Map<Long, Question> byId = fetched.stream().collect(Collectors.toMap(Question::getId, Function.identity(), (a, b) -> a));
        List<Question> ordered = ids.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toList());
        paginationDTO.setData(toQuestionDTOs(ordered));
        return paginationDTO;
    }

    public List<QuestionDTO> selectTopHot(int limit) {
        List<Question> top = questionExtMapper.selectTopHot(limit);
        return toQuestionDTOs(top);
    }

    public List<QuestionDTO> listLatestForFeed(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 5000));
        List<Question> latest = questionExtMapper.selectLatestForFeed(safeLimit);
        return latest.stream().map(q -> {
            QuestionDTO dto = new QuestionDTO();
            BeanUtils.copyProperties(q, dto);
            return dto;
        }).collect(Collectors.toList());
    }

    public List<ContributorDTO> selectTopContributors(int limit) {
        List<ContributorDTO> rows = questionExtMapper.selectTopContributors(limit);
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = rows.stream()
                .map(ContributorDTO::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, User> userMap = userExtMapper.selectByIds(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        for (ContributorDTO row : rows) {
            row.setUser(userMap.getOrDefault(row.getUserId(), fallbackUser()));
        }
        return rows;
    }

    public CommunityStatsDTO getCommunityStats() {
        CommunityStatsDTO stats = new CommunityStatsDTO();
        long startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        stats.setTotalQuestions(questionExtMapper.countAllQuestions());
        stats.setTodayQuestions(questionExtMapper.countTodayQuestions(startOfToday));
        stats.setTotalComments(questionExtMapper.countAllComments());
        stats.setTotalUsers(userExtMapper.countAllUsers());
        return stats;
    }

    public UserProfileStatsDTO getAuthorStats(Long userId) {
        UserProfileStatsDTO stats = questionExtMapper.selectAuthorStats(userId);
        return stats != null ? stats : new UserProfileStatsDTO();
    }

    public QuestionDTO getById(Long id) {
        Question question = questionExtMapper.selectFullById(id);
        if (question == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        QuestionDTO questionDTO = new QuestionDTO();
        BeanUtils.copyProperties(question, questionDTO);
        User user = userExtMapper.selectByIdFull(question.getCreator());
        questionDTO.setUser(user != null ? user : fallbackUser());
        return questionDTO;
    }

    public void createOrUpdate(Question question, User currentUser) {
        long now = System.currentTimeMillis();
        String safeCategory = CategoryEnum.of(question.getCategory()).getCode();
        question.setCategory(safeCategory);

        if (question.getId() == null) {
            question.setCreator(currentUser.getId());
            question.setGmtCreate(now);
            question.setGmtModified(now);
            question.setViewCount(0);
            question.setLikeCount(0);
            question.setCommentCount(0);
            question.setPinned(false);
            question.setFeatured(false);
            questionExtMapper.insertFull(question);
        } else {
            Question existing = questionExtMapper.selectFullById(question.getId());
            if (existing == null) {
                throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
            }
            if (!Objects.equals(existing.getCreator(), currentUser.getId()) && !currentUser.isAdmin()) {
                throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
            }
            question.setGmtModified(now);
            int updated = questionExtMapper.updateContent(question);
            if (updated != 1) {
                throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
            }
        }
    }

    public void incview(Long id) {
        Question question = new Question();
        question.setId(id);
        question.setViewCount(1);
        questionExtMapper.incView(question);
    }

    @Transactional
    public Map<String, Object> toggleLike(Long questionId, Long userId) {
        Question existing = questionExtMapper.selectFullById(questionId);
        if (existing == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        boolean alreadyLiked = questionReactionMapper.countByUserAndQuestionAndType(
                userId, questionId, QuestionReaction.TYPE_LIKE) > 0;
        boolean nowLiked;
        if (alreadyLiked) {
            questionReactionMapper.deleteByUserAndQuestionAndType(userId, questionId, QuestionReaction.TYPE_LIKE);
            questionExtMapper.updateLikeCountDelta(questionId, -1);
            nowLiked = false;
        } else {
            QuestionReaction reaction = new QuestionReaction();
            reaction.setUserId(userId);
            reaction.setQuestionId(questionId);
            reaction.setType(QuestionReaction.TYPE_LIKE);
            reaction.setGmtCreate(System.currentTimeMillis());
            questionReactionMapper.insert(reaction);
            questionExtMapper.updateLikeCountDelta(questionId, 1);
            nowLiked = true;
        }
        Question refreshed = questionExtMapper.selectFullById(questionId);
        int count = refreshed != null && refreshed.getLikeCount() != null ? refreshed.getLikeCount() : 0;
        return Map.of("liked", nowLiked, "count", count);
    }

    @Transactional
    public Map<String, Object> toggleBookmark(Long questionId, Long userId) {
        Question existing = questionExtMapper.selectFullById(questionId);
        if (existing == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        boolean alreadyBookmarked = questionReactionMapper.countByUserAndQuestionAndType(
                userId, questionId, QuestionReaction.TYPE_BOOKMARK) > 0;
        boolean nowBookmarked;
        if (alreadyBookmarked) {
            questionReactionMapper.deleteByUserAndQuestionAndType(userId, questionId, QuestionReaction.TYPE_BOOKMARK);
            nowBookmarked = false;
        } else {
            QuestionReaction reaction = new QuestionReaction();
            reaction.setUserId(userId);
            reaction.setQuestionId(questionId);
            reaction.setType(QuestionReaction.TYPE_BOOKMARK);
            reaction.setGmtCreate(System.currentTimeMillis());
            questionReactionMapper.insert(reaction);
            nowBookmarked = true;
        }
        return Map.of("bookmarked", nowBookmarked);
    }

    public boolean hasReacted(Long userId, Long questionId, int type) {
        if (userId == null || questionId == null) {
            return false;
        }
        return questionReactionMapper.countByUserAndQuestionAndType(userId, questionId, type) > 0;
    }

    public void togglePinned(Long questionId) {
        Question existing = questionExtMapper.selectFullById(questionId);
        if (existing == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        boolean next = !Boolean.TRUE.equals(existing.getPinned());
        questionExtMapper.updateModeration(questionId, next, null);
    }

    public void toggleFeatured(Long questionId) {
        Question existing = questionExtMapper.selectFullById(questionId);
        if (existing == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        boolean next = !Boolean.TRUE.equals(existing.getFeatured());
        questionExtMapper.updateModeration(questionId, null, next);
    }

    @Transactional
    public void deleteQuestion(Long questionId, User operator) {
        Question existing = questionExtMapper.selectFullById(questionId);
        if (existing == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        if (operator == null || (!Objects.equals(existing.getCreator(), operator.getId()) && !operator.isAdmin())) {
            throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
        }
        if (commentExtMapper != null) {
            commentExtMapper.deleteSubCommentsByQuestionId(questionId);
            commentExtMapper.deleteTopCommentsByQuestionId(questionId);
        }
        questionReactionMapper.deleteByQuestionId(questionId);
        questionExtMapper.deleteById(questionId);
    }

    public List<QuestionDTO> selectRelated(QuestionDTO queryDTO) {
        if (StringUtils.isBlank(queryDTO.getTag())) {
            return Collections.emptyList();
        }
        String regexpTag = sanitizeRegexpQuery(queryDTO.getTag(), ",");
        if (StringUtils.isBlank(regexpTag)) {
            return Collections.emptyList();
        }
        Question question = new Question();
        question.setId(queryDTO.getId());
        question.setTag(regexpTag);

        List<Question> questions = questionExtMapper.selectRelated(question);
        return questions.stream().map(q -> {
            QuestionDTO dto = new QuestionDTO();
            BeanUtils.copyProperties(q, dto);
            return dto;
        }).collect(Collectors.toList());
    }

    private List<QuestionDTO> toQuestionDTOs(List<Question> questions) {
        if (questions == null || questions.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> creatorIds = questions.stream()
                .map(Question::getCreator)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = Collections.emptyMap();
        if (!creatorIds.isEmpty()) {
            List<User> users = userExtMapper.selectByIds(new ArrayList<>(creatorIds));
            userMap = users.stream().collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        }

        Map<Long, User> finalUserMap = userMap;
        return questions.stream().map(question -> {
            QuestionDTO dto = new QuestionDTO();
            BeanUtils.copyProperties(question, dto);
            dto.setUser(finalUserMap.getOrDefault(question.getCreator(), fallbackUser()));
            return dto;
        }).collect(Collectors.toList());
    }

    private User fallbackUser() {
        User u = new User();
        u.setName("Anonymous");
        u.setAvatarUrl("/images/default-avatar.png");
        u.setRole("USER");
        return u;
    }

    private String sanitizeRegexpQuery(String raw, String delimiter) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String[] parts = StringUtils.split(raw, delimiter);
        String joined = Arrays.stream(parts)
                .map(this::sanitizeRegexpToken)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("|"));
        return StringUtils.isBlank(joined) ? null : joined;
    }

    private String sanitizeRegexpToken(String token) {
        if (token == null) {
            return "";
        }
        return token.replaceAll("[+*?^$()\\[\\]{}|\\\\]", "").trim();
    }
}
