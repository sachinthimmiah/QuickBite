package com.quickbite.user.config;

 
 

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
 
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import com.quickbite.user.security.JwtAuthenticationFilter;

 
import jakarta.servlet.http.HttpServletResponse;

@EnableWebSecurity
@Configuration
@EnableMethodSecurity
public class SecurityConfig {
	
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity httpsec,JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
		
		
		
		
		httpsec.csrf(csrf -> csrf.disable()).  //disable the csrf
		sessionManagement(Session->  //create seassion with policy statless and authorize each request
		Session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
		
		.exceptionHandling(exception->
		exception.authenticationEntryPoint((request,response,AuthException)->
		response.sendError(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED,
				"Authentication required"))
		   .accessDeniedHandler((request, response, accessDeniedException) ->
	        response.sendError(
	            HttpServletResponse.SC_FORBIDDEN,
	            "Access Denied"
	        )
	    )
	)
		
		
		
		.authorizeHttpRequests(auth->auth.requestMatchers
				("/api/users/register","/api/users/login",
						"/api/users/health","/api/users/forgot-pass","/api/users/reset-pass",
						"/api/internal/users/**"
						  )
				.permitAll().anyRequest().authenticated())
		.httpBasic(http-> http.disable()).formLogin(form->form.disable());
		
		httpsec.addFilterBefore(jwtAuthenticationFilter,UsernamePasswordAuthenticationFilter.class);
		
		return httpsec.build();
		
		
		
	}

}
