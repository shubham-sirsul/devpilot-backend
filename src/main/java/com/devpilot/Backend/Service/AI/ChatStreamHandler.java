package com.devpilot.Backend.Service.AI;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.devpilot.Backend.Models.ChatMessage;
import com.devpilot.Backend.Models.MessageRole;
import com.devpilot.Backend.Repositary.ChatMessageRepository;
import com.devpilot.Backend.dtos.ChatMessageResponse;
import com.devpilot.Backend.dtos.CitationDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class ChatStreamHandler {

    private final ChatModel chatModel;
    private final ChatMessageRepository chatMessageRepository;
    private final CitationMapper citationMapper;

    public SseEmitter stream(
            UUID sessionId,
            ChatMessageResponse savedUserMessage,
            List<CitationDto> citations,
            String systemPrompt,
            String userPrompt) {

        SseEmitter emitter = new SseEmitter(RagSettings.STREAM_TIMEOUT_MS);
        StringBuilder fullReply = new StringBuilder();
        AtomicBoolean connectionClosed = new AtomicBoolean();
        emitter.onCompletion(() -> connectionClosed.set(true));
        emitter.onTimeout(() -> connectionClosed.set(true));
        emitter.onError(error -> connectionClosed.set(true));

        try {
            emitter.send(SseEmitter.event()
                    .name("user_message")
                    .data(savedUserMessage));

            ChatClient.builder(chatModel)
                    .build()
                    .prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .stream()
                    .content()
                    .doOnNext(token -> appendToken(emitter, fullReply, token, connectionClosed))
                    .doOnError(err -> sendStreamError(emitter, err, connectionClosed))
                    .doOnComplete(() -> completeStream(
                            emitter, sessionId, fullReply, citations, connectionClosed))
                    .subscribe();
        } catch (Exception ex) {
            sendStreamError(emitter, ex, connectionClosed);
        }

        return emitter;
    }

    private void appendToken(
            SseEmitter emitter,
            StringBuilder fullReply,
            String token,
            AtomicBoolean connectionClosed) {
        if (connectionClosed.get()) {
            throw new IllegalStateException("Chat stream connection is closed");
        }
        fullReply.append(token);
        try {
            emitter.send(SseEmitter.event()
                    .name("token")
                    .data(token, MediaType.APPLICATION_JSON));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void completeStream(
            SseEmitter emitter,
            UUID sessionId,
            StringBuilder fullReply,
            List<CitationDto> citations,
            AtomicBoolean connectionClosed) {
        try {
            ChatMessage assistant = chatMessageRepository.save(ChatMessage.builder()
                    .sessionId(sessionId)
                    .role(MessageRole.ASSISTANT)
                    .content(fullReply.toString())
                    .citations(citationMapper.toJson(citations))
                    .build());

            if (connectionClosed.get()) {
                return;
            }
            emitter.send(SseEmitter.event()
                    .name("assistant_message")
                    .data(toMessageResponse(assistant)));
            emitter.send(SseEmitter.event().name("done").data("[DONE]"));
            emitter.complete();
        } catch (Exception ex) {
            sendStreamError(emitter, ex, connectionClosed);
        }
    }
    private void sendStreamError(
            SseEmitter emitter,
            Throwable ex,
            AtomicBoolean connectionClosed) {
        log.error("Chat stream failed", ex);

        if (!connectionClosed.get()) {
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data(
                            Map.of("message", "Unable to generate AI response"),
                            MediaType.APPLICATION_JSON
                        ));
            } catch (Exception sendEx) {
                log.warn("Could not send SSE error event", sendEx);
            }
        }

        if (!connectionClosed.get()) {
            emitter.complete();
        }
    }
    private ChatMessageResponse toMessageResponse(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                citationMapper.fromJson(message.getCitations()),
                message.getCreatedAt());
    }
}