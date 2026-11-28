package com.quickbite.restaurant.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(RuntimeException.class)
	public ResponseEntity<Map<String,String>> handleRuntimexpection(RuntimeException exception){
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
		
	}
	
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String,String>> handlevalidationerror(MethodArgumentNotValidException ex){
		
		
		String message = ex.getBindingResult()
		        .getFieldErrors()
		        .stream()
		        .findFirst()
		        .map(error -> error.getDefaultMessage())
		        .orElse("Invalid request data");
		
		return ResponseEntity.badRequest()
		        .body(Map.of("error", message));
		
	}
	
	//RestaurantNotFoundException
	@ExceptionHandler(RestaurantNotFoundException.class)
	public ResponseEntity<Map<String,String>> handleRestaurantNotFound(RestaurantNotFoundException exception){
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
		
	}
	
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String,String>> handleiLLegalException(IllegalArgumentException exception){
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",exception.getMessage()));
		
	}
	
	//FilenotFoundException
	
	@ExceptionHandler(FilenotFoundException.class)
	public ResponseEntity<Map<String,String>> handleFilenotFoundException(FilenotFoundException exception){
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
		
	}
	
	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<Map<String, String>> handleResponseStatusException(
	        ResponseStatusException exception) {

	    return ResponseEntity
	            .status(exception.getStatusCode())
	            .body(Map.of(
	                    "error",
	                    exception.getReason() != null
	                            ? exception.getReason()
	                            : "Request failed"
	            ));
	}
	
}
