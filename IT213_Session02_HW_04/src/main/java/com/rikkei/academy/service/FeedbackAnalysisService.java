package com.rikkei.academy.service;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class FeedbackAnalysisService {

    private final ChatModel chatModel;

    // Inject interface ChatModel (Programming to Interface)
    @Autowired
    public FeedbackAnalysisService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public String analyzeFeedback(String feedbackText) {
        String promptMessage = "Hãy phân tích và đánh giá sắc thái (tích cực/tiêu cực/trung lập) của ý kiến khách hàng sau: " + feedbackText;
        
        // Gọi model AI thông qua interface
        ChatResponse response = chatModel.call(new Prompt(promptMessage));
        
        // Trả về nội dung text kết quả từ ChatResponse
        return response.getResult().getOutput().getContent();
    }
}
