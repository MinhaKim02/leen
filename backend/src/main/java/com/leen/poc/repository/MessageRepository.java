package com.leen.poc.repository;

import com.leen.poc.domain.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    // 인덱스 ix_message_item (shortlist_item_id, sent_at desc). 대화는 오래된 것부터 보여 준다
    List<Message> findByItemIdOrderBySentAtAscIdAsc(Long itemId);
}
