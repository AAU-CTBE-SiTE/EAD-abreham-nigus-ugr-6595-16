package com.craft.aiservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Response of the AI Q&A endpoint: the question and the model's answer
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AskResponse {
    private String question;
    private String answer;
}
