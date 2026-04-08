package com.nofunds.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nofunds.backend.model.Users;



public interface UsersRepository extends JpaRepository<Users,Long>{
Optional<Users> findByPhoneNumber(String phoneNumber);
    
} 