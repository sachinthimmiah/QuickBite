package com.quickbite.user.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.user.dto.AdminUserResponse;
import com.quickbite.user.dto.ChangePasswordRequest;
import com.quickbite.user.dto.ForgotPasswordResponse;
import com.quickbite.user.dto.InternalUserAuthResponse;
import com.quickbite.user.dto.LoginRequest;
import com.quickbite.user.dto.LoginResponse;
import com.quickbite.user.dto.RegisterRequest;
import com.quickbite.user.dto.ResetPasswordRequest;
import com.quickbite.user.dto.UpdateUserRequest;
import com.quickbite.user.dto.UserResponse;
import com.quickbite.user.entity.User;
import com.quickbite.user.exception.EmailAlreadyExistsException;
import com.quickbite.user.exception.InvalidCredentialsException;
import com.quickbite.user.exception.InvalidResetTokenException;
import com.quickbite.user.exception.PasswordReuseException;
import com.quickbite.user.exception.UserNotFoundException;
import com.quickbite.user.repository.UserRepository;
import com.quickbite.user.security.JwtService;
import com.quickbite.user.security.PasswordResetToken;
import com.quickbite.user.security.UserTokenInvalidationService;

 

@Service
public class UserService {
	
	private final UserRepository userRepository;
	private final BCryptPasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final PasswordResetService passwordResetService;
	private final EmailService emailService;
	private final UserTokenInvalidationService userTokenInvalidationService;
	private final RateLimitService limitService;
	

	public UserService(UserRepository userRepository,BCryptPasswordEncoder passwordEncoder,
			JwtService jwtService,PasswordResetService passwordResetService,
			EmailService emailService,UserTokenInvalidationService userTokenInvalidationService,
			RateLimitService limitService) {
		 
		this.userRepository = userRepository;
		this.passwordEncoder= passwordEncoder;
		this.jwtService=jwtService;
		this.passwordResetService=passwordResetService;
		this.emailService=emailService;
		this.userTokenInvalidationService=userTokenInvalidationService;
		this.limitService=limitService;
		
	}
	
	@Transactional
	public UserResponse registerUser(RegisterRequest request) {
		
		//check email exist
		if(userRepository.existsByEmailIgnoreCase(request.getEmail())) {
			throw new EmailAlreadyExistsException("email already exist");
		}
		
		 
		//copying the name user and pass from dto to entity
		User user=new User();
		user.setEmail(request.getEmail());
		user.setName(request.getName());
		user.setRole("USER");
		user.setPassword(passwordEncoder.encode(request.getPassword()));
		
		
		//save it to db
		User response=userRepository.save(user);
		
		//return response through dto instead of return direct entity
		return new UserResponse(response.getId(),response.getName(),response.getEmail());
		
	}
	
	public LoginResponse LoginUser(LoginRequest request,String clientip) {
		
		String email=request.getEmail().toLowerCase();
		
		if(!limitService.isloginAllowed(email)) {
			throw new InvalidCredentialsException("too many attempst try again later ");
		}
		

		   if (!limitService.isiploginAllowed(clientip)) {
		        throw new InvalidCredentialsException(
		                "Too many failed login attempts. Please try again later.");
		    }
		//check the email exisit in db else error 
		 User user=userRepository.findByEmailIgnoreCase(request.getEmail()).orElse(null);
		 
		 if(user==null) {
			 //increase limit after failed attempt
			 limitService.failedlogin(email);
			 //increase limit after failed ip attempt
			 limitService.failediplogin(clientip);
			 throw new InvalidCredentialsException("invalid email or password");
		 }
		 
		 
		 //check login pass and db pass matches
		 boolean passwordmatch=passwordEncoder.matches(request.getPassword(),user.getPassword());
		 
		 //if not match throw error
		 if(!passwordmatch) {
			 //increase limit after failed attempt
			 limitService.failedlogin(email);
			 limitService.failediplogin(clientip);
			 throw new InvalidCredentialsException("invalid email or password");
		 }
		 
		 //resets the count after succcess attempt
		 limitService.resetfailedlogin(email);
		 String token=jwtService.generateToken(user.getEmail());
		 
		 
		 return new LoginResponse(user.getId(),user.getName(),user.getEmail(),token,user.getRole());
	}
	
	
	public UserResponse getUser(String email) {
		
		User user=userRepository.findByEmailIgnoreCase(email).orElseThrow(()->
		new UserNotFoundException("User not found"));
		
		return new UserResponse(user.getId(),user.getName(),user.getEmail());
				
	}

	public UserResponse getUserByid(Long id) {
		 
		User user=userRepository.findById(id).orElseThrow(()->
		new UserNotFoundException("User not found"));
		return new UserResponse(user.getId(),user.getName(),user.getEmail());
	}
	
	
	public UserResponse UpdateUser(String email,UpdateUserRequest userRequest) {
		 User user=userRepository.findByEmailIgnoreCase(email).orElseThrow(() ->  
		 new InvalidCredentialsException("invalid email or password"));
		 
		 user.setName(userRequest.getName());
		 
		 User updateduser=userRepository.save(user);
		 return new UserResponse(updateduser.getId(),updateduser.getName(),updateduser.getEmail());
		
	}
	
