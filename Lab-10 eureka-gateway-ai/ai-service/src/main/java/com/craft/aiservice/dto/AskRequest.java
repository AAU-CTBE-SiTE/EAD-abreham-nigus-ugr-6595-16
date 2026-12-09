package com.craft.aiservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Request body for POST /api/ai/ask: {"question": "How many orders does customer 101 have?"}
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AskRequest {
    private String question;
}
