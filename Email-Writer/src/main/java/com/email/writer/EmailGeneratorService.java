package com.email.writer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
//import javafx.application.Application;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Service
public class EmailGeneratorService {

    private final WebClient webClient;

    @Value("${gemini.url}")
    private String geminiURL;

    @Value("${gemini.api}")
    private String geminiAPI;

    public EmailGeneratorService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public String generateEmailReply(EmailRequest emailRequest) {
        String prompt = buildPrompt(emailRequest);

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );

        try {
            String response = webClient.post()
                    .uri(geminiURL + geminiAPI) // url + api key
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            System.out.println("RAW GEMINI RESPONSE: " + response);  // 👈 log it

            return extractResponseContent(response);

        } catch (Exception e) {
            e.printStackTrace();  // 👈 see full stack trace
            return "Error calling Gemini: " + e.getMessage();
        }
    }


    private String extractResponseContent(String response) {
        try{
            ObjectMapper mapper = new ObjectMapper(); //to convert json to pojo
            JsonNode rootNode = mapper.readTree(response); //returns a tree like structure.. gotta traverse the tree and find the response to be returned
            return rootNode.path("candidates")
                        .get(0)
                        .path("content")
                        .path("parts")
                        .get(0)
                        .path("text")
                        .asText();
        }catch(Exception e){
            return "Error: " + e.getMessage();
        }
    }

    private String buildPrompt(EmailRequest emailRequest) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Generate a professional reply to the email.. Do not add any subject line as this is a reply to an email ");
        if(emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()){
            prompt.append("Use a ").append(emailRequest.getTone()).append(" tone.");
        }
        prompt.append("\nOriginal email: \n").append(emailRequest.getEmailContent());
        return prompt.toString();
    }
}
