package com.quickbite.user.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String,String>> handleIllegalArguException(IllegalArgumentException ex){
		
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",ex.getMessage()));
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
	
	@ExceptionHandler(EmailAlreadyExistsException.class)
	public ResponseEntity<Map<String,String>> handlealredyexistemail(EmailAlreadyExistsException ex){
		
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error",ex.getMessage()));
	}
	
	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<Map<String,String>> handleinvalidCredentials(InvalidCredentialsException ex){
		
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error",ex.getMessage()));
	}
	
	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<Map<String,String>> handleinvalidCredentials(UserNotFoundException ex){
		
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error",ex.getMessage()));
	}
	
	 @ExceptionHandler(RuntimeException.class)
	    public ResponseEntity<Map<String, String>> handleRuntimeException(
	            RuntimeException exception) {

		 
	        return ResponseEntity
	                .status(HttpStatus.INTERNAL_SERVER_ERROR)
	                .body(Map.of("message", exception.getMessage()));
	    }
	 
	  
	 @ExceptionHandler(InvalidResetTokenException.class)
		public ResponseEntity<Map<String,String>> handleinvalidToken(InvalidResetTokenException ex){
			
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",ex.getMessage()));
		}
	 
 
	 
	 @ExceptionHandler(PasswordReuseException.class)
		public ResponseEntity<Map<String,String>> handleSamePass(PasswordReuseException ex){
			
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error",ex.getMessage()));
		}
	 
	 
	 @ExceptionHandler({
		    AuthorizationDeniedException.class,
		    AccessDeniedException.class
		})
		public ResponseEntity<Map<String, String>> handleAccessDenied(Exception ex) {
		    return ResponseEntity
		            .status(HttpStatus.FORBIDDEN)
		            .body(Map.of("message", "Access Denied"));
		}
}
