package com.esprit.awd.marketing.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class PerformanceMetricRequest {

    @NotNull(message = "La portee (reach) est obligatoire")
    @Min(value = 0, message = "La portee doit etre positive ou nulle")
    private Integer reach;

    @NotNull(message = "Le nombre de likes est obligatoire")
    @Min(value = 0, message = "Le nombre de likes doit etre positif ou nul")
    private Integer likes;

    @NotNull(message = "Le nombre de commentaires est obligatoire")
    @Min(value = 0, message = "Le nombre de commentaires doit etre positif ou nul")
    private Integer comments;

    @NotNull(message = "Le nombre de partages est obligatoire")
    @Min(value = 0, message = "Le nombre de partages doit etre positif ou nul")
    private Integer shares;

    public PerformanceMetricRequest() {}

    public PerformanceMetricRequest(Integer reach, Integer likes, Integer comments, Integer shares) {
        this.reach = reach;
        this.likes = likes;
        this.comments = comments;
        this.shares = shares;
    }

    public Integer getReach() { return reach; }
    public void setReach(Integer reach) { this.reach = reach; }
    public Integer getLikes() { return likes; }
    public void setLikes(Integer likes) { this.likes = likes; }
    public Integer getComments() { return comments; }
    public void setComments(Integer comments) { this.comments = comments; }
    public Integer getShares() { return shares; }
    public void setShares(Integer shares) { this.shares = shares; }
}
