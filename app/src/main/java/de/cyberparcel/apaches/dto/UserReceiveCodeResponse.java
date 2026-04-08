package de.cyberparcel.apaches.dto;

public record UserReceiveCodeResponse(
    SecretCodeDto secretCode, 
    OrderDeadlineDto orderDeadlines
) {
}
