package cn.edu.cuc.class11.dto;

import java.util.ArrayList;
import java.util.List;

public class HotTopicResponse {

    private boolean success;
    private String source;
    private String message;
    private List<HotTopicItem> topics = new ArrayList<>();

    public HotTopicResponse() {
    }

    public HotTopicResponse(boolean success, String source, String message, List<HotTopicItem> topics) {
        this.success = success;
        this.source = source;
        this.message = message;
        this.topics = topics;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<HotTopicItem> getTopics() {
        return topics;
    }

    public void setTopics(List<HotTopicItem> topics) {
        this.topics = topics;
    }
}
