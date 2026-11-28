package com.quickbite.order.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String,String>> handlexpection(Exception exception){
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error",exception.getMessage()));
		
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
	
	//OrderNotFoundException
	@ExceptionHandler(OrderNotFoundException.class)
	public ResponseEntity<Map<String,String>> handleOrderNotFoundxpection(OrderNotFoundException exception){
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
		
	}
	
	//OrderCancellationException
	@ExceptionHandler(OrderCancellationException.class)
	public ResponseEntity<Map<String,String>> handleOrderCancellationException(OrderCancellationException exception){
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",exception.getMessage()));
		
	}
	
	//MenuItemNotFoundException
	@ExceptionHandler(MenuItemNotAvailableException.class)
	public ResponseEntity<Map<String,String>> handleMenuItemNotFoundxpection(MenuItemNotAvailableException exception){
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",exception.getMessage()));
		
	}
	
	@ExceptionHandler(RestaurantServiceException.class)
	public ResponseEntity<Map<String, String>> handleRestaurantServiceException(
	        RestaurantServiceException exception) {

	    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
	            .body(Map.of("error", exception.getMessage()));
	}
	
	//InventoryReservationNotFoundException
	@ExceptionHandler(InventoryReservationNotFoundException.class)
	public ResponseEntity<Map<String,String>> handleInventoryReservationNotFoundxpection(InventoryReservationNotFoundException exception){
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
		
	}
}

