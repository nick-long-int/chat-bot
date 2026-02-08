package ru.gnidenko.userservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.gnidenko.userservice.dto.UserDto;
import ru.gnidenko.userservice.exception.FieldExistsException;
import ru.gnidenko.userservice.exception.NotFoundException;
import ru.gnidenko.userservice.mapper.UserMapper;
import ru.gnidenko.userservice.model.User;
import ru.gnidenko.userservice.repo.UserRepo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepo userRepo;
    private final UserMapper userMapper;

    @CacheEvict(key = "#id", value = "users")
    @Transactional(
        isolation = Isolation.READ_COMMITTED,
        propagation = Propagation.REQUIRED
    )
    public void deleteUser(Long id) {
        User userToDelete = userRepo.findById(id).orElseThrow(
            () -> new NotFoundException("User not found with id: " + id));
        userRepo.delete(userToDelete);
    }

    @Transactional(
        readOnly = true
    )
    @Cacheable(key ="#id", value = "users")
    public UserDto findUser(Long id) {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        User user = userRepo.findById(id)
            .orElseThrow(() -> new NotFoundException("User not found with id: " + id));
        return userMapper.toUserDto(user);
    }

    @Transactional(
        readOnly = true
    )
    public List<UserDto> findAllUsers() {
        return userRepo.findAll()
            .stream()
            .map(userMapper::toUserDto)
            .toList();
    }

    @CachePut(key = "#id", value = "users")
    @Transactional(
        isolation = Isolation.READ_COMMITTED,
        propagation = Propagation.REQUIRED
    )
    public UserDto updateUser(UserDto userDto, Long id) {
        if (Objects.nonNull(userDto.getUsername())) {
            checkUsernameNotExists(userDto.getUsername());
        }
        if (Objects.nonNull(userDto.getEmail())) {
            checkEmailNotExists(userDto.getEmail());
        }

        User user = userRepo.findById(id)
            .orElseThrow(() -> new NotFoundException("User not found with id: " + id));

        userMapper.updateUser(userDto, user);
        user.setUpdatedAt(LocalDateTime.now());
        return userMapper.toUserDto(user);
    }

    private void checkUsernameNotExists(String username) {
        if (userRepo.findByUsername(username).isPresent()) {
            throw new FieldExistsException(username + " already exists");
        }
    }

    private void checkEmailNotExists(String email) {
        if (userRepo.findByEmail(email).isPresent()) {
            throw new FieldExistsException(email + " already exists");
        }
    }

}
