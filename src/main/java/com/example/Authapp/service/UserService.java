package com.example.Authapp.service;

import com.example.Authapp.dto.Userdto;

public interface UserService {

    Userdto createUser(Userdto userRequestdto);

    Userdto getUserByEmail(String email);

    Userdto updateUser(String userid, Userdto userRequestdto);

    void deleteUser(String  userId);

    Userdto getUserById(String userId);

    Iterable<Userdto> getAllUser();
}
