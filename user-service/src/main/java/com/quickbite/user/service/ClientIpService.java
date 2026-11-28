package com.quickbite.user.service;

import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
@Service
public class ClientIpService {

	public String getclientip(HttpServletRequest request) {
		return request.getRemoteAddr();
	}
}
