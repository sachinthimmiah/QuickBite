package com.quickbite.notification.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.quickbite.notification.entity.DltEvent;

import jakarta.transaction.Transactional;

@Repository
public interface DltEventRepository extends JpaRepository<DltEvent,Long> {


	boolean existsBySourceTopicAndSourcePartitionAndSourceOffset(
	        String sourceTopic,
	        Integer sourcePartition,
	        Long sourceOffset
	);
	
	
	//prevent concurrent update to same data using status and replaystarted used check start time fo event
	@Transactional
	@Modifying
	@Query("""
		       UPDATE DltEvent d
		       SET d.status = 'REPLAYING',
		           d.replayStartedAt = CURRENT_TIMESTAMP
		       WHERE d.id = :id AND d.status = 'PENDING'
		       """)
	int markAsReplaying(@Param("id") Long id);
	
	
	List<DltEvent> findByStatus(String status);
	
	
	List<DltEvent> findByStatusAndReplayStartedAtBefore(
	        String status,
	        LocalDateTime cutoff
	);
	
	//update the stuckked event to REPLAY_UNKNOWN by checking id and status and started time
	@Transactional
	@Modifying
	@Query("""
	       UPDATE DltEvent d
	       SET d.status = 'REPLAY_UNKNOWN',
	           d.failureReason = 'Replay timed out. Kafka delivery must be manually verified.'
	       WHERE d.id = :id
	         AND d.status = 'REPLAYING'
	         AND d.replayStartedAt < :cutoff
	       """)
	int markStaleReplayAsUnknown(
	        @Param("id") Long id,
	        @Param("cutoff") LocalDateTime cutoff
	);
}
