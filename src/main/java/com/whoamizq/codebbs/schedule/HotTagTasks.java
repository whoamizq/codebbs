package com.whoamizq.codebbs.schedule;

import com.whoamizq.codebbs.cache.HotTagCache;
import com.whoamizq.codebbs.mapper.QuestionMapper;
import com.whoamizq.codebbs.model.Question;
import com.whoamizq.codebbs.model.QuestionExample;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.session.RowBounds;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class HotTagTasks {

    private final QuestionMapper questionMapper;
    private final HotTagCache hotTagCache;

    public HotTagTasks(QuestionMapper questionMapper, HotTagCache hotTagCache) {
        this.questionMapper = questionMapper;
        this.hotTagCache = hotTagCache;
    }

    @Scheduled(fixedRate = 1000 * 60 * 60 * 3)
    public void hotTagSchedule() {
        int offset = 0;
        int limit = 50;
        log.debug("hotTagSchedule start {}", Instant.now());
        List<Question> list = new ArrayList<>();
        Map<String, Integer> priorities = new HashMap<>();

        while (offset == 0 || list.size() == limit) {
            list = questionMapper.selectByExampleWithRowbounds(new QuestionExample(), new RowBounds(offset, limit));
            for (Question question : list) {
                if (StringUtils.isBlank(question.getTag())) {
                    continue;
                }
                int commentWeight = question.getCommentCount() != null ? question.getCommentCount() : 0;
                String[] tags = StringUtils.split(question.getTag(), ",");
                for (String rawTag : tags) {
                    String tag = rawTag.trim();
                    if (StringUtils.isNotBlank(tag)) {
                        priorities.merge(tag, 5 + commentWeight, Integer::sum);
                    }
                }
            }
            offset += limit;
        }
        hotTagCache.updateTags(priorities);
        log.debug("hotTagSchedule completed with {} hot tags", hotTagCache.getHots().size());
    }
}
