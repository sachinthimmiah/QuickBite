package com.quickbite.order.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

	  @Value("${quickbite.internal.api-key}")
	  private String internalApiKey;
	  
	  
	  @Override
	  protected boolean shouldNotFilter(HttpServletRequest request) {
		  
		  String path=request.getServletPath();
		  
		  
		  return !path.matches("^/api/orders/[^/]+/confirm-payment$");
		  
	  }
	  
	  
	  @Override
	  protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws IOException, ServletException {
		  
		  
		  String providedKey=request.getHeader("X-Internal-Api-Key");
		  
		  
		  if(providedKey == null || !MessageDigest.isEqual(internalApiKey.getBytes(StandardCharsets.UTF_8), providedKey.getBytes(StandardCharsets.UTF_8))) {
			  
		
			  response.sendError(HttpStatus.FORBIDDEN.value(),"invalid internal api key");
			  return;
		  }
		  
		  chain.doFilter(request, response);
		  
	  }
}
