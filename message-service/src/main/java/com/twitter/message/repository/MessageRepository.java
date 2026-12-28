package com.twitter.message.repository;

import com.twitter.message.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByAuthorIdInAndIdLessThanOrderByIdDesc(
        List<Long> authorIds,
        Long beforeId
    );

    List<Message> findByAuthorIdInOrderByIdDesc(
        List<Long> authorIds
    );
}
