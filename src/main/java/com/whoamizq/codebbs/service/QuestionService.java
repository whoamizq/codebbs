package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.dto.PaginationDTO;
import com.whoamizq.codebbs.dto.QuestionDTO;
import com.whoamizq.codebbs.dto.QuestionQueryDTO;
import com.whoamizq.codebbs.enums.SortEnum;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.mapper.QuestionExtMapper;
import com.whoamizq.codebbs.mapper.QuestionMapper;
import com.whoamizq.codebbs.mapper.UserMapper;
import com.whoamizq.codebbs.model.Question;
import com.whoamizq.codebbs.model.QuestionExample;
import com.whoamizq.codebbs.model.User;
import com.whoamizq.codebbs.model.UserExample;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.session.RowBounds;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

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
    private final UserMapper userMapper;
    private final QuestionExtMapper questionExtMapper;

    public QuestionService(QuestionMapper questionMapper, UserMapper userMapper, QuestionExtMapper questionExtMapper) {
        this.questionMapper = questionMapper;
        this.userMapper = userMapper;
        this.questionExtMapper = questionExtMapper;
    }

    public PaginationDTO<QuestionDTO> list(Integer page, Integer size, String search, String tag, String sort) {
        int safeSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        int safePage = (page == null || page < 1) ? 1 : page;

        String sanitizedSearch = sanitizeRegexpQuery(search, " ");
        QuestionQueryDTO queryDTO = new QuestionQueryDTO();
        queryDTO.setSearch(sanitizedSearch);
        if (StringUtils.isNotBlank(tag)) {
            queryDTO.setTag(sanitizeRegexpToken(tag));
        }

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
        QuestionExample example = new QuestionExample();
        example.createCriteria().andCreatorEqualTo(userId);
        example.setOrderByClause("gmt_create desc");
        List<Question> questions = questionMapper.selectByExampleWithRowbounds(example, new RowBounds(offset, safeSize));
        paginationDTO.setData(toQuestionDTOs(questions));
        return paginationDTO;
    }

    public QuestionDTO getById(Long id) {
        Question question = questionMapper.selectByPrimaryKey(id);
        if (question == null) {
            throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
        }
        QuestionDTO questionDTO = new QuestionDTO();
        BeanUtils.copyProperties(question, questionDTO);
        User user = userMapper.selectByPrimaryKey(question.getCreator());
        questionDTO.setUser(user != null ? user : fallbackUser());
        return questionDTO;
    }

    public void createOrUpdate(Question question, Long currentUserId) {
        long now = System.currentTimeMillis();
        if (question.getId() == null) {
            question.setCreator(currentUserId);
            question.setGmtCreate(now);
            question.setGmtModified(now);
            question.setViewCount(0);
            question.setLikeCount(0);
            question.setCommentCount(0);
            questionMapper.insert(question);
        } else {
            Question existing = questionMapper.selectByPrimaryKey(question.getId());
            if (existing == null) {
                throw new CustomizeException(CustomizeErrorCode.QUESTION_NOT_FOUND);
            }
            if (!Objects.equals(existing.getCreator(), currentUserId)) {
                throw new CustomizeException(CustomizeErrorCode.INVALID_OPERATION);
            }
            Question updateQuestion = new Question();
            updateQuestion.setId(question.getId());
            updateQuestion.setGmtModified(now);
            updateQuestion.setTitle(question.getTitle());
            updateQuestion.setDescription(question.getDescription());
            updateQuestion.setTag(question.getTag());
            int updated = questionMapper.updateByPrimaryKeySelective(updateQuestion);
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
            UserExample userExample = new UserExample();
            userExample.createCriteria().andIdIn(new ArrayList<>(creatorIds));
            List<User> users = userMapper.selectByExample(userExample);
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
        u.setName("匿名用户");
        u.setAvatarUrl("/images/default-avatar.png");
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
