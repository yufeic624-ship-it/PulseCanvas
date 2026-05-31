package cn.edu.cuc.class11.service;

import org.springframework.stereotype.Service;

@Service
public class TextCleanService {

    public String cleanWeiboText(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("<[^>]+>", "")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("&#x[0-9a-fA-F]+;", " ")
                .replaceAll("&#\\d+;", " ")
                .replaceAll("#[^#\\s]{1,80}#", " ")
                .replaceAll("\\s*展开c\\s*", " ")
                .replaceAll("\\s*收起d\\s*", " ")
                .replaceAll("\\s*L[^\\s]{1,30}的微博视频\\s*", " ")
                .replaceAll("\\s*O网页链接\\s*", " ")
                .replaceAll("\\s*超话\\s*", " ")
                .replaceAll("\\s*【\\s*】\\s*", " ")
                .replaceAll("\\s*(帮上头条|投诉|收藏|复制微博地址)\\s*", " ")
                .replaceAll("\\{\\{\\s*item\\.(word|description)\\s*}}", " ")
                .replaceAll("\\s+", " ")
                .replaceAll("^[\\s?？]+|[\\s?？]+$", "")
                .trim();
    }

    public boolean isUselessContent(String content) {
        return content == null
                || content.length() < 8
                || content.contains("暂无相关结果")
                || content.contains("微博智搜使用须知")
                || content.contains("{{ item.word }}")
                || content.contains("{{ item.description }}")
                || content.matches(".*(帮上头条|投诉|收藏|复制微博地址).*");
    }
}
