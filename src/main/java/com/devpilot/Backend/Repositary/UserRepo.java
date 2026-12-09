package com.devpilot.Backend.Repositary;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.devpilot.Backend.Models.Users;

@Repository
public interface UserRepo  extends JpaRepository<Users, UUID>{
	Optional<Users> findByGithubId(long githubid);
}
