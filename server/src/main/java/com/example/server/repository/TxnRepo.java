package com.example.server.repository;

import com.example.server.entity.Txn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TxnRepo extends JpaRepository<Txn, Long> {
    List<Txn> findBySessionIdOrderByTimeAsc(Long sessionId);
}
