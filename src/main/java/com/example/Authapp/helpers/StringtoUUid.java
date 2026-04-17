package com.example.Authapp.helpers;

import java.util.UUID;

public class StringtoUUid {
    public static UUID parseUUId(String userid){
        return UUID.fromString(userid);
    }
}
