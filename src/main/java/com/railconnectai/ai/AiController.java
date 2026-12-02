package com.railconnectai.ai;

import com.railconnectai.recommendations.BerthRecommendationService;
import com.railconnectai.recommendations.BerthRecommendationService.BerthRecommendationRequest;
import com.railconnectai.recommendations.BerthRecommendationService.BerthRecommendationResponse;
import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationRequest;
import com.railconnectai.recommendations.TrainRecommendationDtos.TrainRecommendationResponse;
import com.railconnectai.recommendations.TrainRecommendationService;
import com.railconnectai.security.SecurityService;
import com.railconnectai.users.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final TrainRecommendationService recommendationService;
    private final BerthRecommendationService berthRecommendationService;
    private final AiAssistantService assistantService;
    private final SecurityService securityService;

    public AiController(TrainRecommendationService recommendationService,
                        BerthRecommendationService berthRecommendationService,
                        AiAssistantService assistantService,
                        SecurityService securityService) {
        this.recommendationService = recommendationService;
        this.berthRecommendationService = berthRecommendationService;
        this.assistantService = assistantService;
        this.securityService = securityService;
    }

    public record AssistantQueryRequest(@NotBlank String query) {
    }

    @PostMapping("/recommend-trains")
    public TrainRecommendationResponse recommendTrains(@Valid @RequestBody TrainRecommendationRequest request) {
        Long userId = securityService.getAuthenticatedUser().map(User::getId).orElse(null);
        return recommendationService.recommend(request, userId);
    }

    @PostMapping("/recommend-berths")
    public BerthRecommendationResponse recommendBerths(@Valid @RequestBody BerthRecommendationRequest request) {
        return berthRecommendationService.recommendBerths(request);
    }

    @PostMapping("/assistant")
    public AiAssistantService.AssistantReply askAssistant(@Valid @RequestBody AssistantQueryRequest request) {
        Long userId = securityService.getAuthenticatedUser().map(User::getId).orElse(null);
        return assistantService.ask(request.query(), userId);
    }
}
