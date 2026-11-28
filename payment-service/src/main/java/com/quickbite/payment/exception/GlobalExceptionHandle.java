package com.quickbite.payment.exception;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandle {

	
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
	
       //PaymentNotFoundException
		@ExceptionHandler(PaymentNotFoundException.class)
		public ResponseEntity<Map<String,String>> handlePaymentNotFoundxpection(PaymentNotFoundException exception){
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
			
		}
		
		//PaymentAlreadyProcessedException
		@ExceptionHandler(PaymentAlreadyProcessedException.class)
		public ResponseEntity<Map<String,String>> handlePaymentAlreadyProcessed(PaymentAlreadyProcessedException exception){
			return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",exception.getMessage()));
			
		}
		
		//PaymentVerificationException
		@ExceptionHandler(PaymentVerificationException.class)
	    public ResponseEntity<Map<String,String>> handlePaymentVerificationException(PaymentVerificationException exception){
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",exception.getMessage()));
					
				}
		
		
	 
		//OrderNotFoundException
		@ExceptionHandler(OrderNotFoundException.class)
		public ResponseEntity<Map<String,String>> handleOrderNotFoundxpection(OrderNotFoundException exception){
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",exception.getMessage()));
			
		}
		
		
	 //InvalidOrderDataException
		@ExceptionHandler(InvalidOrderDataException.class)
		public ResponseEntity<Map<String,String>> handleInvalidOrderDataException(InvalidOrderDataException exception){
			return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(Map.of("error",exception.getMessage()));
			
		}
			
	//InvalidPaymentAmountException	
		@ExceptionHandler(InvalidPaymentAmountException.class)
		public ResponseEntity<Map<String,String>> handleInvalidPaymentAmountException(InvalidPaymentAmountException exception){
			return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(Map.of("error",exception.getMessage()));
			
		}
		
		//InvalidOrderStateException
		@ExceptionHandler(InvalidOrderStateException.class)
		public ResponseEntity<Map<String,String>> handleInvalidOrderStateException(InvalidOrderStateException exception){
			return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",exception.getMessage()));
			
		}
		
		
		//ObjectOptimisticLockingFailureException
		@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
		public ResponseEntity<Map<String,String>> handleOptimisticLockingException(ObjectOptimisticLockingFailureException exception){
			return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error","payment is updated by other request , please try later"));
			
		}
		
		//HttpMessageNotReadableException
		@ExceptionHandler(HttpMessageNotReadableException.class)
		public ResponseEntity<Map<String,String>> handleHttpMessageNotReadableException(HttpMessageNotReadableException exception){
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error","Invalid request body or payment method"));
			
		}
		
		//DataIntegrityViolationException
		@ExceptionHandler(DataIntegrityViolationException.class)
		public ResponseEntity<Map<String,String>> handleDataIntegrityViolationException(DataIntegrityViolationException exception){
			return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error","Payment already exists for this order"));
			
		}
}

