package com.craft.aiservice.controller;

import com.craft.aiservice.dto.AskRequest;
import com.craft.aiservice.dto.AskResponse;
import com.craft.aiservice.model.CustomerOrder;
import com.craft.aiservice.service.AiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    // POST /api/ai/ask  body: {"question": "How many orders does customer 101 have?"}
    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest request) {
        return aiService.ask(request.getQuestion());
    }

    // GET /api/ai/ask?question=Who ordered what?   (handy for a quick test in the browser)
    @GetMapping("/ask")
    public AskResponse askWithParam(@RequestParam String question) {
        return aiService.ask(question);
    }

    // GET /api/ai/dataset -> every row of the dataset stored in ai_db
    @GetMapping("/dataset")
    public List<CustomerOrder> getDataset() {
        return aiService.getDataset();
    }

    // GET /api/ai/dataset/customers/101 -> the rows of one customer (to check the AI's answers)
    @GetMapping("/dataset/customers/{customerId}")
    public List<CustomerOrder> getOrdersOfCustomer(@PathVariable Integer customerId) {
        return aiService.getOrdersOfCustomer(customerId);
    }
}
