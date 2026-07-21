package com.examseat.service;

import com.examseat.config.JwtTokenProvider;
import com.examseat.dto.LoginRequest;
import com.examseat.dto.LoginResponse;
import com.examseat.dto.PasswordChangeRequest;
import com.examseat.model.Admin;
import com.examseat.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    public Optional<LoginResponse> login(LoginRequest request) {
        Optional<Admin> adminOpt = adminRepository.findByUsername(request.getUsername());
        if (adminOpt.isPresent()) {
            Admin admin = adminOpt.get();
            if (passwordEncoder.matches(request.getPassword(), admin.getPassword())) {
                String token = tokenProvider.generateToken(admin.getUsername());
                return Optional.of(new LoginResponse(token, admin.getUsername()));
            }
        }
        return Optional.empty();
    }

    public boolean changePassword(PasswordChangeRequest request) {
        Optional<Admin> adminOpt = adminRepository.findByUsername(request.getUsername());
        if (adminOpt.isPresent()) {
            Admin admin = adminOpt.get();
            if (passwordEncoder.matches(request.getCurrentPass(), admin.getPassword())) {
                admin.setPassword(passwordEncoder.encode(request.getNewPass()));
                if (request.getNewUsername() != null && !request.getNewUsername().trim().isEmpty()) {
                    admin.setUsername(request.getNewUsername().trim());
                }
                adminRepository.save(admin);
                return true;
            }
        }
        return false;
    }
}
