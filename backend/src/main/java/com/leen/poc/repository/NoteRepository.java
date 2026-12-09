package com.leen.poc.repository;

import com.leen.poc.domain.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {
    // 인덱스 ix_note_item (shortlist_item_id, created_at desc)
    @Query("select n from Note n where n.item.id in :itemIds order by n.createdAt desc")
    List<Note> findByItemIds(@Param("itemIds") Collection<Long> itemIds);
}
