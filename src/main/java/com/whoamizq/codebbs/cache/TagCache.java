package com.whoamizq.codebbs.cache;

import com.whoamizq.codebbs.dto.TagDTO;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Curated tag catalog for Tech & AI sharing and Q&A community.
 */
public class TagCache {

    public static List<TagDTO> get() {
        List<TagDTO> tagDTOS = new ArrayList<>();

        TagDTO ai = new TagDTO();
        ai.setCategoryName("AI 与大模型");
        ai.setTags(Arrays.asList(
                "AI实践", "LLM", "Prompt", "Agent", "RAG", "MCP", "AI编程",
                "Cursor", "Claude", "ChatGPT", "Gemini", "DeepSeek",
                "LangChain", "Dify", "Ollama", "工作流"
        ));
        tagDTOS.add(ai);

        TagDTO language = new TagDTO();
        language.setCategoryName("开发语言");
        language.setTags(Arrays.asList(
                "Java", "Python", "Go", "TypeScript", "JavaScript", "Rust",
                "C++", "C#", "Kotlin", "Swift", "SQL", "Shell", "HTML", "CSS"
        ));
        tagDTOS.add(language);

        TagDTO framework = new TagDTO();
        framework.setCategoryName("框架与工程");
        framework.setTags(Arrays.asList(
                "SpringBoot", "SpringCloud", "SpringAI", "MyBatis", "FastAPI",
                "PyTorch", "Vue", "React", "Next.js", "Node.js", "Thymeleaf", "Bootstrap"
        ));
        tagDTOS.add(framework);

        TagDTO infra = new TagDTO();
        infra.setCategoryName("云原生与数据库");
        infra.setTags(Arrays.asList(
                "MySQL", "PostgreSQL", "Redis", "MongoDB", "Elasticsearch",
                "Milvus", "Docker", "Kubernetes", "Linux", "Nginx", "MinIO", "S3"
        ));
        tagDTOS.add(infra);

        TagDTO tools = new TagDTO();
        tools.setCategoryName("效率与排错");
        tools.setTags(Arrays.asList(
                "经验分享", "踩坑记录", "架构设计", "性能优化", "开源项目",
                "Git", "GitHub", "Maven", "IDEA", "VSCode", "问题求助"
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