	public void Changepassword(String email,ChangePasswordRequest userRequest) {
		 User user=userRepository.findByEmailIgnoreCase(email).orElseThrow(() ->  
		 new UserNotFoundException("User not found"));
		 
		 
		 
		 boolean passmatch=passwordEncoder.matches(userRequest.getCurrentPassword(),user.getPassword());
		 
		 if(!passmatch) {
			 throw new  InvalidCredentialsException("current password is wrong");
		 }
		 
		 if(passwordEncoder.matches(userRequest.getNewPassword(),user.getPassword())) {
				throw new PasswordReuseException("new password cant be same as current password");
			}
			
		 user.setPassword(passwordEncoder.encode(userRequest.getNewPassword()));
		 
		 
		 userRepository.save(user);
		 
		 userTokenInvalidationService.invalidateUserTokens(user.getEmail());
		 
		
	}
	
	public ForgotPasswordResponse forgotpassword(String email) {
	 
		
		 if(!userRepository.existsByEmailIgnoreCase(email)) {
			 return new ForgotPasswordResponse("If the email is registered, password reset link will be sent",null);
		 }
		 
		 //create new token for that email
		 String resettoken=passwordResetService.createresetToken(email);
		 System.out.println(resettoken);
		 
		 //sending email and token to email
		 

		 try {
		     emailService.sendPasswordresetemail(email, resettoken);
		 } catch (Exception e) {
//		     passwordResetService.removeResetToken(resettoken);
//		     throw new RuntimeException("Could not send password reset email", e);
			 e.printStackTrace();
			    passwordResetService.removeResetToken(resettoken);
			    throw new RuntimeException("Could not send password reset email", e);
		 }
		 
		 return new ForgotPasswordResponse("If the email is registered, password reset link	will be sent", null);
	}
	
	@Transactional
	public void resetpassword(ResetPasswordRequest request) {
		
		//validate the token
		PasswordResetToken resetToken=passwordResetService.ValidatresetToken(request.getResetToken());
		
		System.out.println("Token validation result: " + (resetToken != null));
		if(resetToken==null) {
			throw new InvalidResetTokenException("invalid or expired token");
		}
		
		User user=userRepository.findByEmailIgnoreCase(resetToken.getEmail()).orElseThrow(()->
		new UserNotFoundException("user not found"));
		
		if(passwordEncoder.matches(request.getNewPassword(),user.getPassword())) {
			throw new PasswordReuseException("new password cant be same as current password");
		}
		
		//take and delete the token to prevent 2 request at same time
		String consumedjson=passwordResetService.consumeResetToken(request.getResetToken());
		
		if(consumedjson==null) {
			throw new InvalidResetTokenException("invalid or expired token");
		}
		
		PasswordResetToken token=passwordResetService.convertToResetToken(consumedjson);
		
		if(token==null || !token.getEmail().equalsIgnoreCase(user.getEmail()) || java.time.Instant.now().isAfter(token.getExpirytime())) {
			throw new InvalidResetTokenException("invalid token");
		}
		//update the new pass
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		
		//save it 
		userRepository.save(user);
		
		//store the reseted timestamp
		userTokenInvalidationService.invalidateUserTokens(user.getEmail());
		
	}
	
	public boolean isCurrentUser(Long id, String email) {
	    return userRepository.findById(id)
	            .map(user -> user.getEmail().equalsIgnoreCase(email))
	            .orElse(false);
	}
	
	
	@Transactional
	public void updateUserRole(Long userId, String role) {

	    User user = userRepository.findById(userId)
	            .orElseThrow(() ->
	                    new UsernameNotFoundException(
	                            "user not found"));

	    if (!"USER".equals(role) &&
	        !"RESTAURANT_OWNER".equals(role) &&
	        !"ADMIN".equals(role)) {

	        throw new IllegalStateException(
	                "invalid user role");
	    }

	    if (role.equals(user.getRole())) {
	        return;
	    }

	    user.setRole(role);

	    userRepository.save(user);

	    userTokenInvalidationService
	            .invalidateUserTokens(user.getEmail());
	}
	
	public InternalUserAuthResponse getInternalUserAuth(String email) {
		
		User user=userRepository.findByEmailIgnoreCase(email).orElseThrow(() -> new UserNotFoundException("user not found"));
		
		return new InternalUserAuthResponse(user.getId(),user.getEmail(),user.getRole());
	}
	
	@Transactional(readOnly = true)
	public List<AdminUserResponse> getAllUsers() {

	    return userRepository.findAll(
	            Sort.by(Sort.Direction.DESC, "id"))
	            .stream()
	            .map(user -> new AdminUserResponse(
	                    user.getId(),
	                    user.getName(),
	                    user.getEmail(),
	                    user.getRole()))
	            .toList();
	}
	

}
