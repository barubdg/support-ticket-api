package com.example.supportticket.repository;

import com.example.supportticket.entity.TicketComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {

    List<TicketComment> findAllByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
