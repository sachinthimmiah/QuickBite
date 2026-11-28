package com.quickbite.notification.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quickbite.notification.dto.OrderEvent;
import com.quickbite.notification.entity.DltEvent;
import com.quickbite.notification.service.DltReplayService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("api/dlt")
public class DltReplayController {

	private final DltReplayService replayService;

	public DltReplayController(DltReplayService replayService) {
		super();
		this.replayService = replayService;
	}
	
	@PostMapping("/replay")
	public ResponseEntity<String> replayEvent(@Valid @RequestBody OrderEvent event) {

	    try {

	    	replayService.replayEvents(event);

	        return ResponseEntity.ok("DLT event replayed successfully");

	    } catch (RuntimeException e) {

	        return ResponseEntity
	                .internalServerError()
	                .body("Failed to replay DLT event: " + e.getMessage());
	    }
	}
	
	@GetMapping("/events")
	public ResponseEntity<List<DltEvent>> getAllDltEvents(){
		
		List<DltEvent> dltEvents=replayService.getAllDltEvents();
		
		return ResponseEntity.ok(dltEvents);
	}
	
	
	@PostMapping("/{id}/replay")
	public ResponseEntity<String> replayStoredEvent(@PathVariable Long id) {

	    try {

	    	replayService.replayStoredEvent(id);

	        return ResponseEntity.ok("DLT event replayed successfully" + id);

	    } catch (RuntimeException e) {

	        return ResponseEntity
	                .internalServerError()
	                .body("Failed to replay DLT event: " + e.getMessage());
	    }
	}
	
	
	@GetMapping("/events/status/{status}")
	public List<DltEvent> getEventsByStatus(@PathVariable String status){
		
		return replayService.getEventsByStatus(status);
	}
	
	@GetMapping("/events/stuck")
	public List<DltEvent> getStuckReplayEvents() {
		
	    return replayService.getStuckReplayEvents();
	}
	
	@PostMapping("/{id}/mark-unknown")
	public ResponseEntity<String> markStaleReplayAsUnknown(
	        @PathVariable Long id) {

	    try {
	    	replayService.markStaleReplayAsUnknown(id);

	        return ResponseEntity.ok(
	                "Event marked as REPLAY_UNKNOWN. ID: " + id
	        );

	    } catch (RuntimeException e) {
	        return ResponseEntity.badRequest().body(e.getMessage());
	    }
	}
}
