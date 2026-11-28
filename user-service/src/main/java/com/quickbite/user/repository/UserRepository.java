package com.quickbite.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickbite.user.entity.User;

//provides built-in database operations for user entity
public interface UserRepository extends JpaRepository<User,Long> {
	
	Optional<User> findByEmailIgnoreCase(String email);  //finds a user using their email address
	
	boolean  existsByEmailIgnoreCase(String email); //checks whether an email is already registered or not

}
