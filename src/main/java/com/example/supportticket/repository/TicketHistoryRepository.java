package com.example.supportticket.repository;

import com.example.supportticket.entity.TicketHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {

    List<TicketHistory> findAllByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
