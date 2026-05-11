package com.healthycare.projectweb4.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.healthycare.projectweb4.model.dto.UserDTO;
import com.healthycare.projectweb4.model.entity.User;
import com.healthycare.projectweb4.repository.UserRepository;
import com.healthycare.projectweb4.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private final Cloudinary cloudinary;

    public User register(UserDTO dto) {
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email đã được sử dụng");
        }
        String hashedPassword = PasswordUtil.hash(dto.getPassword());
        User user = User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .password(hashedPassword)
                .role(dto.getRole())
                .phone(dto.getPhone())
                .specialty(dto.getSpecialty())
                .build();
        return userRepository.save(user);
    }

    public User login(String email, String plainPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại"));
        if (!PasswordUtil.verify(plainPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu không đúng");
        }
        return user;
    }

    public User updateProfile(User currentUser, User updatedUser, MultipartFile imageFile) throws IOException {
        currentUser.setName(updatedUser.getName());
        currentUser.setPhone(updatedUser.getPhone());
        currentUser.setSpecialty(updatedUser.getSpecialty());

        if (imageFile != null && !imageFile.isEmpty()) {
            Map uploadResult = cloudinary.uploader().upload(imageFile.getBytes(),
                    ObjectUtils.asMap("folder", "medisoft/users", "resource_type", "image"));
            String imageUrl = (String) uploadResult.get("secure_url");
            currentUser.setImage(imageUrl);
        }

        return userRepository.save(currentUser);
    }
}
