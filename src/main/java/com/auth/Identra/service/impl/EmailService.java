package com.auth.Identra.service.impl;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.mail.sender-name}")
    private String senderName;

    public void sendVerificationOtp(
            String destination,
            String otp
    ) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(destination);
        message.setSubject("Verify your Identra account");

        message.setText("""
                Hello,

                Thank you for registering with Identra.

                Your email verification OTP is:

                %s

                This OTP expires in 5 minutes.

                Do not share this OTP with anyone.

                If you did not request this verification, please ignore this email.

                Regards,
                %s
                """.formatted(otp, senderName));

        mailSender.send(message);
    }
}
