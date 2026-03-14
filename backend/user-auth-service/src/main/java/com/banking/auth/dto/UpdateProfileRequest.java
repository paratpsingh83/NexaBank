package com.banking.auth.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String address;
    private String city;
    private String state;
    private String pincode;
}
