package com.hotdeal.user;

import com.hotdeal.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserAccount create(String email, String name) {
        userRepository.findByEmail(email).ifPresent(user -> {
            throw new ApiException(HttpStatus.CONFLICT, "Email already exists");
        });
        return userRepository.save(new UserAccount(email, name));
    }

    @Transactional(readOnly = true)
    public UserAccount get(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
