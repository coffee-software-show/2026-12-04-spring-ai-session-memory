package com.example.session;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.ai.session.tool.SessionRecallTools;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@SpringBootApplication
public class SessionApplication {

    public static void main(String[] args) {
        SpringApplication.run(SessionApplication.class, args);
    }

    @Bean
    SessionRecallTools sessionRecallTools(SessionService sessionService) {
        return SessionRecallTools
                .builder(sessionService)
                .build();
    }

    @Bean
    SessionAdvisors.Builder sessionAdvisorsBuilder(SessionService sessionService) {
        return SessionAdvisors
                .builder(sessionService)
                .compaction(new TurnCountTrigger(40),
                        WindowCompactionStrategy.builder().lastTurns(20).build());
    }

}

@Controller
@ResponseBody
class SessionController {

    private final ChatClient chatClient;

    SessionController(
            SessionRecallTools sesionRecallTools,
            SessionAdvisors.Builder sab,
            ChatClient.Builder chatClient) {
        this.chatClient = chatClient
                .defaultAdvisors(sab.build())
                .defaultTools(sesionRecallTools)
                .build();
    }

    @GetMapping("/{user}/ask")
    String ask(
            @PathVariable String user,
            @RequestParam String question) {
        // SecurityContextHolder.getContext().getAuthentication().getName()
        return this.chatClient
                .prompt(question)
                .advisors( a -> a.param(SessionRecallTools.SESSION_ID_CONTEXT_KEY,user))
                .call()
                .content();
    }
}