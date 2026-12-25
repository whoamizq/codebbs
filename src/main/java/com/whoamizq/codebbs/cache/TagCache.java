package com.whoamizq.codebbs.cache;

import com.whoamizq.codebbs.dto.TagDTO;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * International-friendly curated tag catalog for Tech & AI sharing community.
 */
public class TagCache {

    public static List<TagDTO> get() {
        List<TagDTO> tagDTOS = new ArrayList<>();

        TagDTO ai = new TagDTO();
        ai.setCategoryName("tag.cat.ai");
        ai.setTags(Arrays.asList(
                "AI", "AI实践", "LLM", "Prompt", "Agent", "RAG", "MCP", "Coding-AI",
                "Cursor", "Claude", "ChatGPT", "Gemini", "DeepSeek",
                "LangChain", "Dify", "Ollama", "Workflow"
        ));
        tagDTOS.add(ai);

        TagDTO language = new TagDTO();
        language.setCategoryName("tag.cat.lang");
        language.setTags(Arrays.asList(
                "Java", "Python", "Go", "TypeScript", "JavaScript", "Rust",
                "C++", "C#", "Kotlin", "Swift", "SQL", "Shell", "HTML", "CSS"
        ));
        tagDTOS.add(language);

        TagDTO framework = new TagDTO();
        framework.setCategoryName("tag.cat.framework");
        framework.setTags(Arrays.asList(
                "SpringBoot", "SpringCloud", "SpringAI", "MyBatis", "FastAPI",
                "PyTorch", "Vue", "React", "Next.js", "Node.js", "Thymeleaf", "Bootstrap"
        ));
        tagDTOS.add(framework);

        TagDTO infra = new TagDTO();
        infra.setCategoryName("tag.cat.infra");
        infra.setTags(Arrays.asList(
                "MySQL", "PostgreSQL", "Redis", "MongoDB", "Elasticsearch",
                "Milvus", "Docker", "Kubernetes", "Linux", "Nginx", "MinIO", "S3"
        ));
        tagDTOS.add(infra);

        TagDTO tools = new TagDTO();
        tools.setCategoryName("tag.cat.tools");
        tools.setTags(Arrays.asList(
                "Best-Practice", "Debugging", "Architecture", "Performance", "OpenSource",
                "Git", "GitHub", "Maven", "IDEA", "VSCode", "Q&A",
                "经验分享", "踩坑记录", "问题求助"
        ));
        tagDTOS.add(tools);

        return tagDTOS;
    }

    public static String filterInvalid(String tags) {
        if (StringUtils.isBlank(tags)) {
            return "";
        }
        String[] split = StringUtils.split(tags, ",");
        Set<String> validTags = get().stream()
                .flatMap(tag -> tag.getTags().stream())
                .collect(Collectors.toSet());

        return Arrays.stream(split)
                .map(String::trim)
                .filter(t -> StringUtils.isBlank(t) || !validTags.contains(t))
                .collect(Collectors.joining(","));
    }
}
