package com.quickbite.restaurant.security;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GatewayIdentityFilter  extends OncePerRequestFilter{

	public static final String VERIFIED_EMAIL = "verifiedGatewayEmail";
	
	private final GatewayIdentityVerifier identityVerifier;

	public GatewayIdentityFilter(GatewayIdentityVerifier identityVerifier) {
		super();
		this.identityVerifier = identityVerifier;
	}
	
	
	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
			
			String method=request.getMethod();
			
			return method.equals("GET") || method.equals("HEAD") || method.equals("OPTIONS");
	
	}
	
	protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws IOException, ServletException {
		
		String email;
		try {
			
			email=identityVerifier.verify(request.getHeader("X-Gateway-Identity"), request.getMethod(), request.getRequestURI());
			
		
		
	}catch (SecurityException  e) {
		 response.sendError(HttpStatus.UNAUTHORIZED.value(),"Invalid Gateway identity");
		 
		 return;
	}
		request.setAttribute(VERIFIED_EMAIL, email);
		
		chain.doFilter(request, response);
		
	}
	
	
	
}
