package com.example;

public class Problem {

    private String title;
    private String platform;
    private String link;
    private String difficulty;
    private String topic_ds;
    private String topic_algo;

    public Problem(String title, String platform, String link,
                   String difficulty, String topic_ds, String topic_algo) {
        this.title = title;
        this.platform = platform;
        this.link = link;
        this.difficulty = difficulty;
        this.topic_ds = topic_ds;
        this.topic_algo = topic_algo;
    }

    public String getTitle() { return title; }
    public String getPlatform() { return platform; }
    public String getLink() { return link; }
    public String getDifficulty() { return difficulty; }
    public String getTopicDs() { return topic_ds; }
    public String getTopicAlgo() { return topic_algo; }
}