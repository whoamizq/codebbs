package com.whoamizq.codebbs.service;

import com.whoamizq.codebbs.cache.TagCache;
import com.whoamizq.codebbs.dto.TagDTO;
import com.whoamizq.codebbs.mapper.CommunityTagMapper;
import com.whoamizq.codebbs.model.CommunityTag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Database-backed tag catalog with lightweight in-memory caching and fallback to {@link TagCache}.
 */
@Service
@Slf4j
public class TagService {

    public static final List<String> CATEGORY_KEYS = List.of(
            "tag.cat.ai",
            "tag.cat.lang",
            "tag.cat.framework",
            "tag.cat.infra",
            "tag.cat.tools"
    );

    private final CommunityTagMapper communityTagMapper;
    private volatile List<TagDTO> cachedGroups;
    private volatile Set<String> cachedValidNames;

    public TagService(CommunityTagMapper communityTagMapper) {
        this.communityTagMapper = communityTagMapper;
    }

    public List<TagDTO> listGroupedTags() {
        List<TagDTO> snapshot = cachedGroups;
        if (snapshot != null) {
            return snapshot;
        }
        List<CommunityTag> rows = loadAllSafe();
        if (rows.isEmpty()) {
            return TagCache.get();
        }

        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (String key : CATEGORY_KEYS) {
            grouped.put(key, new ArrayList<>());
        }
        for (CommunityTag row : rows) {
            String cat = CATEGORY_KEYS.contains(row.getCategoryKey()) ? row.getCategoryKey() : "tag.cat.tools";
            grouped.computeIfAbsent(cat, k -> new ArrayList<>()).add(row.getName());
        }

        List<TagDTO> result = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                TagDTO dto = new TagDTO();
                dto.setCategoryName(entry.getKey());
                dto.setTags(Collections.unmodifiableList(entry.getValue()));
                result.add(dto);
            }
        }
        List<TagDTO> immutable = Collections.unmodifiableList(result);
        cachedGroups = immutable;
        cachedValidNames = rows.stream().map(CommunityTag::getName).collect(Collectors.toUnmodifiableSet());
        return immutable;
    }

    public List<CommunityTag> listAllTags() {
        return loadAllSafe();
    }

    public List<String> getAllTagNames() {
        return listGroupedTags().stream()
                .flatMap(g -> g.getTags().stream())
                .collect(Collectors.toList());
    }

    public List<String> getDefaultPopularTags(int limit) {
        List<String> all = getAllTagNames();
        return all.subList(0, Math.min(Math.max(1, limit), all.size()));
    }

    public String filterInvalid(String tags) {
        if (StringUtils.isBlank(tags)) {
            return "";
        }
        Set<String> valid = cachedValidNames;
        if (valid == null) {
            listGroupedTags();
            valid = cachedValidNames;
        }
        if (valid == null || valid.isEmpty()) {
            return TagCache.filterInvalid(tags);
        }
        Set<String> finalValid = valid;
        String[] split = StringUtils.split(tags, ",");
        return Arrays.stream(split)
                .map(String::trim)
                .filter(t -> StringUtils.isBlank(t) || !finalValid.contains(t))
                .collect(Collectors.joining(","));
    }

    public String addTag(String rawName, String categoryKey, Integer sortOrder) {
        String name = StringUtils.trimToEmpty(rawName);
        if (StringUtils.isBlank(name) || name.length() > 32 || name.contains(",") || name.contains("，")) {
            return "msg.admin.tag.invalid";
        }
        String safeCategory = CATEGORY_KEYS.contains(categoryKey) ? categoryKey : "tag.cat.ai";
        if (communityTagMapper.selectByName(name) != null) {
            return "msg.admin.tag.duplicate";
        }
        CommunityTag tag = new CommunityTag();
        tag.setName(name);
        tag.setCategoryKey(safeCategory);
        tag.setSortOrder(sortOrder != null ? sortOrder : 100);
        tag.setGmtCreate(System.currentTimeMillis());
        communityTagMapper.insert(tag);
        evictCache();
        return null;
    }

    public void deleteTag(Long id) {
        if (id == null) {
            return;
        }
        communityTagMapper.deleteById(id);
        evictCache();
    }

    public void evictCache() {
        cachedGroups = null;
        cachedValidNames = null;
    }

    private List<CommunityTag> loadAllSafe() {
        try {
            List<CommunityTag> list = communityTagMapper.selectAllOrdered();
            return list != null ? list : Collections.emptyList();
        } catch (Exception e) {
            log.warn("Failed to load tags from database, falling back to static TagCache: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
