package com.quickbite.user.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.quickbite.user.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	
	private final JwtService jwtService;
	private final TokenBlacklistService tokenBlacklistService;
	private final UserRepository userRepository;
	private final UserTokenInvalidationService userTokenInvalidationService;
	

	public JwtAuthenticationFilter(JwtService jwtService,TokenBlacklistService tokenBlacklistService,
			UserRepository userRepository,UserTokenInvalidationService userTokenInvalidationService) {
	 
		this.jwtService = jwtService;
		this.tokenBlacklistService=tokenBlacklistService;
		this.userRepository=userRepository;
		this.userTokenInvalidationService=userTokenInvalidationService;
	}


	@Override
	protected void doFilterInternal(HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain)
			throws ServletException, IOException {
		
		//getthe authheader 
	 final String authheader=request.getHeader("Authorization");
	 
	 
	 
	 //check authheader is null or it is not startwith Bearer
	 if(authheader==null || !authheader.startsWith("Bearer ")) {
		 filterChain.doFilter(request, response);
		 return;
	 }
	 
	 //extract the token after Bearer with one whitespace 
	 //example like Bearer : fuetriew86484
	 String token=authheader.substring(7);
	 
	 try {
		 
		 if(tokenBlacklistService.istokenblacklisted(token)) {
			 SecurityContextHolder.clearContext();
			 response.sendError(HttpServletResponse.SC_UNAUTHORIZED,"JWT LOGGED OUT");
			 return;
		 }
		 
		 
		 String email=jwtService.Extractemail(token);
		 
		 Instant tokenIssuedAt = jwtService.getTokenIssuedAt(token);

		 Instant invalidAfter =
		         userTokenInvalidationService.getInvalidAfter(email);

		 if (!tokenIssuedAt.isAfter(invalidAfter)) {
		     SecurityContextHolder.clearContext();
		     response.sendError(
		             HttpServletResponse.SC_UNAUTHORIZED,
		             "Token invalidated after password change"
		     );
		     return;
		 }
		 
		 //if context is null 
		 if(SecurityContextHolder.getContext().getAuthentication()==null) {
			 
			 
			 
			 var dbuser=userRepository.findByEmailIgnoreCase(email);
			 
			 if(dbuser.isEmpty()) {
				 SecurityContextHolder.clearContext();
				 response.sendError(HttpServletResponse.SC_NOT_FOUND,"user not found");
				 return;
			 }
			 
			 String role=dbuser.get().getRole();
			 
			 
			 if(role==null || role.isBlank()) {
				 SecurityContextHolder.clearContext();
				 response.sendError(HttpServletResponse.SC_FORBIDDEN,"user role not configured");
				 return;
			 }
			 
			 
			 
			 role=role.trim().toUpperCase(Locale.ROOT);
			 
			 if(!role.startsWith("ROLE_")) {
				 role= "ROLE_" + role;
			 }
			 
			 
			 //SecurityContextHolder holds the authentication information for the current request.
			 var userDetails=User.withUsername(email)//CREATE THE authenticated user details user is not an entity
					 //it is user class from spring security
					 .password("")
					 .authorities(role)
					 .build();
			 
			 //create the auth object
			 var authentication =new UsernamePasswordAuthenticationToken
					 (userDetails,null,userDetails.getAuthorities());
			 
			 
			 //attach the request details 
			 authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
			 
			 
			 //save in  context
			 SecurityContextHolder.getContext().setAuthentication(authentication);
			 
		 }
		 
	 }catch (io.jsonwebtoken.JwtException | IllegalArgumentException  ex) {
		 
		 SecurityContextHolder.clearContext();  //removes info from context if it fails
		 
		 response.sendError(HttpServletResponse.SC_UNAUTHORIZED,"Invalid or expired JWT");
		 return;
	}
		filterChain.doFilter(request, response);  //valid token filter it 
	} 
	
	
}
