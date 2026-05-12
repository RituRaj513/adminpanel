package com.admin.adminpanel.repository;

import com.admin.adminpanel.model.Chat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    // 🔥 GET FULL CHAT BETWEEN TWO USERS (BOTH SIDES)
    @Query("SELECT c FROM Chat c WHERE " +
            "(c.user = :u1 AND c.toUser = :u2) OR " +
            "(c.user = :u2 AND c.toUser = :u1) " +
            "ORDER BY c.time ASC")
    List<Chat> getChat(@Param("u1") String u1,
                       @Param("u2") String u2);

}