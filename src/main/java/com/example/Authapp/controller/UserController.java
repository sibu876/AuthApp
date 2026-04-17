package com.example.Authapp.controller;


import com.example.Authapp.dto.Userdto;
import com.example.Authapp.service.UserService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@AllArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/adduser")
    public ResponseEntity<Userdto> createUser(@RequestBody Userdto userdto){
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(userdto));

    }

    @GetMapping("/getall")
    public ResponseEntity<Iterable<Userdto>> getAllUser(){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getAllUser());
    }

    @GetMapping("/get/email/{email}")
    public ResponseEntity<Userdto> getUserByemail(@PathVariable String email){
        return ResponseEntity.status(HttpStatus.FOUND).body(userService.getUserByEmail(email));
    }

    @GetMapping("/get/id/{id}")
    public ResponseEntity<Userdto> getUserById(@PathVariable("id") String userid){
        return ResponseEntity.status(HttpStatus.OK).body(userService.getUserById(userid));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<Userdto> updateUserByid(@PathVariable String id, @RequestBody Userdto userdto){
        Userdto updateduserdto = userService.updateUser(id,userdto);
        return  ResponseEntity.status(HttpStatus.OK).body(updateduserdto);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteUserById(@PathVariable String id){
        userService.deleteUser(id);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body("Success");
    }

}
