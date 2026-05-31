package cn.edu.cuc.class11.dto;

public class HotTopicItem {

    private Integer rank;
    private String title;
    private String keyword;
    private String url;
    private String heat;
    private String source;

    public HotTopicItem() {
    }

    public HotTopicItem(Integer rank, String title, String keyword, String url, String heat, String source) {
        this.rank = rank;
        this.title = title;
        this.keyword = keyword;
        this.url = url;
        this.heat = heat;
        this.source = source;
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getHeat() {
        return heat;
    }

    public void setHeat(String heat) {
        this.heat = heat;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
