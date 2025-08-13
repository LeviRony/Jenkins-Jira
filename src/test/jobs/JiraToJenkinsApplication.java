package com.example.jiratojenkins;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@SpringBootApplication
public class JiraToJenkinsApplication implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(JiraToJenkinsApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        // Read from environment variables for security
        String jiraDomain = System.getenv("JIRA_DOMAIN");
        String jiraEmail = System.getenv("JIRA_EMAIL");
        String jiraToken = System.getenv("JIRA_TOKEN");

        String jenkinsUrl = System.getenv("JENKINS_URL");
        String jenkinsUser = System.getenv("JENKINS_USER");
        String jenkinsToken = System.getenv("JENKINS_TOKEN");

        // Read CLI args
        if (args.length < 2) {
            System.err.println("Usage: java -jar jira-to-jenkins.jar --board=<boardId> --job=<jobName>");
            return;
        }

        String boardId = null;
        String jobName = null;
        for (String arg : args) {
            if (arg.startsWith("--board=")) {
                boardId = arg.substring("--board=".length());
            } else if (arg.startsWith("--job=")) {
                jobName = arg.substring("--job=".length());
            }
        }

        if (boardId == null || jobName == null) {
            System.err.println("Both --board and --job must be provided.");
            return;
        }

        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        // 1. Get active sprint from Jira
        String jiraAuth = Base64.getEncoder().encodeToString((jiraEmail + ":" + jiraToken).getBytes(StandardCharsets.UTF_8));
        HttpRequest jiraRequest = HttpRequest.newBuilder()
                .uri(URI.create(jiraDomain + "/rest/agile/1.0/board/" + boardId + "/sprint?state=active"))
                .header("Authorization", "Basic " + jiraAuth)
                .GET()
                .build();

        HttpResponse<String> jiraResponse = client.send(jiraRequest, HttpResponse.BodyHandlers.ofString());
        if (jiraResponse.statusCode() != 200) {
            throw new RuntimeException("Failed to get sprint from Jira: " + jiraResponse.body());
        }

        JsonNode root = mapper.readTree(jiraResponse.body());
        String sprintName = root.path("values").get(0).path("name").asText();
        System.out.println("Active sprint: " + sprintName);

        // 2. Trigger Jenkins job
        String jenkinsAuth = Base64.getEncoder().encodeToString((jenkinsUser + ":" + jenkinsToken).getBytes(StandardCharsets.UTF_8));
        String triggerUrl = String.format("%s/job/%s/buildWithParameters?SPRINT_NAME=%s",
                jenkinsUrl, jobName, URLEncoder.encode(sprintName, StandardCharsets.UTF_8));

        HttpRequest jenkinsRequest = HttpRequest.newBuilder()
                .uri(URI.create(triggerUrl))
                .header("Authorization", "Basic " + jenkinsAuth)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> jenkinsResponse = client.send(jenkinsRequest, HttpResponse.BodyHandlers.ofString());
        if (jenkinsResponse.statusCode() == 200 || jenkinsResponse.statusCode() == 201) {
            System.out.println("✅ Jenkins job triggered successfully.");
        } else {
            throw new RuntimeException("Failed to trigger Jenkins job: " + jenkinsResponse.body());
        }
    }
}
