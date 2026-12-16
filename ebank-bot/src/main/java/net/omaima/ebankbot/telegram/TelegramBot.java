package net.omaima.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import net.omaima.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class TelegramBot extends TelegramLongPollingBot {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramBot.class);

    @Value("${telegram.token}")
    private String telegramBotToken;

    private final EbankAIAgent aiAgent;
    private final TelegramCreditWorkflow creditWorkflow;
    private final TelegramLinkApiClient telegramLinkApiClient;
    private final CreditRequestMcpClient creditRequestMcpClient;

    public TelegramBot(
            EbankAIAgent aiAgent,
            TelegramCreditWorkflow creditWorkflow,
            TelegramLinkApiClient telegramLinkApiClient,
            CreditRequestMcpClient creditRequestMcpClient
    ) {
        this.aiAgent = aiAgent;
        this.creditWorkflow = creditWorkflow;
        this.telegramLinkApiClient = telegramLinkApiClient;
        this.creditRequestMcpClient = creditRequestMcpClient;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du bot Telegram", e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegraRequest) {
        try {
            if (!telegraRequest.hasMessage()) return;

            String messageText = telegraRequest.getMessage().getText();
            Long chatId = telegraRequest.getMessage().getChatId();
            String conversationId = String.valueOf(chatId);

            if (isCreditCommand(messageText)
                    && !"private".equalsIgnoreCase(telegraRequest.getMessage().getChat().getType())) {
                sendTextMessage(
                        chatId,
                        "La liaison et les demandes de crédit sont disponibles uniquement en conversation privée avec le bot."
                );
                return;
            }

            if (messageText != null && handleLinkCommand(chatId, messageText)) {
                return;
            }

            if (messageText != null && handleStatusCommand(chatId, messageText)) {
                return;
            }

            TelegramCreditWorkflow.Outcome creditOutcome = creditWorkflow.handle(chatId, messageText);
            if (creditOutcome.handled()) {
                if (creditOutcome.submission() == null) {
                    sendTextMessage(chatId, creditOutcome.reply());
                } else {
                    submitCreditRequest(chatId, creditOutcome.submission());
                }
                return;
            }

            List<PhotoSize> photos = telegraRequest.getMessage().getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption = null;

            if (photos != null && !photos.isEmpty()) {
                caption = telegraRequest.getMessage().getCaption();
                if (caption == null) caption = "Que vois-tu sur cette image ?";

                PhotoSize largestPhoto = photos.stream()
                        .max(Comparator.comparing(PhotoSize::getFileSize))
                        .orElse(photos.get(photos.size() - 1));

                String fileId = largestPhoto.getFileId();
                GetFile getFile = new GetFile();
                getFile.setFileId(fileId);

                File file = execute(getFile);

                String filePath = file.getFilePath();
                String textUrl = "https://api.telegram.org/file/bot" + getBotToken() + "/" + filePath;
                URL fileUrl = new URL(textUrl);

                mediaList.add(new Media(MimeTypeUtils.IMAGE_PNG, new UrlResource(fileUrl)));
            }

            String query = messageText != null ? messageText : caption;
            if (query == null) return;

            // Utilisation du Builder officiel de UserMessage
            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();

            sendTypingQuestion(chatId);

            String answer = aiAgent.chat(new Prompt(userMessage), conversationId);

            sendTextMessage(chatId, answer);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors du traitement du message Telegram", e);
        }
    }

    @Override
    public String getBotUsername() {
        return "EBANKAIBot";
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }

    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }

    private boolean handleLinkCommand(long chatId, String messageText) throws TelegramApiException {
        String[] parts = messageText.strip().split("\\s+", 2);
        String command = parts[0].split("@", 2)[0];
        if (!command.equalsIgnoreCase("/link")) {
            return false;
        }
        if (parts.length != 2 || parts[1].isBlank()) {
            sendTextMessage(
                    chatId,
                    "Pour lier votre compte, envoyez /link suivi du code affiché dans votre espace client."
            );
            return true;
        }

        try {
            telegramLinkApiClient.consumeLinkCode(parts[1].strip(), chatId);
            sendTextMessage(chatId, "Votre compte Telegram est maintenant lié à votre compte E-Bank.");
        } catch (RestClientResponseException exception) {
            LOGGER.warn("Telegram account linking was rejected with HTTP status {}", exception.getStatusCode());
            if (exception.getStatusCode().value() == 409) {
                sendTextMessage(chatId, "Ce compte Telegram ou ce compte E-Bank est déjà associé.");
            } else {
                sendTextMessage(
                        chatId,
                        "Code de liaison invalide ou expiré. Générez-en un nouveau depuis votre espace client."
                );
            }
        } catch (RestClientException exception) {
            LOGGER.error("Unable to reach the credit service to link Telegram account", exception);
            sendTextMessage(chatId, "Le service de liaison est indisponible. Réessayez plus tard.");
        }
        return true;
    }

    private boolean isCreditCommand(String messageText) {
        if (messageText == null || messageText.isBlank()) {
            return false;
        }
        String command = messageText.strip().split("\\s+", 2)[0].split("@", 2)[0];
        return command.equalsIgnoreCase("/link")
                || command.equalsIgnoreCase("/credit")
                || command.equalsIgnoreCase("/status");
    }

    private boolean handleStatusCommand(long chatId, String messageText) throws TelegramApiException {
        String[] parts = messageText.strip().split("\\s+", 2);
        String command = parts[0].split("@", 2)[0];
        if (!command.equalsIgnoreCase("/status")) {
            return false;
        }
        if (parts.length != 2 || parts[1].isBlank()) {
            sendTextMessage(chatId, "Utilisation : /status suivi de la référence de votre demande.");
            return true;
        }

        try {
            sendTextMessage(
                    chatId,
                    creditRequestMcpClient.getCreditRequestStatus(chatId, parts[1].strip())
            );
        } catch (RuntimeException exception) {
            LOGGER.error("Telegram credit status lookup failed for chat {}", chatId, exception);
            sendTextMessage(
                    chatId,
                    "La consultation a échoué. Vérifiez que votre compte Telegram est lié et réessayez."
            );
        }
        return true;
    }

    private void submitCreditRequest(
            long chatId,
            TelegramCreditWorkflow.Submission submission
    ) throws TelegramApiException {
        try {
            String reference = creditRequestMcpClient.createConfirmedRequest(
                    chatId,
                    submission.amount(),
                    submission.duration()
            );
            sendTextMessage(chatId, "Votre demande de crédit est enregistrée. Référence : " + reference);
        } catch (RuntimeException exception) {
            LOGGER.error("Telegram credit request call failed for chat {}", chatId, exception);
            sendTextMessage(
                    chatId,
                    "Je n’ai pas pu confirmer le résultat de la demande. Vérifiez vos demandes dans l’espace client avant d’en recommencer une."
            );
        }
    }
}