package com.example.Authapp.service.impl;

import com.example.Authapp.dto.Userdto;
import com.example.Authapp.entity.Provider;
import com.example.Authapp.entity.User;
import com.example.Authapp.exceptions.ResourceNotFoundException;
import com.example.Authapp.helpers.StringtoUUid;
import com.example.Authapp.repository.UserRepository;
import com.example.Authapp.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class UserServiceImpl  implements UserService {

    private final UserRepository userRepository;

    private final ModelMapper modelMapper;


    @Transactional
    public Userdto createUser(Userdto userdto){

        if(userdto.getEmail()== null || userdto.getEmail().isBlank()){
            throw new IllegalArgumentException("Email cant be null or blank");
        }

        if(userRepository.existsByEmail(userdto.getEmail())){
            throw  new IllegalArgumentException("email is already exist");
        }


        User user = modelMapper.map(userdto,User.class);
        user.setProvider(user.getProvider() != null ? user.getProvider() : Provider.LOCAL);
        User saveduser = userRepository.save(user);
        return modelMapper.map(saveduser,Userdto.class);
    }

   public Userdto getUserByEmail(String email){
         User user = userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User is not found with this mail id"));

         return modelMapper.map(user,Userdto.class);
    }

   public Userdto updateUser(String userid, Userdto userRequestdto){
       UUID useruuId = StringtoUUid.parseUUId(userid);
        User existingUser = userRepository.findById(useruuId)
                .orElseThrow(() -> new ResourceNotFoundException("the user is not found thoeth this id"));
        existingUser.setName(userRequestdto.getName());
        existingUser.setImage(userRequestdto.getImage());
        existingUser.setProvider(userRequestdto.getProvider());
        existingUser.setPassword(userRequestdto.getPassword());
        existingUser.setUpdatedAt(Instant.now());

        return modelMapper.map(existingUser,Userdto.class);

    }

   public  void deleteUser(String userId){
        UUID useruuId = StringtoUUid.parseUUId(userId);
        User user = userRepository.findById(useruuId).orElseThrow(() -> new ResourceNotFoundException("user is not found with this id"));

        userRepository.delete(user);

    }

    public Userdto getUserById(String userId){
        UUID useruuId = StringtoUUid.parseUUId(userId);
        User user = userRepository.findById(useruuId).orElseThrow(() -> new ResourceNotFoundException("User not found jwith this user Id"));
        return modelMapper.map(user,Userdto.class);
    }

    @Transactional
    public Iterable<Userdto> getAllUser(){
        return userRepository.findAll()
                .stream()
                .map( user -> modelMapper.map(user,Userdto.class))
                .toList();
    }
}
