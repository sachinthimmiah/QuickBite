package com.quickbite.inventory.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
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
	
	//inventoryAlreadyExistException
	@ExceptionHandler(InventoryAlreadyExistException.class)
	public ResponseEntity<Map<String,String>> handlinventoryAlreadyExistException(InventoryAlreadyExistException exception){
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",exception.getMessage()));
		
	}
	
	//inventoryNotFoundException
	@ExceptionHandler(InventoryNotFoundException.class)
	public ResponseEntity<Map<String,String>> handlinventoryNotFoundExpection(InventoryNotFoundException exception){
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
		
	}
	
	//StockReservedException
	@ExceptionHandler(StockReservedException.class)
	public ResponseEntity<Map<String,String>> handlStockReservedExpection(StockReservedException exception){
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",exception.getMessage()));
		
	}
	
	@ExceptionHandler(ReservationNotFoundException.class)
	public ResponseEntity<Map<String, String>> handleReservationNotFoundException(
	        ReservationNotFoundException exception) {

	    return ResponseEntity.status(HttpStatus.NOT_FOUND)
	            .body(Map.of("error", exception.getMessage()));
	}
}
