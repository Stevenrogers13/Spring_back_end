package com.dailycodework.dreamshops.response;

import lombok.AllArgsConstructor;
import lombok.Data;

/** Uniform envelope for every response, success and error alike. */
@AllArgsConstructor
@Data
public class ApiResponse {
    private String message;
    private Object data;
}
