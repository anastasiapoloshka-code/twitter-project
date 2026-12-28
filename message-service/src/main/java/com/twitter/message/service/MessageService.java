package com.twitter.message.service;

import com.twitter.message.dto.MessageCreate;
import com.twitter.message.dto.MessageUpdate;
import com.twitter.message.dto.MessageResponse;
import com.twitter.message.dto.FeedResponse;
import com.twitter.message.entity.Message;
import com.twitter.message.repository.MessageRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MessageService {

    private final MessageRepository repository;
    private final ExternalServiceClient externalClient;

    public MessageService(
        MessageRepository repository,
        ExternalServiceClient externalClient
    ) {
        this.repository = repository;
        this.externalClient = externalClient;
    }

    public MessageResponse create(MessageCreate request, Long userId) {

        var user = externalClient.getUser(userId);

        if (!"producer".equals(user.get("role"))) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only producers can publish messages"
            );
        }

        Message message = new Message();
        message.setText(request.text());
        message.setAuthorId(userId);

        return MessageResponse.from(repository.save(message));
    }

    public MessageResponse getMessage(Long messageId) {

        Message message = repository.findById(messageId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Message not found"
            ));

        return MessageResponse.from(message);
    }

    public MessageResponse update(
        Long messageId,
        MessageUpdate request,
        Long userId
    ) {
        var user = externalClient.getUser(userId);

        boolean isAdmin = "administrator".equals(user.get("role"));

        Message message = repository.findById(messageId)
            .filter(item ->
                item.getAuthorId().equals(userId) || isAdmin
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Message not found or you are not allowed to edit it"
            ));

        message.setText(request.text());

        return MessageResponse.from(repository.save(message));
    }

    public void delete(Long messageId, Long userId) {

        var user = externalClient.getUser(userId);

        boolean isAdmin = "administrator".equals(user.get("role"));

        Message message = repository.findById(messageId)
            .filter(item ->
                item.getAuthorId().equals(userId) || isAdmin
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Message not found or you are not allowed to delete it"
            ));

        repository.delete(message);
    }

    public FeedResponse getFeed(
        Long userId,
        int limit,
        Long beforeId
    ) {
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Limit must be between 1 and 100"
            );
        }

        if (beforeId != null && beforeId < 1) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "before_id must be greater than 0"
            );
        }

        List<Long> authorIds = externalClient.getAuthorIds(userId);

        if (authorIds.isEmpty()) {
            return new FeedResponse(userId, List.of(), null);
        }
List<Message> messages = beforeId == null
            ? repository.findByAuthorIdInOrderByIdDesc(authorIds)
                .stream().limit(limit).toList()
            : repository.findByAuthorIdInAndIdLessThanOrderByIdDesc(
                authorIds, beforeId
            ).stream().limit(limit).toList();

        List<MessageResponse> result = messages.stream()
            .map(MessageResponse::from)
            .toList();

        Long nextBeforeId = messages.size() == limit
            ? messages.get(messages.size() - 1).getId()
            : null;

        return new FeedResponse(userId, result, nextBeforeId);
    }
}
