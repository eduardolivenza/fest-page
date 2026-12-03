package com.festdescans.api.adapter.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "Faq")
public class FaqEntity {

    @Id
    private String id;
    private int position;
    private String questionCa;
    private String answerCa;
    private String questionEs;
    private String answerEs;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected FaqEntity() {
    }

    public FaqEntity(String id, int position, String questionCa, String answerCa, String questionEs, String answerEs,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.position = position;
        this.questionCa = questionCa;
        this.answerCa = answerCa;
        this.questionEs = questionEs;
        this.answerEs = answerEs;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public int getPosition() {
        return position;
    }

    public String getQuestionCa() {
        return questionCa;
    }

    public String getAnswerCa() {
        return answerCa;
    }

    public String getQuestionEs() {
        return questionEs;
    }

    public String getAnswerEs() {
        return answerEs;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
