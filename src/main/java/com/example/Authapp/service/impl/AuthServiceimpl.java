package com.example.Authapp.service.impl;


import com.example.Authapp.dto.Userdto;
import com.example.Authapp.service.AuthServices;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthServiceimpl implements AuthServices {

    private final UserServiceImpl userServiceImpl;
    private final PasswordEncoder passwordEncoder;

    public Userdto registerUser(Userdto userdto){

        userdto.setPassword(passwordEncoder.encode(userdto.getPassword()));
         return  userServiceImpl.createUser(userdto);

    }
}
